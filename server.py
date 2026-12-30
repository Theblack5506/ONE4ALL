import arcade
import asyncio, json, socket, io, webbrowser, secrets, math
from pathlib import Path
from aiohttp import web
import segno

ROOT = Path(__file__).parent
PORT = 8765
TOKEN = secrets.token_urlsafe()
COLORS = ['#66f6cc','#ff899d','#ffdc69','#9caaff','#ff995b','#d89cff','#68dcff','#c1fa63']
WORLDS = ['Tide gardens','Ember works','Relay ridge','Spring islands','Midnight run']
# Ten islands per route. Each digit sets elevation in 40px steps.
ROUTES = """
0011100110 0122100121 0101210122 0012321012 0123211233
0112323210 0121012343 0123321234 0101234321 0123432123
0012110123 0122112321 0110123321 0123210123 0123432112
0101232121 0123234321 0121012123 0123432343 0123321012
0112321123 0123432101 0101212321 0123323212 0121234323
0012323432 0123212343 0123432121 0121012321 0123234323
0134321012 0121343212 0023213432 0132123432 0123432134
0134343210 0121023432 0023432132 0132134323 0121343234
0123432122 0134321234 0123213434 0023432123 0134321023
0121343210 0132343212 0123212344 0134321343 0121343213
""".split()

CHAINS={7:235,14:218,22:205,30:192,38:180,47:166}

WORLDS += ['Glass coast','Copper peaks','Frost line','Aurora vault','Starfall']
CHAINS.update({n:205-(n-50) for n in range(51,100,2)})
ROOMS=[1 if n<50 or n%10 not in (2,5,8,9) else (3 if n%10 in (8,9) else 2) for n in range(100)]

TRICKS=['Loose Tiles','Pop Quiz','Wrong Door','Tug of War','Kickback','False Floor',
        'Hot Steps','Double Take','Chain Reaction','Slippery Lies','Last Laugh','Curtain Call']
# Each character describes an island at positions 3, 4, 7 and 8.
PATTERNS=['f.f.','.s.s','fs.f','sf.f','k.ks','ffsf','ssks','kfsf','fksk','skfs','ksff','sfks']
TRAP_CHAINS={103:214,107:196,108:185,111:174}
ALL_ROOMS=ROOMS+[1]*9+[2,2,3]

def extend_party():
    from itertools import product
    from random import Random
    rng=Random(413)
    names=['Tilt','Fuse','Frost','Echo','Jinx','Flash','Rush','Dusk']
    places=['Pier','Pass','Pit','Reef','Falls','Vault','Bay','Ridge','Tower','Gate','Peak']
    patterns=[''.join(p) for p in product('fsk.',repeat=4)
              if p.count('.')<=1 and len(set(p)-{'.'})>=2 and ''.join(p) not in PATTERNS]
    rng.shuffle(patterns)
    patterns.sort(key=lambda p:'.' not in p)
    for t in range(12,100):
        chapter,slot=divmod(t-12,11)
        TRICKS.append(names[chapter]+' '+places[slot])
        PATTERNS.append(patterns[t-12])
        ALL_ROOMS.append(3 if slot==10 else 2 if slot in (3,7,9) else 1)
        if slot in (2,5,7,10) or (chapter>=4 and slot==9):
            TRAP_CHAINS[100+t]=209-5*chapter

extend_party()

def build_maps():
    from random import Random
    rng=Random(712)
    used=set(ROUTES)
    maps=[[r] for r in ROUTES]
    for n in range(50,len(ALL_ROOMS)):
        rooms=[]
        while len(rooms)<ALL_ROOMS[n]:
            route='0'
            for _ in range(9):
                h=int(route[-1])
                route+=str(rng.choice([v for v in range(5) if 0<abs(v-h)<=2]))
            if route in used or '4' not in route:continue
            rooms.append(route)
            used.add(route)
        maps.append(rooms)
    return maps

MAPS=build_maps()

