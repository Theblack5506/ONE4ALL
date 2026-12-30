package game.one4all;

import static java.lang.Math.*;
import static game.one4all.Route.*;
import game.one4all.Route.Room;

/** World-space drawing shared by the Android canvas and the map proof renderer. */
final class Terrain {
 interface Ink {
  void rect(float x,float y,float w,float h,float r,int color);
  void dot(float x,float y,float r,int color);
  void line(float x,float y,float a,float b,float w,int color);
  void text(String s,float x,float y,float size,int color);
 }
 static final int INK=0xff0c172d,ICE_BLUE=0xff70cdff,PALE=0xffcae6ff,WHITE=0xfff6faff,
    GOLD=0xffffcf64,MINT=0xff64f3c8,RED=0xffff788e,STEEL=0xff35476b;
 static final int[] COLORS={0xff66e1ca,0xfff1ac69,0xffbca5ff,0xff81caff,0xffee9ddd,
  0xff8adaa5,0xfff4ca73,0xff90a6ff,0xff85e6f1,0xfff69785};
 static void draw(Ink c,Game g,float left,float right){
  Route z=g.route;
  int world=Worlds.index(g.n),edge=Worlds.color(world,8);
  for(Room r:z.rooms){
   if(r.x+r.w<left||r.x>right)continue;
   int x=r.x,y=r.y,w=r.w,h=x+w/2;
   if(r.kind==LIFT||r.kind==LOCK||r.kind==WHEEL||r.kind==BEAM||r.kind==ICE||r.kind==WIND||r.kind==CRACK){
    c.rect(x,y+116,w,350,0,0xffb53250);
    for(int j=0;j<w;j+=18)c.dot(x+j,y+119+3*(float)sin(g.t*.09+j),10,0xffff8155);
   }
   if(r.kind==POOL){
    c.rect(x+87,y+9,w-176,65,0,0xaa258cdd);
    for(int j=90;j<w-90;j+=8)c.dot(x+j,y+10+2*(float)sin(j*.13+g.t*.1),5,ICE_BLUE);
    for(int j=0;j<8;j++)c.dot(x+99+j*22,y+67-(g.t+j*44)%54,2,PALE);
   }
   if(r.kind==LIFT){
    for(int k=-1;k<=1;k+=2){
     c.rect(h+k*56-4,r.endY-28,8,y-r.endY+82,3,STEEL);
     for(int q=r.endY;q<y;q+=22)c.dot(h+k*56,q,2,PALE);
    }
    c.text("LIFT",h,r.endY-43,16,MINT);
   }
   if(r.kind==WHEEL){
    c.line(h,y-13,r.platform.x+52,r.platform.y,8,STEEL);c.dot(h,y-13,8,GOLD);
    for(int j=0;j<14;j++)c.dot(h+24*(float)cos(j*.45),y-13+24*(float)sin(j*.45),1.8f,PALE);
   }
   if(r.kind==WIND)for(int j=0;j<14;j++){
    int a=h+110-((g.t*2+17*j)%210),b=y-114+j*9;
    c.line(a,b,a+18,b,2,0x8896dbff);
   }
   if(r.kind==BEAM){
    c.line(h,y+85,h,y,10,STEEL);c.line(h-40,y+r.angle+13,h+40,y-r.angle+13,6,GOLD);
    c.dot(h,y+16,8,GOLD);
   }
  }
  for(Block b:z.blocks){
   if(b.x+b.w<left||b.x>right||!b.on)continue;
   float x=b.x,y=b.y,w=b.w,h=b.h;
   int col=edge;
   Room r=z.at(x+w/2);
   if(r.kind==ICE)col=ICE_BLUE;
   if(b.type==HAZARD)col=r.armed<0?edge:RED;
   if(b.type==SECRET){
    c.rect(x,y,w,h,1,INK);
    for(int k=2;k<h-6;k+=17)c.rect(x+1,y+k,w-2,14,1,STEEL);
    continue;
   }
   if(b.type==DOOR||b.type==SOFT){
    c.rect(x,y,w,h,3,INK);
    for(int j=3;j<h-8;j+=17)c.rect(x+3,y+j,w-6,13,2,b.type==SOFT?GOLD:RED);
    if(b.type==SOFT){
     for(int j=0;j<3;j++)c.line(x+3,y+j*23,x+w-3,y+17+j*23,3,INK);
    }
    continue;
   }
   if(b.type==SPAN||b.type==CAB)col=MINT;
   c.rect(x,y,w,h,0,Worlds.color(world,6));
   if(h>35&&w>32){
    for(int j=12;j<min(380,h-6);j+=32){
     for(int k=5;k<w-10;k+=55)c.rect(x+k,y+j,min(50,w-k-4),min(26,h-j-3),4,Worlds.color(world,7));
    }
   }
   if(col==edge&&b.type==FLOOR)Worlds.rim(c,world,x,y,w);else c.rect(x,y,w,min(8,h),2,col);
   if(b.type==ROOF)c.rect(x,y+h-5,w,5,1,STEEL);
   if(b.type==CAB)c.text("^^",x+w/2,y+17,15,INK);
   if(b.type==HAZARD){
    if(r.kind==CRACK)c.text("//",x+w/2,y+18,14,WHITE);
    if(r.armed>=0&&!r.active()){
     c.rect(x,y-6,w*(1-(g.t-r.armed)/(float)r.warning()),6,2,GOLD);
     c.dot(x+w/2,y-58,14,INK);c.text("!",x+w/2,y-50,24,RED);
    }
    if(r.kind==TRAP&&r.active())for(int j=6;j<w-4;j+=13){
     c.line(x+j-6,y,x+j,y-23,5,RED);c.line(x+j,y-23,x+j+6,y,5,RED);
    }
   }
  }
  for(Room r:z.rooms){
   if(r.x+r.w<left||r.x>right)continue;
   int x=r.x,y=r.y,w=r.w,h=x+w/2;
   if(r.index>0){
    c.line(x+8,y-48,x+8,y,3,STEEL);
    c.rect(x+8,y-48,24,13,2,z.checkpoint>=r.index?MINT:STEEL);
   }
   if(r.kind==PULSE){
    boolean go=r.clearBeam();
    int light=go?MINT:RED;
    int mid=r.midpoint();
    c.rect(mid-62,y-234,124,36,9,INK);
    c.text(go?"GO":"WAIT",mid,y-211,16,light);
    c.rect(mid-53,y-204,106*r.remaining()/(go?r.green():88),4,2,light);
    c.rect(mid-46,y,92,10,3,light);
    for(int a=-36;a<=36;a+=18){
     if(!go){c.line(mid+a,y-198,mid+a,y,8,0x77ff376a);c.line(mid+a,y-198,mid+a,y,3,RED);}
     else c.dot(mid+a,y-9,3,MINT);
    }
   }
   if(r.kind==LOCK){
    for(int j=0;j<r.required();j++){
     int px=r.plate(j);c.rect(px-16,y-6,32,10,4,r.down(j)||r.solved?WHITE:MINT);
     c.rect(px-10,y+13,20,20,6,INK);c.text(""+(j+1),px,y+29,15,WHITE);
    }
    if(!r.solved){
     c.rect(x+25,y-123,133,6,3,STEEL);c.rect(x+25,y-123,r.progress*133/(z.finalTrial?30:24),6,3,MINT);
     c.rect(x+56,y-152,70,23,7,INK);c.text("HOLD",x+91,y-134,14,MINT);
    }
   }
   if(r.kind==PUSH){
    c.rect(x+w-145,y-4,52,8,4,MINT);
    c.rect(r.object-20,y-42,40,42,5,r.solved?MINT:GOLD);
    c.rect(r.object-16,y-38,32,34,4,INK);c.text(r.weight()+"x",r.object,y-14,17,WHITE);
   }
   if(r.kind==RETURN){
    c.text("<",x+232,y-84,20,MINT);c.text(">",x+119,y-145,20,MINT);
    c.rect(x+212,y-191,45,7,3,r.solved?WHITE:MINT);
   }
   if(r.kind==FORK&&r.progress>0&&!r.solved)c.rect(h-11,y-102,23,102*r.progress/62f,2,MINT);
   if(r.kind==FORK){c.rect(h-25,y-134,50,8,3,r.solved?WHITE:MINT);c.rect(h-42,y-169,84,23,7,INK);c.text(r.solved?"OPEN":"SWITCH",h,y-152,15,MINT);}
   if(r.kind==BELT)for(int j=0;j<10;j++)c.text(">",h-120+j*24+(g.t*2)%24,y+24,17,GOLD);
   if(r.kind==TUNNEL&&!r.solved)c.text("ACT",h,y-96,18,GOLD);
  }
  if(g.event()==1&&g.wall>0)c.rect(g.wall-90,-1400,90,3400,0,0xccff547a);
  if(g.event()==0&&g.wall>0)c.dot(g.wall,z.at(g.wall).y-28,30,RED);
  for(int i=0;i<3;i++)if((g.mask&(1<<i))==0){
   float x=z.gx[i],y=z.gy[i]+4*(float)sin(.05*g.t+i);
   c.dot(x,y,16,0x990c172d);
   for(int j=-11;j<=11;j++)c.line(x-11+abs(j),y+j,x+11-abs(j),y+j,2,GOLD);
   c.dot(x-3,y-2,2.5f,WHITE);
  }
  int x=z.finish,y=z.exitY;
  c.rect(x-32,y-87,64,87,23,g.mask==7?GOLD:STEEL);c.rect(x-25,y-80,50,80,20,INK);
  c.text(g.mask==7?">":Integer.bitCount(g.mask)+"/3",x,y-32,20,GOLD);
 }
}

