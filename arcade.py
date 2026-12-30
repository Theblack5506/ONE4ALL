"""Scrolling expedition and arcade rules. Positions use world coordinates."""
import math, random

MODES=['Race','Survival','Infection','Chaos','Team Battle','Endless']
EVENTS=['Boulder','Crusher','Ghost bridge','Glove','Runaway','Swap','False finish','Gravity']
def start(g,n):
    mode='Adventure' if n<230 else MODES[n-230]
    rng=random.Random(n if n!=235 else None)
    boss=n in (209,219,229)
    count=19 if n<230 else (60 if mode=='Chaos' else 13)
    p=[[57,450]]
    for j in range(1,count):
        h=max(90,min(450,p[-1][1]+rng.choice([-55,-36,0,32])))
        if j in (3,4,5,6,7):h=p[-1][1]
        if mode in ('Survival','Infection'):h=450
        p.append([57+108*j,h])
    if mode in ('Survival','Infection'):p=p[:8]
    event=EVENTS[(n-200)%8] if n<230 else ''
    if boss:event='Guardian'
    g.L=dict(n=n,world=mode,p=p,width=88,chain=215 if n<230 and n%5==3 else 0,
             room=0,rooms=1,arc=True,hazards=[],period=200,ice=[],springs=[],moving=[],
             pads=[],relays=[],gems=[],duration=1,ordered=False)
    g.arc=dict(event=event,hp=(3+n//10-20 if boss else 0),shots=[],objects=[],wave=1,
               rule='',winner='',flip=False,teamKeys=[[],[]],fake=0,wall=0,bridge=False)
    if n<230:
        g.arc['objects']=[dict(x=p[3][0],y=p[3][1],v=0,kind=['Crate','Ball','Anvil'][n%3],done=False)]
    g.held={}
    g.out=set()
    g.infected=set()
    g.team={i:j%2 for j,i in enumerate(g.players)}
    g.open=True
    for j,a in enumerate(g.players.values()):
        if mode in ('Survival','Infection'):
            a.update(x=p[j][0],base=j)
    if mode=='Infection' and g.players:g.infected.add(next(iter(g.players)))

def action(g,i):
    if g.mode!='play' or g.paused:return
    a=g.players[i]
    if not g.L.get('arc'):
        if g.L['chain']:rescue(g,i)
        return
    if i in g.held:
        b=g.players[g.held.pop(i)]
        b.update(v=-570,vx=a['face']*7,base=-1,thrown=20)
        return
    if g.L['chain'] and rescue(g,i):return
    if g.arc['hp'] and a['x']>g.L['p'][-5][0]-70 :
        if g.tick<a.get('reload',0):return
        g.arc['shots'].append([a['x'],a['y']-20,8])
        a['reload']=g.tick+35
        return
    if i in g.held.values() or i in g.out:return
    for j,b in g.players.items():
        if j!=i and j not in g.held and j not in g.held.values() and j not in g.out and abs(a['x']-b['x'])<46 and abs(a['y']-b['y'])<55:
            g.held[i]=j
            break

def rescue(g,i):
    a=g.players[i]
    if a['base']<0:return False
    ids=list(g.players)
    for j,b in g.players.items():
        if abs(ids.index(j)-ids.index(i))==1 and b['base']<0 and b['y']>a['y']+25:
            b.update(x=a['x'],y=a['y']-10,v=-290,base=-1)
            return True
    return False

def step(g):
    L=g.L
    p=L['p']
    A=g.arc
    t=g.tick
    mode=L['world']
    end=p[-1][0]
    event=A['event']
    ids=set(g.players)
    g.held={i:j for i,j in g.held.items() if i in ids and j in ids}
    g.out.intersection_update(ids)
    g.infected.intersection_update(ids)
    if mode=='Infection' and not g.infected:g.infected.add(min(ids))
    if mode=='Team Battle' and len({g.team[i] for i in ids})<2:
        g.team[max(ids)]=1-g.team[min(ids)]
    if mode=='Chaos':A['rule']=['Moon jumps','Ice boots','Turbo','Upside down'][t//900%4]
    # Simulate in the frame of the active surface. When gravity changes,
    # preserve height above the old surface and reverse vertical velocity.
    flip=A['rule']=='Upside down' or event=='Gravity' and t//420%2==1
    if A['flip']!=flip:
        A['flip']=flip
        for a in g.players.values():
            surface=min(p,key=lambda point:abs(point[0]-a['x']))[1]
            a.update(y=min(surface-8,2*surface-176-a['y']),v=-a['v'],base=-1)
    if event=='Swap' and t%540==0:
        a,b=random.sample(list(g.players.values()),2)
        for key in ('x','y','base','v'):a[key],b[key]=b[key],a[key]
    if event=='Runaway':
        p[10][0]=1137+36*math.sin(t/29) if any(abs(a['x']-1137)<180 for a in g.players.values()) else 1137
    if event=='Ghost bridge' and any(a['base']==8 for a in g.players.values()):A['bridge']=True
    if event in ('Boulder','Crusher'):
        A['wall']=max(0,max(0,t-300)%1800*(1.05 if event=='Boulder' else .82)-70)
    if A['hp'] and t%100==0:A['shots'].append([end-25,p[-1][1]-25,-4])
    if mode=='Survival' and t%max(36,125-t//100)==0:A['shots'].append([end+40,430,-4-t/700])
    for s in A['shots']:
        s[0]+=s[2]
        if s[2]>0:
            s[1]+=(p[-1][1]-42-s[1])*.1
            if s[0]>=end-25:
                A['hp']=max(0,A['hp']-1)
                s[0]=-200
    A['shots']=[s for s in A['shots'] if -50<s[0]<end+80 and (not A['hp'] or s[0]>end-510)]
    for o in A['objects']:
        if o['done']:continue
        near=[a for a in g.players.values() if a['d']==1 and 0<=o['x']-a['x']<=55 and abs(a['y']-o['y'])<30]
        if len(near)>=(2 if o['kind']=='Anvil' else 1):o['v']=4.5
        o['x']+=o['v']
        o['v']*=.98 if o['kind']=='Ball' else .6
        if o['x']>=p[6][0]-15:o.update(done=True,x=p[6][0])
    pull=g.tension()
    def finish(title):
        A['winner']=title
        g.mode='clear' if L['n']<229 else 'win'
    for i,a in g.players.items():
        if i in g.out or i in g.held.values():continue
        x,y=a['x'],a['y']
        b=a['base']
        if a['d']:a['face']=a['d']
        if a.get('thrown',0):a['thrown']-=1
        else:
            accel=.2 if A['rule']=='Ice boots' else .8
            a['vx']+=max(-accel,min(accel,a['d']*(6 if A['rule']=='Turbo' else 4.4)-a['vx']))
        if a['j'] and b>=0:a['v']=-660 if A['rule']=='Moon jumps' else -550
        a['j']=False
        x=max(20,min(end+30,x+a['vx']+pull[i]))
        if A['objects'] and not A['objects'][0]['done'] and x>A['objects'][0]['x']-24 and y>p[3][1]-44:
            x=A['objects'][0]['x']-24
        a['v']+=24
        ny=y+a['v']/60
        base=-1
        for j,(px,py) in enumerate(p):
            if event=='Ghost bridge' and j==9 and not A['bridge']:continue
            if abs(x-px)<=54 and y<=py<=ny:
                ny=py;base=j
                if b<0:a['land']=t
                a['v']=0
                break
        for j,c in g.players.items():
            if j!=i and j not in g.out and c['base']>=0 and c['y']>y+1 and abs(x-c['x'])<23 and y<=c['y']-32<=ny:
                base=len(p)+j;ny=c['y']-32;a['v']=0
        if event=='Glove' and base in (8,12) and t%140>94:
            a.update(v=-610,vx=-6,thrown=15)
        a.update(x=x,y=ny,base=base)
        hit=any(s[2]<0 and abs(x-s[0])<20 and abs(ny-15-s[1])<22 for s in A['shots'])
        if ny>560 or hit or x<A['wall']-8:
            g.misses+=1
            if mode=='Adventure':g.slow=14
            g.stats[i]['falls']+=1
            if mode=='Survival':g.out.add(i)
            checkpoint=max(0,min(len(p)-2,int((x-57)//432)*4))
            if A['wall']:checkpoint=min(len(p)-2,max(checkpoint,int(A['wall']/108)+1))
            if L['chain']:checkpoint=max(0,min(len(p)-2,round((next(c['x'] for c in g.players.values() if c!=a)-57)/108)))
            a.update(g.spawn(i))
            a.update(x=p[checkpoint][0],y=p[checkpoint][1],base=checkpoint)
            g.held.pop(i,None)
            continue
        if mode=='Team Battle' and base in (3,7,10) and base not in A['teamKeys'][g.team[i]]:
            A['teamKeys'][g.team[i]].append(base)
        if base==len(p)-1:
            if mode in ('Race','Chaos'):finish(g.profile(i)['name']+' wins!');return
            if mode=='Team Battle' and len(A['teamKeys'][g.team[i]])==3:
                finish(['Mint','Rose'][g.team[i]]+' wins!');return
    for i,j in list(g.held.items()):
        a,b=g.players[i],g.players[j]
        if b['j']:g.held.pop(i);b['j']=False
        else:b.update(x=a['x'],y=a['y']-33,v=0,base=-1)
    if mode=='Survival' and len(ids-g.out)<=1:
        finish(g.profile(next(iter(ids-g.out)))['name']+' survives!' if ids-g.out else 'Draw!')
    if mode=='Infection':
        if t>180:
            for j in list(g.infected):
                a=g.players[j]
                g.infected.update(i for i,b in g.players.items() if math.hypot(a['x']-b['x'],a['y']-b['y'])<33)
        if ids==g.infected:finish('Infected win!')
        elif t>=3600:finish('Runners win!')
    if mode in ('Adventure','Endless') and all(a['x']>=end-48 and a['base']>=0 for a in g.players.values()) and not A['hp'] and all(o['done'] for o in A['objects']):
        if mode=='Endless':
            wave=A['wave']+1
            g.reset(235);g.arc['wave']=wave
        elif event=='False finish' and not A['fake']:
            A['fake']=t+100
        elif event!='False finish' or A['fake']<0:finish('Expedition complete!')
    if A['fake']>0 and t>=A['fake']:
        A['fake']=-1
        p.extend([[end+108*j,p[-1][1]+25*j] for j in (1,2,3)])


