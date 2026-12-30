from pathlib import Path
import os,sys
os.chdir(Path(__file__).resolve().parents[1])
sys.path.insert(0,str(Path.cwd()))
s=Path('check_browser.py').read_text()
a=s.index('                await js("$')
b=s.index('    finally:',a)
s=s[:a]+'''                import base64
                for suit in range(4):
                    data=await js("""(()=>{
                    const c=$('scene'),suit="""+str(suit)+"""
                    c.width=1280;c.height=1024
                    const g=c.getContext('2d')
                    g.scale(2.5,2.5)
                    for(let i=0;i<8;i++)for(let f=0;f<10;f++){
                       time=f<2?1+f*.5:((f-2)*Math.PI/3-i)/19+Math.PI*2*19/19
                       avatar(g,{profiles:{[i]:{suit:['Classic','Ninja','Star','Robot'][suit]}},tick:80},
                         {i,face:1,v:f===9?500:0,vx:f>=2&&f<8?4:0,land:0,base:f>=8?-1:0},(128*f+64)/2.5,(128*i+117)/2.5,colors[i])
                    }
                    return c.toDataURL()
                    })()""")
                    Path('android/assets/suit%d.png'%suit).write_bytes(base64.b64decode(data.split(',')[1]))
                data=await js("""(()=>{const c=$('scene');c.width=c.height=192;box(0,0,192,192,40,'#101831');ctx.scale(3.5,3.5);time=1;avatar(ctx,{profiles:{0:{}},tick:80},{i:0,face:1,v:0,vx:0,land:0,base:0},27,47,colors[0]);return c.toDataURL()})()""")
                Path('android/res/drawable/crew.png').write_bytes(base64.b64decode(data.split(',')[1]))
'''+s[b:]
exec(s)
