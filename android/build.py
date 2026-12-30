from pathlib import Path
import os,sys,zipfile,subprocess,struct
here=Path(__file__).resolve().parent
os.chdir(here)
sys.path.insert(0,str(here.parent))
from server import level,ALL_ROOMS,Game
out=here/'out'
classes=out/'classes'
classes.mkdir(exist_ok=True,parents=True)
os.environ['JAVA_TOOL_OPTIONS']='-XX:+UseSerialGC -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1 -Xms8m -XX:ReservedCodeCacheSize=32m'
os.environ['TMP']=os.environ['TEMP']=str(out)
with open('assets/maps.bin','wb') as f:
    def num(*v): f.write(struct.pack('>'+'i'*len(v),*map(int,v)))
    def vec(v):num(len(v),*v)
    for n in range(236):
        count=ALL_ROOMS[n]+int(n%10==9) if n<200 else 1
        num(count)
        for r in range(count):
            if n<200:
                L=level(n,r%ALL_ROOMS[n])
                if r==ALL_ROOMS[n]:
                    L['chain']=max(L['chain'],205-4*((n%100)//10))
            else:
                g=Game();g.reset(n);L=g.L
            b=L['world'].encode()
            f.write(struct.pack('>H',len(b))+b)
            num(L['width'],L['chain'],L['period'],L['duration'],L.get('warning',0),L['ordered'])
            for a in zip(*L['p']):vec(a)
            for key in ['gems','springs','hazards','moving','ice']:vec(L[key])
            vec([ord(L.get('traps',{}).get(i,'.')) for i in range(len(L['p']))])
            num(len(L['relays']))
            for row in L['relays']:vec(row)
jdk=Path(os.environ['BUILD_JDK'])/'bin'
sdk=Path(os.environ['ANDROID_SDK_ROOT'])
tools=sdk/'build-tools/35.0.0'
jar=sdk/'platforms/android-35/android.jar'
def call(*args):subprocess.run(list(map(str,args)),check=True)
java=jdk/'java.exe'
call(jdk/'javac.exe','-J-Xmx96m','-encoding','UTF-8','--release','8','-cp',jar,'-d',classes,*here.glob('*.java'))
call(java,'-Xmx160m','-cp',classes,'game.one4all.Smoke')
if '--test' in sys.argv:sys.exit()
call(java,'-Xmx160m','-cp',tools/'lib/d8.jar','com.android.tools.r8.D8','--min-api','26','--lib',jar,'--output',out,*[c for c in classes.rglob('*.class') if not c.name.startswith('Smoke')])
call(tools/'aapt.exe','package','-f','-M','AndroidManifest.xml','-I',jar,'-S','res','-A','assets','-F',out/'raw.apk')
with zipfile.ZipFile(out/'raw.apk','a') as z:z.write(out/'classes.dex','classes.dex',zipfile.ZIP_DEFLATED)
call(tools/'zipalign.exe','-f','4',out/'raw.apk',out/'aligned.apk')
key=here/'local-debug.jks'
if not os.environ.get('ONE4ALL_STORE_PASS'):
    from getpass import getpass
    os.environ['ONE4ALL_STORE_PASS']=getpass('Local keystore password: ')
if not key.exists():call(jdk/'keytool.exe','-genkeypair','-storetype','JKS','-keystore',key,'-storepass:env','ONE4ALL_STORE_PASS','-keypass:env','ONE4ALL_STORE_PASS','-alias','androiddebugkey','-keyalg','RSA','-keysize','2048','-validity','10000','-dname','CN=ONE4ALL Debug')
sign=[java,'-Xmx96m','-jar',tools/'lib/apksigner.jar']
call(*sign,'sign','--ks',key,'--ks-pass','env:ONE4ALL_STORE_PASS','--out','ONE4ALL.apk',out/'aligned.apk')
call(*sign,'verify','--verbose','ONE4ALL.apk')
print('APK bytes',Path('ONE4ALL.apk').stat().st_size)
