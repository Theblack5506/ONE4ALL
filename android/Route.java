package game.one4all;
import java.io.*;
import java.util.*;
import static java.lang.Math.*;

/** Host and clients generate the same immutable floor plan. Only machinery state travels. */
final class Route {
 static final int LOCK=0,PUSH=1,LIFT=2,FORK=3,STEPS=4,WHEEL=5,BEAM=6,POOL=7,
  WIND=8,BELT=9,CRACK=10,TRAP=11,SHAFT=12,TUNNEL=13,ICE=14,RETURN=15,PULSE=16;
 static final String[] names={"Twin locks","Freight yard","Sky lift","Split passage","High steps","Orbit","Balance","Floodway","Headwind","Conveyor","Breakout","Ambush","Descent","Underpass","Ice run","Switchback","Pulse gate"};
 static final int[][] FINALS={
  {LOCK,STEPS,BEAM,TUNNEL,PUSH,WHEEL,PULSE},
  {PUSH,WIND,LOCK,BEAM,SHAFT,RETURN,PULSE},
  {ICE,LOCK,WHEEL,LIFT,BEAM,PUSH,ICE,PULSE},
  {FORK,BEAM,RETURN,LOCK,PULSE,WIND,LIFT,PULSE},
  {POOL,LIFT,LOCK,WIND,POOL,PUSH,WHEEL,PULSE},
  {FORK,RETURN,BEAM,LOCK,CRACK,PUSH,SHAFT,ICE,PULSE},
  {BELT,PUSH,WHEEL,LIFT,PULSE,LOCK,BEAM,BELT,PULSE},
  {RETURN,ICE,LOCK,SHAFT,BEAM,FORK,PULSE,LIFT,WHEEL,PULSE},
  {LIFT,TRAP,WIND,PUSH,PULSE,RETURN,CRACK,LOCK,ICE,PULSE},
  {LOCK,WHEEL,RETURN,PULSE,BEAM,SHAFT,ICE,PUSH,LIFT,TRAP,WIND,PULSE}
 };
 static final int FLOOR=0,ROOF=1,DOOR=2,SPAN=3,CAB=4,PLANK=5,SOFT=6,HAZARD=7,SECRET=8;
 static class Block {
  final int id,type;
  final float left,top,w,h;
  float x,y,dx,dy;boolean on=true;
  Block(int i,int k,float x,float y,float width,float height){
   id=i;type=k;this.x=left=x;this.y=top=y;w=width;h=height;
  }
  void move(float a,float b){dx=a-x;dy=b-y;x=a;y=b;}
  boolean overlaps(float px){return px+10>x+.01f&&px-10<x+w-.01f;}
 }
 final class Room {
  int kind,index,x,y,w,endY,armed=-1,progress,variant;
  boolean solved;
  float object,angle;
  Block gate,platform,other;
  Room(int j,int k,int from,int base,int width,int v){
   index=j;kind=k;x=from;y=base;w=width;variant=v;endY=y;
   int mid=x+w/2;
   switch(k){
    case PULSE:floor(x,y,w);break;
    case RETURN:
     endY=y-186;
     floor(x,y,w-86);floor(x+w-86,endY,86);
     add(FLOOR,x+193,y-62,77,14);
     add(FLOOR,x+74,y-124,84,14);
     add(FLOOR,x+195,y-186,w-281,14);
     platform=add(CAB,x+5,y,56,15);
     break;
    case LOCK:
     floor(x,y,190);floor(x+w-95,y,95);
     gate=add(DOOR,x+171,y-215,19,215);
     platform=add(SPAN,x+190,y,w-285,17);platform.on=false;
     add(ROOF,x,y-244,198,29);break;
    case PUSH:
     floor(x,y,w);object=x+111;
     gate=add(DOOR,x+w-64,y-189,22,189);add(ROOF,x+42,y-217,w-65,28);break;
    case LIFT:
     endY=y-192-v*14;
     floor(x,y,w/2-69);floor(mid+69,endY,w-w/2-69);
     platform=add(CAB,mid-69,y,138,18);break;
    case FORK:
     floor(x,y,w);
     add(FLOOR,x+89,y-65,64,16);
     add(ROOF,x+178,y-128,w-259,26);
     gate=add(SECRET,mid-10,y-102,20,102);break;
    case STEPS:
     endY=y-3*(40+v*5);
     for(int a=0;a<4;a++)floor(x+a*w/4,y-a*(40+v*5),(a+1)*w/4-a*w/4);break;
    case SHAFT:
     endY=y+170;
     floor(x,y,w/3);floor(x+w/3,y+85,w/3);floor(x+2*w/3,endY,w-2*w/3);
     add(ROOF,x+2*w/3+30,y-130,w-2*w/3-30,160);break;
    case WHEEL:case BEAM:case WIND:case ICE:
     floor(x,y,130);floor(x+w-130,y,130);
     if(k==BEAM){
      platform=add(PLANK,mid-68,y,68,17);other=add(PLANK,mid,y,68,17);
     }else platform=add(PLANK,mid-52,y-13,104,19);
     break;
    case POOL:
     floor(x,y,87);floor(x+87,y+74,w-176);floor(x+w-89,y,89);
     add(ROOF,x+80,y-195,w-160,40);break;
    case TUNNEL:
     floor(x,y,w);add(ROOF,x+48,y-215,w-96,137);
     gate=add(SOFT,mid-13,y-78,26,78);break;
    case BELT:
     floor(x,y,w);add(FLOOR,mid-24,y-48,48,48);break;
    case CRACK:case TRAP:
     int half=39+v*5;
     floor(x,y,w/2-half);floor(mid+half,y,w-w/2-half);
     platform=add(HAZARD,mid-half,y,2*half,19);break;
   }
  }
  int midpoint(){return x+w/2;}
  int required(){return min(g.size(),min(4,(finalTrial?3:2)+(g.n%100)/32));}
  int plate(int j){return x+26+j*116/max(1,required()-1);}
  boolean down(int j){
   for(Game.P p:g.crew)if(p!=null&&p.base>=0&&abs(p.x-plate(j))<18&&abs(p.y-y)<4)return true;
   return false;
  }
  int weight(){return min(g.size(),(finalTrial?3:2)+(g.n%100)/50);}
  int warning(){return (finalTrial?39:45)-(g.n%100)/4;}
  int green(){return 78-3*Worlds.index(g.n)-(g.n>=100?6:0);}
  int phase(){return (g.t+index*37)%(green()+88);}
  boolean clearBeam(){return phase()<green();}
  int remaining(){return clearBeam()?green()-phase():green()+88-phase();}
  boolean active(){return armed>=0&&g.t-armed>=warning();}
  boolean in(float px){return px>=x&&px<x+w;}
  void geometry(){
   if(gate!=null)gate.on=!solved;
   if(g.event()==4&&(kind==TRAP||kind==CRACK)){
    platform.move(platform.left+16*(float)sin(g.t*.055),platform.top);
   }
   if(platform==null)return;
   switch(kind){
    case RETURN:platform.move(platform.left,y-1.86f*progress);break;
    case LOCK:platform.on=solved;break;
    case LIFT:platform.move(platform.left,y+(endY-y)*progress/100f);break;
    case WHEEL:
     double a=g.t*.023+variant;
     platform.move(platform.left+24*(float)cos(a),platform.top+24*(float)sin(a));break;
    case BEAM:platform.move(platform.left,y+angle);other.move(other.left,y-angle);break;
    case CRACK:case TRAP:
     platform.on=(kind!=CRACK||!active())&&(g.event()!=2||g.bridge);break;
   }
  }
  void machines(){
   int count=0;float balance=0;
   for(Game.P p:g.crew)if(p!=null&&in(p.x)){
    if(kind==FORK&&p.base>=0&&p.y==y&&p.x<midpoint()&&midpoint()-p.x<65)count++;
    if(kind==PUSH&&p.dir>0&&p.x<=object&&object-p.x<57&&abs(p.y-y)<8)count++;
    if(kind==LIFT&&p.base==platform.id)count++;
    if(kind==BEAM&&(p.base==platform.id||p.base==other.id))balance+=p.x<x+w/2?1:-1;
    if((kind==TRAP||kind==CRACK)&&armed<0&&abs(p.x-x-w/2)<82&&p.y>y-48)armed=g.t;
    if(kind==FORK&&p.base>=0&&p.y<y-118&&abs(p.x-x-w/2)<60)solved=true;
   }
   // A larger crew can uncover a hidden lower passage by bracing the panel.
   if(kind==FORK&&!solved&&g.size()>=4){
    progress=count>=3?min(62,progress+1):0;
    if(progress==62)solved=true;
   }
   if(kind==RETURN){
    for(Game.P p:g.crew)if(p!=null&&p.base>=0&&abs(p.x-x-234)<42&&abs(p.y-endY)<3)solved=true;
    if(solved){if(armed<0)armed=g.t;progress=(int)(50-50*cos((g.t-armed)*.025));}
   }
   if(kind==LOCK&&!solved){
    boolean ok=true;for(int j=0;j<required();j++)ok&=down(j);
    progress=ok?progress+1:0;if(progress>=(finalTrial?30:24))solved=true;
   }
   if(kind==PUSH&&!solved&&count>=weight()){
    object=min(x+w-119,object+3.6f);
    solved=object>=x+w-119;
   }
   if(kind==LIFT){
    if(progress==0){if(count>=(solved?1:min(2,g.size()))){if(armed<0)armed=g.t;if(g.t-armed>=22)progress=1;}else armed=-1;}else progress=min(100,progress+1);
    if(progress==100)solved=true;
    // Return for anyone left behind. Riders get a long boarding window.
    if(solved&&progress==100&&count==0){
     for(Game.P p:g.crew)if(p!=null&&p.x<x+w/2+69&&p.y>y-80){progress=0;break;}
    }
    
   }
   if(kind==BEAM)angle+=.12f*(max(-19,min(19,balance*13))-angle);
   if(kind!=RETURN&&armed>=0&&g.t-armed>warning()+70)armed=-1;
   geometry();
  }
 }
 final Game g;
 final boolean finalTrial;
 final ArrayList<Block> blocks=new ArrayList<>();
 final Room[] rooms;
 final int[] gx=new int[3],gy=new int[3];
 final int finish,exitY;
 int checkpoint;
 Route(Game game){
  g=game;finalTrial=g.lastTrial();
  int level=g.n%100;
  Random rng=new Random(7340033L*g.n+911*g.room+37);
  int count=3+level/34+(g.room>0?1:0);
  int[] finale=FINALS[Worlds.index(g.n)];
  if(finalTrial)count=finale.length+(g.n>=100?2:0);
  rooms=new Room[count];
  int x=0,y=421;
  int[] pool={STEPS,WHEEL,BEAM,POOL,WIND,BELT,CRACK,SHAFT,TUNNEL,ICE,FORK,LIFT};
  int machine=(level+g.room)%4;
  int special=level==0?0:rng.nextInt(count);
  for(int i=0;i<count;i++){
   int kind=pool[rng.nextInt(pool.length)];
   if(i==special)kind=new int[]{LOCK,PUSH,LIFT,FORK}[machine];
   else if(g.n>=100&&(i+level)%2==0)kind=(i+level+g.room)%3==0?CRACK:TRAP;
   else if(i>0&&rooms[i-1].kind==kind)kind=BELT;
   if(i!=special&&i==(special+2)%count&&level%4==2)kind=RETURN;
   if(level==0&&g.room==0)kind=(g.n<100?new int[]{LOCK,STEPS,TUNNEL}:new int[]{TRAP,LOCK,CRACK})[i];
   if(g.n>100&&i==(special+1)%count)kind=level%2==0?TRAP:CRACK;
   if(finalTrial){
    if(g.n<100)kind=finale[i];
    else if(i==1)kind=CRACK;
    else if(i==count-2)kind=TRAP;
    else kind=finale[i==count-1?finale.length-1:i==0?0:i-1];
   }
   int w=384+16*rng.nextInt(5);
   Room b=rooms[i]=new Room(i,kind,x,y,w,rng.nextInt(4));
   x+=w;y=b.endY;
  }
  finish=x+58;exitY=y;
  floor(x,y,126);
  add(ROOF,-26,-1600,26,4000);add(ROOF,x+126,-1600,26,4000);
  for(int j=0;j<3;j++){
   Room b=rooms[(j+1)*count/3-1];gx[j]=b.x+b.w-35;gy[j]=b.endY-30;
  }
 }
 Block add(int k,int x,int y,int w,int h){Block b=new Block(blocks.size(),k,x,y,w,h);blocks.add(b);return b;}
 void floor(int x,int y,int w){add(FLOOR,x,y,w,540);}
 Room at(float x){for(Room r:rooms)if(r.in(x))return r;return rooms[rooms.length-1];}
 void spawn(Game.P p,int idx){
  Room r=rooms[idx];p.x=r.x+27;p.y=r.y;p.vx=p.v=0;p.base=-1;
  p.buffer=p.launch=p.grace=0;p.jump=false;
  for(Block b:blocks)if(b.on&&b.overlaps(p.x)&&b.y==p.y){p.base=b.id;break;}
 }
 void action(Game.P p){
  Room r=at(p.x);
  if(r.kind==TUNNEL&&abs(p.x-r.x-r.w/2)<72)r.solved=true;
 }
 String hint(Game.P p){
  Room r=at(p.x);
  if(p.x>=finish-86)return g.mask==7?"Gather at the portal":"Find the remaining crystals";
  if(!r.solved)switch(r.kind){
   case RETURN:return "Climb right, left, then right";
   case LOCK:return "Hold all "+r.required()+" switches";
   case PUSH:return "Push right together  x"+r.weight();
   case LIFT:return "Two riders start the lift";
   case FORK:return g.size()>=4?"Top switch or three at the lower wall":"Jump to the upper switch";
   case TUNNEL:return "Tap ACT to break the wall";
  }
  if(r.kind==LIFT&&p.y>r.endY+40)return "Ride the lift to the upper floor";
  if(r.kind==RETURN&&p.y>r.endY+40)return "Ride the left lift or climb";
  switch(r.kind){
   case PULSE:return r.clearBeam()?"GO! Cross the green lights":"Wait for green, then run";
   case POOL:return "Tap jump to swim up";
   case TRAP:case CRACK:return "Jump over the marked floor";
   case BEAM:return "Balance the two sides";
   case WIND:return "Jump into the wind";
   default:return "Collect crystals and regroup";
  }
 }
 void write(DataOutputStream d)throws IOException{
  d.writeByte(checkpoint);
  for(Room r:rooms){
   d.writeInt(r.armed);d.writeByte(r.progress);d.writeBoolean(r.solved);d.writeFloat(r.object);d.writeFloat(r.angle);
  }
 }
 void read(DataInputStream d)throws IOException{
  checkpoint=d.readUnsignedByte();
  for(Room r:rooms){
   r.armed=d.readInt();r.progress=d.readUnsignedByte();r.solved=d.readBoolean();r.object=d.readFloat();r.angle=d.readFloat();r.geometry();
  }
 }
 final float[] tension=new float[8];
 void tick(){
  if(g.event()==2&&!g.bridge)for(Game.P p:g.crew)if(p!=null&&p.base>=0){
   Room r=at(p.x);if((r.kind==TRAP||r.kind==CRACK)&&p.x>=r.x+40)g.bridge=true;
  }
  for(Room r:rooms)r.machines();
  Arrays.fill(tension,0);int prev=-1;
  if(g.m.chain>0)for(int i=0;i<8;i++)if(g.crew[i]!=null){
   if(prev>=0){
    Game.P a=g.crew[prev],b=g.crew[i];float dx=b.x-a.x,d=(float)hypot(dx,b.y-a.y);
    if(d>g.m.chain){float f=min(5,(d-g.m.chain)*.15f)*dx/d;tension[prev]+=f;tension[i]-=f;}
   }prev=i;
  }
  int prank=g.event();
  if(prank==5&&g.t%540==0){
   ArrayList<Game.P> crew=new ArrayList<>();for(Game.P p:g.crew)if(p!=null)crew.add(p);
   Collections.shuffle(crew);Game.P a=crew.get(0),b=crew.get(1);
   float x=a.x,y=a.y;int z=a.base;a.x=b.x;a.y=b.y;a.base=b.base;b.x=x;b.y=y;b.base=z;
  }
  if(prank==0||prank==1)g.wall=max(0,(g.t%(int)(finish+500)-420)*1.03f);
  boolean done=true;int tail=rooms.length-1;
  for(int i=0;i<8;i++){
   Game.P p=g.crew[i];if(p==null)continue;
   Room r=at(p.x);int mid=r.x+r.w/2;
   boolean water=r.kind==POOL&&p.y>r.y+6;
   Block under=p.base>=0?blocks.get(p.base):null;
   if(under!=null&&!under.on){under=null;p.base=-1;}
   if(under!=null){p.x+=under.dx;p.y+=under.dy;}
   if(p.dir!=0)p.face=p.dir;
   p.buffer=p.jump?8:max(0,p.buffer-1);p.jump=false;
   p.grace=under!=null?6:max(0,p.grace-1);
   if(p.buffer>0&&(p.grace>0||water)){p.v=water?-480:-555;p.grace=p.buffer=0;}
   float accel=r.kind==ICE&&under!=null?.28f:under==null?.69f:.94f;
   p.vx+=max(-accel,min(accel,p.dir*4.4f-p.vx));
   float carry=r.kind==BELT&&under!=null&&abs(p.x-mid)<r.w*.35f?1.65f:0;
   if(r.kind==WIND&&under==null&&abs(p.x-mid)<104)carry=-.7f;
   float nx=p.x+p.vx+carry+tension[i];
   if(under!=null&&under.type==CAB&&under.dy<0&&p.dir==0)nx=p.x;
   if(r.kind==PUSH&&!r.solved&&p.y>r.y-44&&p.x<=r.object)nx=min(nx,r.object-30);
   for(Block b:blocks)if(b.on&&p.y>b.y+.01f&&p.y-32<b.y+b.h-.01f){
    if(p.x+10<=b.x+.01f&&nx+10>b.x){nx=b.x-10;p.vx=0;}
    if(p.x-10>=b.x+b.w-.01f&&nx-10<b.x+b.w){nx=b.x+b.w+10;p.vx=0;}
   }
   p.x=max(11,min(finish+55,nx));
   p.v+=water?12:24;if(water)p.v=min(145,p.v);
   float ny=p.y+p.v/60;p.base=-1;
   for(Block b:blocks)if(b.on&&b.overlaps(p.x)){
    if(p.v>=0&&p.y<=b.y+.05f&&ny>=b.y){ny=b.y;p.v=0;p.base=b.id;}
    else if(p.v<0&&p.y-32>=b.y+b.h-.05f&&ny-32<b.y+b.h){ny=b.y+b.h+32;p.v=0;}
   }
   p.y=ny;
   r=at(p.x);mid=r.x+r.w/2;
   boolean risk=r.kind==TRAP&&r.active()&&r.platform.overlaps(p.x)&&p.y>r.y-24&&p.y<=r.y+6;
   if(r.kind==PULSE&&!r.clearBeam()&&abs(p.x-mid)<43)risk=true;
   if(prank==3&&risk&&r.kind!=PULSE){p.v=-680;p.vx=-7;risk=false;}
   if(prank==0&&g.wall>0&&abs(p.x-g.wall)<30&&p.base>=0)risk=true;
   if(prank==1&&g.wall>0&&p.x<g.wall)risk=true;
   if(p.y>max(r.y,r.endY)+120||risk){
    p.deaths++;
    if(g.m.chain>0){for(Game.P q:g.crew)if(q!=null)spawn(q,checkpoint);return;}
    spawn(p,checkpoint);done=false;continue;
   }
   for(int j=0;j<3;j++)if(abs(p.x-gx[j])<33&&p.y<=gy[j]+48)g.mask|=1<<j;
   tail=min(tail,r.index);
   if(p.x<finish-58||p.base<0)done=false;
  }
  boolean canSave=true;
  for(int j=0;j<3;j++)if(gx[j]<rooms[tail].x&&(g.mask&(1<<j))==0)canSave=false;
  if(tail>checkpoint&&canSave)checkpoint=tail;
  if(done&&g.mask==7){
   if(prank==6&&g.lie==0){g.lie=g.t+80;return;}
   if(g.lie>0){if(g.t>=g.lie){g.lie=-1;for(Game.P p:g.crew)if(p!=null)spawn(p,checkpoint);}return;}
   if(g.room+1<g.maps[g.n].length)g.select(g.n,g.room+1,Game.PLAY);else g.mode=Game.CLEAR;
  }
 }
}