def level(n,room=0):
    w,k=divmod(n,10)
    p=[[57+94*i,450-int(h)*40] for i,h in enumerate(MAPS[n][room])]
    if n>=100:
        t=n-100
        pattern=PATTERNS[t]
        pattern=pattern[room:]+pattern[:room]
        relays=[[1,2],[5,6]]
        tiles=[3,4,7,8]
        moving=[4,7] if t>=5 else []
        ice=[4,7] if t>=9 else []
        gems=[3,6,8]
        width,warning,duration=83-2*t,55-3*t,27+t
        if t>=12:
            chapter,slot=divmod(t-12,11)
            first,last=[(1,5),(2,5),(1,4),(2,6),(3,6)][(slot+chapter+room)%5]
            relays=[[first,first+1],[last,last+1]]
            tiles=[j for j in range(1,9) if j not in sum(relays,[])]
            moving=[tiles[(slot+room)%3]] if slot%3 else []
            if chapter>=3:moving.append(tiles[3])
            ice=tiles[1:3] if (slot+room)%2 or chapter>=5 else []
            gems=[tiles[0],last,8]
            width,warning,duration=76-2*chapter,44-3*chapter-slot//3,30+2*chapter
        return dict(n=n,room=room,rooms=ALL_ROOMS[n],world=TRICKS[t],chain=TRAP_CHAINS.get(n,0),
                    p=p,relays=relays,pads=relays[0],gems=gems,ordered=False,
                    springs=[i for i in range(9) if p[i][1]-p[i+1][1]>40],
                    moving=moving,ice=ice,width=width,duration=duration,hazards=[],period=180,
                    traps=dict(zip(tiles,pattern)),warning=warning,decoy=t>=2)
    pads=[[1,3],[2,4],[1,5],[2,5],[3,5]][k%5]
    if w>=3 and k%2: pads=[1,4,6]
    gems=[2,6,8] if k%2 else [3,5,7]
    if w>=2: gems=[7,2,5] if k%2 else [6,3,8]
    # Each relay requires distinct occupied islands at the same time.
    relays=[pads]
    if n>=15:
        relays.append([2,6,4] if k%2 else [1,4,6])
    if n>=40:
        relays.append([3,5,7])
    relays=[list(dict.fromkeys(r+[7,3,2,1,6,5,4]))[:min(5,2+n//12)] for r in relays]
    safe=set().union(*relays)
    hazards=[i for i in (4+k%3,3,5,2,6,1,7,8) if i not in safe]
    hazards=list(dict.fromkeys(hazards))[:int(n>=9)+int(n>=29)]
    if n>=9 and not hazards: hazards=[8]
    moving=[i for i in (2+k%3,6,1,5) if i not in hazards][:int(n>=5)+int(n>=18)+int(n>=34)]
    if n in CHAINS:
        relays=[[[2,3]],[[1,2],[5,6]],[[1,2],[3,4],[6,7]]][min(2,w)]
        gems=[2,5,8]
        hazards=[8] if w>=2 else []
        moving=[4] if w>=1 else []
    if n>=50:
        pattern=(n//2+room)%3
        if n in CHAINS:
            starts=[(1,3,6),(2,4,6),(1,4,6)][pattern]
            relays=[[j,j+1] for j in starts]
            moving=[[4],[3,5],[2,5]][pattern]
            gems=[[1,4,8],[2,5,7],[3,6,8]][pattern]
        else:
            rows=[[1,3,5,6,7],[2,5,4,1,6],[3,6,7,2,4],[1,7,3,4,5]]
            relays=[rows[(pattern+j)%4] for j in range(3+(n>=80))]
            gems=[[6,2,8],[7,3,5],[5,1,7]][pattern]
            moving=[[2,5],[1,4,6],[3,5,6]][pattern]
        hazards=[8]
    difficulty=min(n,49)
    return dict(n=n,room=room,rooms=ROOMS[n],chain=CHAINS.get(n,0),world=WORLDS[w],p=p,pads=relays[0],gems=gems,
                springs=[i for i in range(9) if p[i][1]-p[i+1][1]>40],
                hazards=hazards,period=320-3*difficulty,relays=relays,moving=moving,
                ice=[3,7] if n>=25 else [],duration=20+difficulty//2,
                ordered=w>=2,width=90-difficulty*.68)

class Game:
    def __init__(self):
        self.players={}
        self.profiles={}
        self.wild=False
        self.stats={}
        self.paused=False
        self.reset(0,'lobby')

    def profile(self,i):
        return self.profiles.setdefault(i,dict(name=f'P{i+1}',hat='',suit='',ready=False,emoji='',until=0))

    def spawn(self,i):
        return dict(i=i,x=57,y=450,v=0,base=0,d=0,j=False,vx=0,face=1,grace=0,buffer=0,land=-30)

    def reset(self,n,mode='play',room=0):
        self.paused=False
        self.L=level(n,room) if n<200 else {}
        if not room:self.stats={}
        for i in self.players:
            self.stats.setdefault(i,dict(jumps=0,falls=0,gems=0))
            self.profile(i)['until']=0
        self.mode=mode
        self.tick=0
        self.stage=0
        self.armed={}
        if self.wild and 'traps' in self.L:
            self.L.update(prank=arcade.EVENTS[(n-100+room)%7],edge=0,hidden=4,lie=0)
        self.slow=0
        self.round_id=secrets.token_hex(6)
        self.misses=0
        self.got=[]
        self.open=False
        self.hold=0
        for i in self.players: self.players[i]=self.spawn(i)

        if n>=200:arcade.start(self,n)

    def regroup(self):
        j=self.L['relays'][self.stage-1][0] if self.stage else 0
        x,y=self.L['p'][j]
        for i,a in self.players.items():
            self.players[i]=dict(self.spawn(i),x=x,y=y,base=j,d=a['d'])
        self.hold=0

    def tension(self):
        crew=list(self.players.values())
        pull={i:0 for i in self.players}
        if self.L['chain']:
            for a,b in zip(crew,crew[1:]):
                dx=b['x']-a['x']
                distance=math.hypot(dx,b['y']-a['y'])
                if distance>self.L['chain']:
                    force=min(6,(distance-self.L['chain'])*.18)*dx/distance
                    pull[a['i']]+=force
                    pull[b['i']]-=force
        return pull

    def sparks(self):
        return [[self.L['p'][i][0]+20*math.sin(self.tick/28+i),self.L['p'][i][1]-10]
                for i in self.L['hazards'] if self.tick%self.L['period']>=self.L['period']*.7]

    def step(self):
        if self.paused:return
        if self.slow>0:
            self.slow-=1
            if self.slow%2:return
        if self.mode=='transition' and len(self.players)>=2:
            self.delay-=1
            if not self.delay:self.reset(self.L['n'],room=self.L['room']+1)
            return
        if self.mode!='play' or len(self.players)<2:return
        self.tick+=1
        if self.L.get('arc'):
            arcade.step(self)
            return
        L=self.L
        pts=L['p']
        delta={}
        for j in L['moving']:
            speed=min(51,L['n'])
            x=57+94*j+(9+speed*.14)*math.sin(self.tick/(53-speed*.5)+j)
            delta[j]=x-pts[j][0]
            pts[j][0]=x
        prank=L.get('prank')
        if prank=='Swap' and self.tick%600==0:
            a,b=secrets.SystemRandom().sample(list(self.players.values()),2)
            for field in ('x','y','base','v'):a[field],b[field]=b[field],a[field]
        if prank=='Ghost bridge' and any(a['base'] in (2,3) for a in self.players.values()):
            L['hidden']=-1
        if prank in ('Boulder','Crusher'):
            phase=self.tick%900
            L['edge']=max(0,(phase-360)*1.45)
        if prank=='Runaway':
            j=next(iter(L['traps']))
            old=pts[j][0]
            target=57+94*j+(25 if any(abs(a['x']-old)<120 for a in self.players.values()) else 0)
            pts[j][0]+=max(-2,min(2,target-old))
            delta[j]=delta.get(j,0)+pts[j][0]-old
        sparks=self.sparks()
        pull=self.tension()
        live=set()
        if 'traps' in L:
            for j,start in list(self.armed.items()):
                age=self.tick-start-L['warning']
                if age>=75:del self.armed[j]
                elif age>=0:live.add(j)
        for i,a in self.players.items():
            b=a['base']
            a['buffer']=8 if a['j'] else max(0,a['buffer']-1)
            a['j']=False
            a['grace']=6 if b>=0 else max(0,a['grace']-1)
            if a['buffer'] and a['grace']:
                a['v']=-650 if b in L['springs'] else -540
                a['buffer']=a['grace']=0
            if a['d']:a['face']=a['d']
            accel=.22 if b in L['ice'] else (.65 if b<0 else .88)
            a['vx']+=max(-accel,min(accel,a['d']*4.4-a['vx']))
            x=max(24,min(936,a['x']+a['vx']+delta.get(b,0)+pull[i]))
            if b in live and L['traps'][b]=='k':x+=7
            if prank=='Glove' and b in live:
                a['v']=-590
                a['vx']=-8
            if prank=='Crusher' and L['edge']>0:
                x=max(x,min(690,L['edge']))
            if not self.open:x=min(x,pts[8][0]-47-12)
            y=a['y']
            a['v']+=24
            ny=y+a['v']/60
            b=-1
            for j,(px,py) in enumerate(pts):
                if prank=='Ghost bridge' and j==L['hidden']:continue
                if j in live and L['traps'][j]=='f':continue
                if abs(x-px)<=L['width']/2+7 and y<=py<=ny:
                    if a['base']<0:a['land']=self.tick
                    ny=py
                    a['v']=0
                    b=j
                    break
            a.update(x=x,y=ny,base=b)
            if b==8 and L.get('decoy'):L['decoy']=False
            if L.get('traps',{}).get(b,'.')!='.':
                self.armed.setdefault(b,self.tick)
            hit=any(L['traps'][j]=='s' and abs(x-pts[j][0])<L['width']/2+6
                    and pts[j][1]-24<ny<=pts[j][1]+10 for j in live)
            if prank=='Boulder' and abs(x-L['edge'])<30 and L['edge']>0 and b>=0:hit=True
            if ny>555 or hit or any(abs(x-sx)<19 and abs(ny-13-sy)<21 for sx,sy in sparks):
                self.stats[i]['falls']+=1
                if 'traps' in L:
                    self.misses+=1
                    if L['chain']:
                        self.armed.clear()
                        self.regroup()
                        return
                    checkpoint=L['relays'][self.stage-1][0] if self.stage else 0
                    cx,cy=pts[checkpoint]
                    self.players[i]=dict(self.spawn(i),x=cx,y=cy,base=checkpoint)
                    continue
                if L['chain']:
                    self.regroup()
                    return
                self.players[i]=self.spawn(i)
                continue
            for g in L['gems']:
                if g in self.got:continue
                gx,gy=pts[g]
                if abs(gx-x)<24 and abs(gy-34-(ny-13))<26:self.got.append(g);self.stats[i]['gems']+=1
                if L['ordered']:break
        active={a['base'] for a in self.players.values()}
        if not self.open:
            pads=L['pads'][:len(self.players)]
            self.hold=self.hold+1 if set(pads)<=active else 0
            if self.hold>=L['duration']:
                self.stage+=1
                self.hold=0
                self.open=self.stage==len(L['relays'])
                if not self.open:L['pads']=L['relays'][self.stage]
        if active=={9} and self.open and len(self.got)==3:
            if prank=='False finish' and not L['lie']:
                L['lie']=self.tick+80
                return
            if prank=='False finish' and L['lie']>0:
                if self.tick<L['lie']:return
                L['lie']=-1
                self.regroup()
                return
            if L['room']+1<L['rooms']:
                self.mode='transition'
                self.delay=120
            else:
                self.mode='win' if L['n'] in (len(ROOMS)-1,len(ALL_ROOMS)-1) else 'clear'

    def state(self):
        extra={}
        if self.L.get('arc'):
            extra=dict(arc=self.arc,out=list(self.out),infected=list(self.infected),team=self.team)
        return dict(**extra,paused=self.paused,stats=self.stats,profiles={i:self.profile(i) for i in self.players},armed=self.armed,misses=self.misses,stage=self.stage,tick=self.tick,mode=self.mode,L=self.L,players=list(self.players.values()),
                    sparks=self.sparks(),got=self.got,open=self.open,hold=self.hold)

game=Game()
clients=set()
owners={}
saved={}
def leave(i,s):
    if i is None or owners.get(i) is not s:return
    owners.pop(i)
    game.players.pop(i,None)
    game.profiles.pop(i,None)
    game.stats.pop(i,None)
    if game.L.get('arc'):
        game.out.discard(i)
        game.infected.discard(i)
        game.held={a:b for a,b in game.held.items() if i not in (a,b)}

ips=list(dict.fromkeys(ip for ip in socket.gethostbyname_ex(socket.gethostname())[2] if not ip.startswith('127.')))
urls=[f'http://{ip}:{PORT}' for ip in ips]

async def index(req):
    return web.FileResponse(ROOT/'index.html')

async def qr(req):
    buf=io.BytesIO()
    segno.make_qr(urls[int(req.match_info['i'])]).save(buf,kind='png',scale=5)
    return web.Response(body=buf.getvalue(),content_type='image/png')

async def ws(req):
    s=web.WebSocketResponse(heartbeat=8,max_msg_size=1024)
    await s.prepare(req)
    host=req.query.get('key')==TOKEN
    i=None
    key=None
    await s.send_json(dict(host=host,urls=urls,colors=COLORS,modes=arcade.MODES,chains=list(CHAINS)+list(TRAP_CHAINS),rooms=ROOMS,tricks=TRICKS,extra=ALL_ROOMS[100:]))
    clients.add(s)
    try:
        async for msg in s:
            if msg.type!=web.WSMsgType.TEXT:break
            m=json.loads(msg.data)
            if not isinstance(m,dict):break
            cmd=m.get('cmd')
            if cmd=='join' and i is None:
                now=asyncio.get_running_loop().time()
                for k in list(saved):
                    if saved[k][0]<now:del saved[k]
                old=saved.pop(str(m.get('resume','')),None)
                if old:
                    _,i,key,previous,pr_old,score,round_id=old
                else:
                    reserved={v[1] for v in saved.values()}
                    i=next((j for j in range(8) if j not in game.players and j not in reserved),None)
                    if i is None:i=next((j for j in range(8) if j not in game.players),None)
                    key=secrets.token_urlsafe()
                if i in game.players:i=None
                if i is not None:
                    owners[i]=s
                    for k in list(saved):
                        if saved[k][1]==i:del saved[k]
                    a=game.spawn(i)
                    if game.L['chain'] and game.players:
                        tail=next(reversed(game.players.values()))
                        for field in ('x','y','base','v','vx'):a[field]=tail[field]
                    game.players[i]=a
                    game.stats[i]=dict(jumps=0,falls=0,gems=0)
                    pr=game.profile(i)
                    pr.update(name=str(m.get('name','')).strip()[:12] or f'P{i+1}',
                              hat=str(m.get('hat',''))[:4],suit=str(m.get('suit',''))[:12])
                    if old and round_id==game.round_id:
                        game.profiles[i]=pr_old
                        game.stats[i]=score
                        if not game.L['chain']:
                            game.players[i]=dict(previous,d=0,j=False)
                    if game.L.get('arc') and not (old and round_id==game.round_id):
                        game.team[i]=len(game.players)%2
                await s.send_json(dict(id=i,key=key))
            elif cmd=='ready' and i is not None:
                pr=game.profile(i)
                pr['ready']=not pr['ready']
            elif cmd=='action' and i is not None:arcade.action(game,i)
            elif cmd=='emote' and i is not None:
                game.profile(i).update(emoji=str(m.get('emoji',''))[:3],until=game.tick+120)
            elif cmd=='input' and i is not None and m.get('d') in (-1,0,1):
                a=game.players[i]
                a['d']=int(m['d'])
                if m.get('jump') and game.mode=='play' and not game.paused:
                    a['j']=True
                    game.stats[i]['jumps']+=1
            elif host:
                n=game.L['n']
                if cmd=='pause' and game.mode=='play':game.paused=not game.paused
                if cmd=='kick' and type(m.get('i'))==int and m['i'] in owners:
                    victim=owners[m['i']]
                    if victim is not s:
                        leave(m['i'],victim)
                        await victim.close(code=4001)
                if cmd=='lobby':
                    game.reset(n,'lobby')
                    for pr in game.profiles.values():pr['ready']=False
                if cmd=='start' and len(game.players)>=2:
                    target=m.get('n',n)
                    if 'n' in m:game.wild=bool(m.get('wild'))
                    if type(target)==int and 0<=target<236:game.reset(target,room=0 if 'n' in m else game.L['room'])
                if cmd=='next' and game.mode=='clear' and len(game.players)>=2:game.reset(n+1)
    finally:
        clients.discard(s)
        if i is not None and owners.get(i) is s:
            saved[key]=(asyncio.get_running_loop().time()+30,i,key,game.players[i],game.profile(i),game.stats[i],game.round_id)
            leave(i,s)
    return s

async def loop(app):
    async def run():
        clock=asyncio.get_running_loop().time
        due=clock()
        while True:
            for _ in range(2):game.step()
            if clients:
                data=json.dumps(game.state(),separators=(',',':'))
                await asyncio.gather(*(s.send_str(data) for s in list(clients)),return_exceptions=True)
            due=max(due+1/30,clock()-.05)
            await asyncio.sleep(max(0,due-clock()))
    task=asyncio.create_task(run())
    yield
    task.cancel()
    await asyncio.gather(task,return_exceptions=True)

async def asset(req):
    return web.FileResponse(ROOT/req.match_info['name'])

app=web.Application()
app.router.add_get('/{name:game.js|music.wav|effects.wav}',asset)
app.add_routes([web.get('/',index),web.get('/ws',ws),web.get('/qr/{i:[0-9]+}',qr)])
app.cleanup_ctx.append(loop)
async def launch(app):
    url=f'http://127.0.0.1:{PORT}/#{TOKEN}'
    print('Host',url,'Players',urls)
    asyncio.get_running_loop().call_later(.6,webbrowser.open,url)

if __name__=='__main__':
    app.on_startup.append(launch)
    web.run_app(app,host='0.0.0.0',port=PORT)
