import asyncio
from aiohttp.test_utils import TestClient,TestServer
from server import app,TOKEN
async def test():
    async with TestClient(TestServer(app)) as c:
        async def until(s,predicate):
            for _ in range(75):
                m=await s.receive_json(timeout=3)
                if predicate(m):return m
            raise AssertionError('No matching update')
        async def join(name,resume=''):
            s=await c.ws_connect('/ws')
            await s.receive_json()
            await s.send_json(dict(cmd='join',name=name,resume=resume))
            return s,await until(s,lambda m:'id' in m)
        h=await c.ws_connect('/ws?key='+TOKEN)
        await h.receive_json()
        a,seat=await join('Amber')
        b,_=await join('Blue')
        await a.send_json(dict(cmd='ready'))
        await until(h,lambda m:m['profiles'].get('0',{}).get('ready'))
        await h.send_json(dict(cmd='start',n=200))
        await until(h,lambda m:m['mode']=='play')
        await a.send_json(dict(cmd='pause'))
        await asyncio.sleep(.1)
        assert not (await h.receive_json())['paused']
        await h.send_json(dict(cmd='pause'))
        m=await until(h,lambda m:m['paused'])
        assert (await h.receive_json())['tick']==m['tick']
        await a.close()
        await until(h,lambda m:len(m['players'])==1)
        a,recovered=await join('Changed',seat['key'])
        assert recovered['id']==seat['id']
        await until(h,lambda m:m['profiles'].get('0',{}).get('name')=='Amber')
        await h.send_json(dict(cmd='kick',i=1))
        await until(h,lambda m:len(m['players'])==1)
        print('Profiles, ready, host pause, resume identity and kick passed')
asyncio.run(test())
