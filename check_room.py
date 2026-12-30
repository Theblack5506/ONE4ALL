import asyncio
from aiohttp.test_utils import TestClient, TestServer
from server import app,TOKEN

async def check():
    async with TestClient(TestServer(app)) as c:
        assert (await c.get('/')).status==200
        host=await c.ws_connect('/ws?key='+TOKEN)
        info=await host.receive_json()
        assert info['host']
        for i in range(len(info['urls'])):
            assert (await (await c.get('/qr/'+str(i))).read()).startswith(b'\x89PNG')
        for i in range(9):
            s=await c.ws_connect('/ws')
            assert not (await s.receive_json())['host']
            await s.send_json(dict(cmd='join'))
            while True:
                m=await s.receive_json()
                if 'id' in m:break
            assert m['id']==(i if i<8 else None)
        await s.send_json(dict(cmd='start'))
        await asyncio.sleep(.1)
        assert len(info['rooms'])==100 and info['rooms'][99]==3
        await host.send_json(dict(cmd='start',n=99))
        while True:
            m=await host.receive_json(timeout=2)
            if m['mode']=='play':
                assert m['L']['n']==99 and len(m['players'])==8
                break
        await host.send_json(dict(cmd='lobby'))
        assert len(info['tricks'])==len(info['extra'])==100
        await host.send_json(dict(cmd='start',n=199))
        for _ in range(60):
            m=await host.receive_json(timeout=2)
            if m['mode']=='play' and m['L']['n']==199:
                assert m['L']['rooms']==3 and m['L']['traps']
                break
        else:raise AssertionError('Trap Party failed to start')
        print('Lobby, QR, capacity and both campaigns passed')
asyncio.run(check())

