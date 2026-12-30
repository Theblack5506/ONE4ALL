package game.one4all;
import java.net.*;
import java.io.*;
import java.util.*;
class Smoke {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static Game test;
 static Route route;
 static Route.Room r;
 static String task;
 static void require(boolean ok){
  if(ok)return;
  Game.P p=test.crew[0];
  throw new AssertionError(test.n+"/"+test.room+" players "+test.size()+" room "+r.index+" "+Route.names[r.kind]+" "+task+" x="+(p.x-r.x)+" y="+(p.y-r.y)+" base="+p.base+" t="+test.t+" mask="+test.mask+" deaths="+p.deaths);
 }
 static void go(int offset,boolean jump,boolean split){
  task="go "+offset;
  for(int k=0;k<160;k++){
   boolean ok=true;
   for(int i=0;i<test.size();i++){
    Game.P p=test.crew[i];
    float target=split?r.plate(i%r.required()):r.x+offset;
    float d=target-p.x-p.vx*2.7f;
    int input=Math.abs(d)<3?0:d>0?2:1;
    if(k==0&&jump)input|=4;
    if(r.kind==Route.POOL&&p.y>=r.y+65&&p.x>r.x+r.w-180)input|=4;
    if(r.kind==Route.TUNNEL)input|=8;
    test.input(i,input);
    if(p.base<0||Math.abs(target-p.x)>7||Math.abs(p.vx)>.8f)ok=false;
   }
   if(ok&&k>4){for(int i=0;i<test.size();i++)test.input(i,0);return;}
   test.step();
   if(test.route!=route||test.mode!=Game.PLAY)return;
  }
  require(false);
 }
 static void go(int offset){go(offset,false,false);}
 static void jump(int offset){go(offset,true,false);}
 static void waitFor(int frames){for(int k=0;k<frames;k++)test.step();}
 static void run(int n,int room,int count){
  test=new Game(data);for(int i=0;i<count;i++)test.join("Guest"+i,i%4);
  test.select(n,room,Game.PLAY);
  route=test.route;
  for(Route.Room b:route.rooms){
   r=b;int w=r.w,h=w/2;
   switch(r.kind){
    case Route.PULSE:
     go(h-85);
     for(int k=0;k<200&&r.phase()!=0;k++)test.step();
     require(r.clearBeam());go(h+83);break;
    case Route.RETURN:go(110);jump(231);jump(112);jump(235);break;
    case Route.LOCK:go(0,false,true);waitFor(35);require(r.solved);break;
    case Route.PUSH:go(w-110);require(r.solved);break;
    case Route.LIFT:go(h);waitFor(140);require(r.solved);break;
    case Route.FORK:go(45);jump(120);jump(h+10);waitFor(2);require(r.solved);break;
    case Route.STEPS:go(40);for(int j=1;j<=3;j++)jump(w*j/4+40);break;
    case Route.WHEEL:case Route.BEAM:case Route.WIND:case Route.ICE:
     go(101);jump(h);jump(w-90);break;
    case Route.BELT:go(45);jump(h-41);jump(h+92);break;
    case Route.TRAP:case Route.CRACK:go(h-89);jump(h+89);break;
   }
   go(w-34);
  }
  go(r.w+53);
  require(test.mode==Game.CLEAR||test.room==room+1);
 }
 static void guardian(int n,int count){
  Game g=new Game(data);
  for(int i=0;i<count;i++)g.join("Guest"+i,i%4);
  g.select(n,0,Game.PLAY);
  int[] target=new int[count];
  boolean rage=false;
  for(int t=0;t<4800&&g.mode==Game.PLAY;t++){
   for(int i=0;i<count;i++){
    Game.P p=g.crew[i];int b=p.base,flags=0;
    if(b>=0&&b<g.last()){
     target[i]=b+1;
     if(b<2||b>6)flags|=4;
    }
    float dx=g.x(target[i])-p.x-3*p.vx;
    if(Math.abs(dx)>4)flags|=dx>0?2:1;
    if(g.hp>0&&p.x>g.x(g.last()-5))flags|=8;
    g.input(i,flags);
   }
   g.step();rage|=g.enraged();
  }
  if(!rage||g.mode!=Game.CLEAR)throw new AssertionError("Guardian "+n+" size "+count+" hp "+g.hp+" pos "+g.crew[0].x);
 }
 static Game.MapData[][] data;
 public static void main(String[] args)throws Exception{
  Game.MapData[][] maps=Game.load(new FileInputStream("assets/maps.bin"));
  Game g=new Game(maps);Link l=new Link(g);Link copy=new Link(new Game(maps));
  data=maps;
  for(int n=0;n<maps.length;n++){
   int w=Worlds.index(n);
   check(w>=0&&w<10&&new File("assets/world"+w+".png").length()>0);
   if(n<230)check(w==(n%100)/10);
  }
  System.out.println("World selection and assets passed");
  for(int n:new int[]{209,219,229})for(int size=2;size<=8;size++)guardian(n,size);
  System.out.println("21 guardian completions including rage phase");
  Game trial=new Game(maps);
  trial.join("A",0);trial.join("B",1);
  trial.select(199,maps[199].length-1,Game.PLAY);
  Route.Room laser=trial.route.rooms[trial.route.rooms.length-1];
  check(laser.kind==Route.PULSE);
  while(laser.phase()!=laser.green()+1)trial.t++;
  Game.P victim=trial.crew[0];victim.x=laser.midpoint();victim.y=laser.y;victim.base=-1;
  trial.step();check(victim.deaths==1&&victim.x<laser.x);
  int passed=0;
  for(int n=0;n<200;n++)for(int j=0;j<maps[n].length;j++)for(int size:new int[]{2,3,4,5,6,7,8}){
   run(n,j,size);passed++;
  }
  System.out.println("Full campaign completions "+passed);
  // Resolve the alternate lower route, and verify it is replicated.
  for(int i=0;i<4;i++)g.join("P"+i,i%4);
  g.select(3,0,Game.PLAY);
  Route.Room fork=g.route.rooms[0];check(fork.kind==Route.FORK);
  for(int i=0;i<3;i++)g.input(i,2);
  for(int j=0;j<150;j++)g.step();
  check(fork.solved);copy.read(l.snapshot());check(!copy.g.route.rooms[0].gate.on);
  for(int i=0;i<4;i++)g.leave(i);
  // A trap must fire, return its victim to safety, then re-arm.
  g.join("One",0);g.join("Two",1);g.select(100,0,Game.PLAY);
  Route.Room trap=g.route.rooms[0];check(trap.kind==Route.TRAP);
  g.input(0,2);for(int j=0;j<46;j++)g.step();g.input(0,0);
  for(int j=0;j<145;j++)g.step();
  check(g.crew[0].deaths==1&&trap.armed==-1);
  System.out.println("Hidden passage, state sync and trap recovery passed");
  for(int i=0;i<8;i++)g.join("P"+i,i%4);
  int count=0;
  for(int n=0;n<236;n++)for(int j=0;j<maps[n].length;j++){
   g.select(n,j,Game.PLAY);count++;
   for(int t=0;t<660;t++){
    for(int i=0;i<8;i++)g.input(i,2|(t%48==0?4:0)|(t%127==0?8:0));
    g.step();
   }
   copy.read(l.snapshot());check(copy.g.n==n&&copy.g.size()==8);
  }
  System.out.println("Simulated "+count+" maps and synchronized eight seats");
  Link host=new Link(new Game(maps));ArrayList<Link> clients=new ArrayList<>();
  try{
   host.host("Host",0);
   for(int i=1;i<8;i++){
    Link c=new Link(new Game(maps));clients.add(c);
    c.join(new Socket("127.0.0.1",Link.PORT),host.code,"Guest"+i,i%4);
   }
   check(host.g.size()==8);
   host.g.select(0,0,Game.PLAY);clients.get(0).input(6);Thread.sleep(320);
   synchronized(clients.get(6).g){check(clients.get(6).g.crew[1].x>70);}
   System.out.println("Host + seven TCP guests passed");
  }finally{for(Link c:clients)c.close();host.close();}
 }
}




