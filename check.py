from server import Game, MAPS, CHAINS, ALL_ROOMS as ROOMS

def chained(g):
    L=g.L
    crew=list(g.players.values())
    def jump(group,j):
        for a in group:a['j']=True
        for _ in range(80):
            for a in group:
                dx=L['p'][j][0]-a['x']-a['vx']*3
                a['d']=0 if abs(dx)<4 else (1 if dx>0 else -1)
            g.step()
            assert g.players[0] is crew[0],(L['n'],j,'regroup')
            if all(a['base']==j for a in group):break
        assert all(a['base']==j for a in group),(L['n'],j,group)
        for a in group:a['d']=0
    for j in range(1,10):
        if j in L['hazards']:
            while g.tick%L['period']:g.step()
        if not g.open and j==L['pads'][1]:
            jump(crew[1::2],j)
            for _ in range(L['duration']):g.step()
            jump(crew[::2],j)
        else:jump(crew,j)
    assert g.mode in ('transition','clear','win'),(L['n'],g.stage,g.got)

def play(n,count):
    g=Game()
    for i in range(count):g.players[i]=g.spawn(i)
    g.reset(n)
    for room in range(ROOMS[n]):
        assert g.L['room']==room
        solve(g,n,count)
        if room+1<ROOMS[n]:
            assert g.mode=='transition'
            for _ in range(120):g.step()
    assert g.mode==('win' if n in (99,199) else 'clear')

def solve(g,n,count):
    L=g.L
    if L['chain'] or n>=100:return chained(g)
    def move(i,target):
        a=g.players[i]
        while a['base']!=target:
            old=a['base']
            j=old+(1 if target>old else -1)
            if j in L['hazards'] and g.tick%L['period']>L['period']*.7-70:
                while g.tick%L['period']:g.step()
            a['j']=True
            for _ in range(80):
                dx=L['p'][j][0]-a['x']-a['vx']*3
                a['d']=0 if abs(dx)<4 else (1 if dx>0 else -1)
                g.step()
                if a['base']>=0:break
            assert g.players[i] is a and a['base']==j,(n,count,i,old,j,a)
            a['d']=0

    for stage,pads in enumerate(L['relays']):
        for i,p in enumerate(pads[:count]):move(i,p)
        for _ in range(L['duration']):g.step()
        assert g.stage>=stage+1,(n,stage,g.players)
    assert g.open
    for p in L['gems']:move(0,p)
    for i in range(count):move(i,9)
    assert g.mode in ('transition','clear','win'),(n,g.got)
if __name__=='__main__':
    assert len(set(sum(MAPS,[])))==sum(ROOMS)
    for n in range(len(MAPS)):
        for count in (range(2,9) if n in CHAINS or n>=100 else (2,8)):play(n,count)
    print('All campaign checks passed')
