import asyncio,subprocess,os,sys,tempfile,json,shutil
from pathlib import Path
from aiohttp import ClientSession,web
from server import app,game,TOKEN
async def main():
    runner=web.AppRunner(app)
    await runner.setup()
    site=web.TCPSite(runner,'127.0.0.1',0)
    await site.start()
    port=runner.addresses[0][1]
    profile=Path(tempfile.mkdtemp(dir=Path.cwd(),prefix='edge-test-'))
    exe=r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
    proc=subprocess.Popen([exe,'--headless=new','--no-first-run','--disable-background-networking','--disable-gpu','--remote-debugging-port=0','--user-data-dir='+str(profile),'about:blank'],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,creationflags=subprocess.CREATE_NO_WINDOW)
    try:
        async with ClientSession() as client:
            for _ in range(100):
                if (profile/'DevToolsActivePort').exists():break
                await asyncio.sleep(.1)
            debug=(profile/'DevToolsActivePort').read_text().splitlines()[0]
            tabs=await (await client.get('http://127.0.0.1:'+debug+'/json')).json()
            tab=next(t for t in tabs if t['type']=='page')
            async with client.ws_connect(tab['webSocketDebuggerUrl']) as ws:
                seq=0
                async def call(method,**params):
                    nonlocal seq
                    seq+=1
                    await ws.send_json(dict(id=seq,method=method,params=params))
                    while True:
                        m=await ws.receive_json(timeout=8)
                        if m.get('method')=='Runtime.exceptionThrown':raise AssertionError(str(m)[:800])
                        if m.get('id')==seq:return m['result']
                async def js(expression):
                    result=await call('Runtime.evaluate',expression=expression,returnByValue=True)
                    assert 'exceptionDetails' not in result,result
                    return result['result'].get('value')
                await call('Runtime.enable')
                await call('Page.navigate',url=f'http://127.0.0.1:{port}/#{TOKEN}')
                await asyncio.sleep(1)
                assert await js('host && catalog.rooms.length===100')
                await js("$('join').click()")
                await asyncio.sleep(.2)
                game.players[1]=game.spawn(1)
                game.stats[1]=dict(jumps=0,gems=0,falls=0)
                assert await js("$('tricky').click();$('levels').length") == 100
                assert await js("$('adv').click();$('levels').length") == 30
                assert await js("$('versus').click();$('levels').length") == 6
                game.wild=True
                for n in (0,100,101,102,103,104,105,106,200,209,230,231,232,233,234,235):
                    game.reset(n)
                    await asyncio.sleep(.22)
                    assert await js('state.L.n')==n
                    await js('draw(state)')
                assert await js("""(()=>{
                    const crew=Array.from({length:8},(_,i)=>({i,screenX:57+i*3,y:450}))
                    const profiles=crew.map((a,i)=>({name:'Crewmate'+i,until:200,emoji:'GG'}))
                    const log=[],original=ctx.fillText
                    ctx.save();ctx.translate(0,600);ctx.scale(1,-1)
                    ctx.fillText=function(name,x,y){if(name!=='GG')log.push([name,x,y,this.getTransform().d])}
                    nameplates({profiles,L:{arc:true},tick:1},crew)
                    ctx.fillText=original;ctx.restore()
                    return log.length===8 && log.every(([n,x,y,d],i)=>d===1 && n==='Crewmate'+i &&
                        log.slice(i+1).every(([m,u,v])=>Math.abs(x-u)>110||Math.abs(y-v)>=26))
                })()""")
                if '--preview' in sys.argv:
                    import base64
                    data=await js("""(()=>{
                    let canvas=$('scene');canvas.width=1120;canvas.height=430
                    box(0,0,1120,430,0,'#101831')
                    time=1.1;id=null
                    let s={L:{chain:0},tick:100,profiles:{},players:[]}
                    ;['Classic','Ninja','Star','Robot'].forEach((suit,i)=>{
                    let x=140+i*280
                    box(x-130,14,260,402,24,'#1d2948')
                    s.profiles[i]={name:['Mona','Omar','Lina','Ziad'][i],suit,hat:'',until:0}
                    s.players.push({i,x:x/5.2,y:320/5.2,base:0,v:0,vx:0,face:1,land:0})
                    label(suit,x,378,24,colors[i])
                    })
                    ctx.scale(5.2,5.2);characters(s);return canvas.toDataURL()
                    })()""")
                    Path('player-names.png').write_bytes(base64.b64decode(data.split(',')[1]))
                print('Edge rendered both campaigns, adventure, boss and six modes')
    finally:
        proc.terminate()
        proc.wait(timeout=8)
        await runner.cleanup()
        await asyncio.sleep(.5)
        if profile.resolve().parent==Path.cwd() and profile.name.startswith('edge-test-'):shutil.rmtree(profile,ignore_errors=True)
asyncio.run(main())
