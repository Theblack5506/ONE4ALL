from server import Game

def trigger(n,j):
    g=Game()
    g.players={i:g.spawn(i) for i in range(2)}
    g.reset(n)
    x,y=g.L['p'][j]
    if g.L['chain']:
        px,py=g.L['p'][j-1]
        g.players[1].update(x=px,y=py,base=j-1)
    g.players[0].update(x=x,y=y,base=j)
    g.step()
    assert g.armed[j]==1
    for _ in range(g.L['warning']-1):g.step()
    assert g.players[0]['base']==j and not g.misses
    g.step()
    return g

floor=trigger(100,3)
assert floor.players[0]['base']==-1
for _ in range(80):floor.step()
assert floor.misses==1 and not floor.armed
spikes=trigger(101,4)
assert spikes.misses==1 and spikes.players[0]['base']==0
shove=trigger(104,3)
assert shove.players[0]['x']>shove.L['p'][3][0]
team=trigger(103,3)
assert team.misses==1 and not team.armed
print('Warning, collapse, recovery, spikes, shove and chain reset passed')

