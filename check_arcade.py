from server import Game
import arcade

def new(n,size=2):
    g=Game()
    g.players={i:g.spawn(i) for i in range(size)}
    g.reset(n)
    return g

def walk(g):
    for tick in range(3400):
        if g.mode!='play':return
        for i,a in g.players.items():
            p=g.L['p']
            base=a['base']
            if base>=0:
                a['target']=min(len(p)-1,base+1)
                if base<len(p)-1 and not (2<=base<=6 and p[base][1]==p[base+1][1]):
                    a['j']=True
            goal=p[a.get('target',0)][0]
            dx=goal-a['x']-a['vx']*3
            a['d']=0 if abs(dx)<4 else (1 if dx>0 else -1)
            if g.arc['hp'] and a['x']>p[-5][0]-70:arcade.action(g,i)
        g.step()
    raise AssertionError((g.L['n'],g.players[0],g.arc))

if __name__=='__main__':
    for n in range(200,230):
        for size in (2,8):
            g=new(n,size)
            walk(g)
            assert g.mode in ('clear','win')
    print('Adventure passed')
    for n in (230,233,234):
        g=new(n)
        walk(g)
        assert g.mode=='win'
    g=new(231)
    for _ in range(400):g.step()
    assert g.mode=='win'
    g=new(232)
    g.players[1]['x']=57
    for _ in range(190):g.step()
    assert g.mode=='win'
    g=new(235)
    for a in g.players.values():a.update(x=g.L['p'][-1][0],y=g.L['p'][-1][1],base=12)
    g.step()
    assert g.arc['wave']==2
    g=new(200)
    arcade.action(g,0)
    assert g.held[0]==1
    arcade.action(g,0)
    assert g.players[1]['v']<0
    g=new(203)
    g.players[1].update(y=500,base=-1)
    arcade.action(g,0)
    assert g.players[1]['v']<0
    print('Six arcade modes, throw and rescue passed')
