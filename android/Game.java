package game.one4all;
import java.io.*;
import java.util.*;
import static java.lang.Math.*;

final class Game {
 static final int LOBBY=0,PLAY=1,PAUSE=2,CLEAR=3;
 static final String[] EVENTS={"Boulder","Crusher","Ghost bridge","Glove","Runaway","Swap","False finish","Gravity"};
 static class MapData {
  String name; int w,chain,period,hold,warn,order;
  int[] x,y,gems,springs,sparks,moving,ice,trap; int[][] pads;
  static int[] vec(DataInputStream d)throws IOException{
   int[] a=new int[d.readInt()];for(int j=0;j<a.length;j++)a[j]=d.readInt();return a;
  }
  MapData(DataInputStream d)throws IOException{
   name=d.readUTF();w=d.readInt();chain=d.readInt();period=d.readInt();hold=d.readInt();warn=d.readInt();order=d.readInt();
   x=vec(d);y=vec(d);gems=vec(d);springs=vec(d);sparks=vec(d);moving=vec(d);ice=vec(d);trap=vec(d);
   pads=new int[d.readInt()][];for(int j=0;j<pads.length;j++)pads[j]=vec(d);
  }
 }
 static MapData[][] load(InputStream stream)throws IOException{
  MapData[][] maps=new MapData[236][];
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(stream))){
   for(int i=0;i<maps.length;i++){maps[i]=new MapData[d.readInt()];for(int j=0;j<maps[i].length;j++)maps[i][j]=new MapData(d);}
  }return maps;
 }
 static class P {
  String name; int suit,dir,base,face=1,deaths,team,carry=-1,launch,grace,buffer,cool,emote; float x,y,v,vx;
  boolean ready,out,infected,jump;
  P(String s,int c){name=s;suit=c;}
 }
 final MapData[][] maps;
 Route route;
 final P[] crew=new P[8];
 int n,room,t,mode,stage,charge,mask,hp,win=-1,wave,seed,keys0,keys1,lie;
 boolean wild,bridge;
 float crate,wall;
 int[] arm=new int[10]; MapData m;
 ArrayList<float[]> shots=new ArrayList<>();
 Game(MapData[][] maps){this.maps=maps;select(0,0,LOBBY);}
 int size(){int c=0;for(P p:crew)if(p!=null)c++;return c;}
 int last(){return m.x.length-1;}
 boolean arcade(){return n>=200;}
 static boolean finale(int level){return level<230&&level%10==9;}
 boolean lastTrial(){return n<200&&finale(n)&&room==maps[n].length-1;}
 int bossLife(){return 5+2*((n-200)/10)+max(0,size()-2);}
 boolean enraged(){return hp>0&&hp*2<=bossLife();}
 boolean boss(){return n>=200&&n<230&&n%10==9;}
 int event(){return boss()?-1:n>=200&&n<230?(n-200)%8:wild&&n>=100&&n<200?(n+room-100)%7:-1;}
 boolean flip(){return event()==7&&t/420%2==1||n==233&&t/900%4==3;}
 int height(int j){return n==235?400-(int)(55*sin(j*1.03+seed*.01)):m.y[j];}
 static boolean has(int[] a,int j){for(int k:a)if(k==j)return true;return false;}
 float x(int j){
  float dx=has(m.moving,j)?(float)((9+min(n,51)*.14)*sin(t/(53-min(n,51)*.5)+j)):0;
  if(event()==4&&j==(arcade()?10:3))dx=24*(float)sin(t*.05);
  return m.x[j]+dx;
 }
 int pads(){return open()?0:min(size(),m.pads[stage].length);}
 boolean open(){return stage>=m.pads.length;}
 boolean pad(int j){for(int i=0;i<pads();i++)if(m.pads[stage][i]==j)return true;return false;}
 boolean occupied(int j){for(P p:crew)if(p!=null&&p.base==j)return true;return false;}
 boolean live(int j){return j<10&&arm[j]>0&&t-arm[j]>=m.warn;}
 boolean spike(int j){return live(j)&&m.trap[j]=='s'||has(m.sparks,j)&&t%m.period>=.7*m.period;}
 boolean gap(int j){return live(j)&&m.trap[j]=='f'||event()==2&&!bridge&&j==(arcade()?9:4);}
 void spawn(P p,int j){p.base=j;p.x=x(j);p.y=height(j);p.v=p.vx=0;p.jump=false;p.carry=-1;p.grace=p.buffer=p.launch=0;}
 synchronized void select(int level,int r,int state){
  n=level;room=r;m=maps[n][room];mode=state;t=stage=charge=mask=keys0=keys1=lie=0;win=-1;
  wall=0;bridge=false;shots.clear();Arrays.fill(arm,0);seed=new Random().nextInt(10000);
  hp=boss()?bossLife():0;crate=n>=200&&n<230?x(3):0;
  route=arcade()?null:new Route(this);
  int k=0;for(P p:crew)if(p!=null){
   p.team=k%2;p.out=false;p.infected=n==232&&k==0;p.dir=p.cool=p.emote=p.deaths=0;
   if(route!=null)route.spawn(p,0);else spawn(p,n==231||n==232?k:0);k++;
  }
 }
 synchronized int join(String name,int suit){
  if(mode!=LOBBY&&n>=230)return -1;
  for(int i=0;i<8;i++)if(crew[i]==null){
   P p=new P(name.trim().isEmpty()?"P"+(i+1):name.trim().substring(0,min(12,name.trim().length())),max(0,min(3,suit)));
   if(route!=null)route.spawn(p,route.checkpoint);else spawn(p,0);
   if(m.chain>0)for(P a:crew)if(a!=null){p.x=a.x;p.y=a.y;p.base=a.base;}
   crew[i]=p;return i;
  }return -1;
 }
 synchronized void leave(int i){
  crew[i]=null;for(P p:crew)if(p!=null&&p.carry==i)p.carry=-1;
  if(n==232){for(P p:crew)if(p!=null&&p.infected)return;for(P p:crew)if(p!=null){p.infected=true;break;}}
 }
 synchronized void input(int i,int bits){
  P p=crew[i];if(p==null)return;
  p.dir=(bits&2)/2-(bits&1);
  if((bits&16)!=0)p.ready=!p.ready;
  if(mode!=PLAY||p.out)return;
  if((bits&4)!=0)p.jump=true;
  if((bits&32)!=0)p.emote=t+120;
  if((bits&8)==0)return;
  if(p.carry>=0){P q=crew[p.carry];p.carry=-1;q.v=-570;q.vx=7*p.face;q.launch=18;q.base=-1;return;}
  if(hp>0&&p.x>x(last()-5)){
   if(t>=p.cool){shots.add(new float[]{p.x,p.y-20,8});p.cool=t+32;}return;
  }
  if(m.chain>0&&p.base>=0)for(P q:crew)if(q!=null&&q.base<0&&q.y>p.y+20&&abs(p.x-q.x)<m.chain+35){
   q.x=p.x;q.y=p.y-12;q.v=-270;return;
  }
  if(route!=null){route.action(p);return;}
  if(carried(i))return;
  for(int k=0;k<8;k++){P q=crew[k];if(q!=null&&k!=i&&!q.out&&q.carry<0&&!carried(k)&&abs(q.x-p.x)<44&&abs(q.y-p.y)<48){p.carry=k;break;}}
 }
 boolean carried(int i){for(P p:crew)if(p!=null&&p.carry==i)return true;return false;}
 void fail(P p){
  p.deaths++;
  if(n==231){p.out=true;p.carry=-1;return;}
  int save=arcade()?max(0,min(last()-1,(int)((p.x-57)/432)*4)):stage==0?0:m.pads[stage-1][0];
  if(m.chain>0){for(P q:crew)if(q!=null)spawn(q,save);Arrays.fill(arm,0);charge=0;}
  else spawn(p,save);
 }
 synchronized void step(){
  if(mode!=PLAY||size()<2)return;
  if(route!=null){t++;route.tick();return;}
  int e=event();boolean oldFlip=flip();t++;
  if(oldFlip!=flip())for(P p:crew)if(p!=null){
   int j=max(0,min(last(),round((p.x-57)/108)));p.y=min(height(j)-8,2*height(j)-176-p.y);p.v=-p.v;p.base=-1;
  }
  if(e==2&&occupied(arcade()?8:3))bridge=true;
  if(e==5&&t%540==0){
   ArrayList<P> a=new ArrayList<>();for(P p:crew)if(p!=null)a.add(p);Collections.shuffle(a);
   P u=a.get(0),v=a.get(1);float xx=u.x,yy=u.y;int b=u.base;u.x=v.x;u.y=v.y;u.base=v.base;v.x=xx;v.y=yy;v.base=b;
  }
  if(e==0||e==1)wall=max(0,(t%(arcade()?1900:1000)-320)*1.12f);
  if(boss()&&charge>0)charge--;
  if(hp>0){
   int phase=(n-200)/10;
   int interval=(enraged()?74:100)-phase*7;
   if(t%interval==0)shots.add(new float[]{x(last()),height(last())-25,enraged()?-5.2f:-4});
  }
  if(n==231&&t%max(40,120-t/100)==0)shots.add(new float[]{x(last())+35,430,-4-t/700f});
  for(Iterator<float[]> it=shots.iterator();it.hasNext();){
   float[] s=it.next();s[0]+=s[2];
   if(s[2]>0&&s[0]>=x(last())-28){if(charge==0){hp=max(0,hp-1);charge=20;}it.remove();}
   else if(s[0]<-20||boss()&&s[0]<x(last())-540)it.remove();
  }
  if(crate>0&&crate<x(6)){
   int count=0;for(P p:crew)if(p!=null&&p.dir>0&&abs(crate-p.x)<55&&abs(p.y-height(3))<35)count++;
   if(count>=(n%3==2?2:1))crate=min(x(6),crate+(n%3==1?6:4.5f));
  }
  for(int j=0;j<10;j++)if(arm[j]>0&&t-arm[j]>=m.warn+75)arm[j]=0;
  float[] pull=new float[8];int prev=-1;
  if(m.chain>0)for(int i=0;i<8;i++)if(crew[i]!=null){
   if(prev>=0){P a=crew[prev],b=crew[i];float dx=b.x-a.x,d=(float)hypot(dx,b.y-a.y);
    if(d>m.chain){float f=min(6,(d-m.chain)*.18f)*dx/d;pull[prev]+=f;pull[i]-=f;}}
   prev=i;
  }
  for(int i=0;i<8;i++){
   P p=crew[i];if(p==null||p.out||carried(i))continue;
   int b=p.base;if(p.dir!=0)p.face=p.dir;
   p.grace=b>=0?6:max(0,p.grace-1);p.buffer=p.jump?8:max(0,p.buffer-1);p.jump=false;
   int rule=n==233?t/900%4:-1;
   if(p.grace*p.buffer>0){p.v=has(m.springs,b)||rule==0?-650:-540;p.grace=p.buffer=0;}
   float accel=has(m.ice,b)||rule==1?.22f:b<0?.65f:.88f;
   if(p.launch>0)p.launch--;else p.vx+=max(-accel,min(accel,p.dir*(rule==2?6:4.4f)-p.vx));
   float dx=0;
   if(b>=0&&has(m.moving,b)){dx=x(b);t--;dx-=x(b);t++;}
   if(b>=0&&live(b)&&m.trap[b]=='k')dx+=7;
   if(e==3&&b>=0&&(arcade()?(b==8||b==12)&&t%140>94:live(b))){p.v=-610;p.vx=-6;p.launch=14;}
   p.x=max(22,min(x(last())+30,p.x+p.vx+pull[i]+dx));
   if(!open())p.x=min(p.x,750);
   if(crate>0&&crate<x(6)&&p.y>height(3)-44)p.x=min(p.x,crate-23);
   if(e==1)p.x=max(p.x,min(wall,open()?x(last()):695));
   p.v+=24;float ny=p.y+p.v/60;p.base=-1;
   for(int j=0;j<m.x.length;j++)if(!gap(j)&&abs(p.x-x(j))<=(arcade()?54:m.w*.5+7)&&p.y<=height(j)&&ny>=height(j)){
    ny=height(j);p.v=0;p.base=j;break;
   }
   if(arcade())for(P q:crew)if(q!=null&&q!=p&&!q.out&&q.base>=0&&abs(q.x-p.x)<21&&p.y<=q.y-32&&ny>=q.y-32){ny=q.y-32;p.base=100;p.v=0;break;}
   p.y=ny;b=p.base;
   if(b>=0&&b<10&&m.trap[b]!='.'&&arm[b]==0)arm[b]=t;
   boolean dead=ny>555||b>=0&&b<=last()&&spike(b)||e==0&&wall>0&&abs(p.x-wall)<32&&b>=0;
   for(float[] s:shots)if(s[2]<0&&abs(s[0]-p.x)<19&&abs(p.y-15-s[1])<20)dead=true;
   if(dead){fail(p);if(m.chain>0)return;continue;}
   for(int j=0;j<m.gems.length;j++){
    if((mask&(1<<j))!=0)continue;
    int h=m.gems[j];if(abs(x(h)-p.x)<25&&abs(height(h)-20-p.y)<27)mask|=1<<j;
    if(m.order>0)break;
   }
   if(n==234&&(b==3||b==7||b==10)){if(p.team==0)keys0|=1<<b;else keys1|=1<<b;}
   if(b==last()&&(n==230||n==233||n==234&&Integer.bitCount(p.team==0?keys0:keys1)==3)){win=i;mode=CLEAR;return;}
  }
  int alive=0,sick=0,first=-1;boolean done=true;
  for(int i=0;i<8;i++){
   P p=crew[i];if(p==null||p.out)continue;
   if(p.carry>=0){P q=crew[p.carry];if(q.jump){q.jump=false;p.carry=-1;}else{q.x=p.x;q.y=p.y-33;q.v=0;q.base=-1;}}
   alive++;first=i;
   if(n==232&&t>180)for(P q:crew)if(q!=null&&q.infected&&hypot(p.x-q.x,p.y-q.y)<32)p.infected=true;
   if(p.infected)sick++;
   if(p.base!=last()&&!(arcade()&&p.base>=0&&p.x>=x(last())-48))done=false;
  }
  if(n==231&&alive<=1){win=first;mode=CLEAR;return;}
  if(n==232&&(alive==sick||t>=3600)){win=alive==sick?1:0;mode=CLEAR;return;}
  if(!open()){
   boolean ok=true;for(int j=0;j<pads();j++)if(!occupied(m.pads[stage][j]))ok=false;
   charge=ok?charge+1:0;if(charge>=m.hold){stage++;charge=0;}
  }
  if(done&&open()&&hp==0&&(arcade()||mask==7)&&(crate==0||crate>=x(6))&&(n<230||n==235)){
   if(e==6&&lie==0){lie=t+80;return;}
   if(lie>0){if(t>=lie){lie=-1;for(P p:crew)if(p!=null)spawn(p,last()-3);}return;}
   if(n==235){wave++;select(n,0,PLAY);}
   else if(room+1<maps[n].length)select(n,room+1,PLAY);else mode=CLEAR;
  }
 }
}
