package game.one4all;
import java.io.*;
import java.net.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

final class Link implements Closeable {
 static final int PORT=47861,VERSION=0x4f344104;
 final Game g;
 final Set<Socket> sockets=Collections.newSetFromMap(new ConcurrentHashMap<Socket,Boolean>());
 final AtomicInteger pending=new AtomicInteger();
 volatile boolean closed,hosting;
 volatile int me=-1;
 volatile String error="",code="";
 ServerSocket listener;
 final Socket[] seats=new Socket[8];
 Link(Game game){g=game;}
 static void start(Runnable r){Thread t=new Thread(r);t.setDaemon(true);t.start();}
 void host(String name,int suit)throws IOException{
  listener=new ServerSocket();listener.setReuseAddress(true);listener.bind(new InetSocketAddress(PORT));
  hosting=true;code=String.valueOf(100000+new SecureRandom().nextInt(900000));
  me=g.join(name,suit);
  start(()->{while(!closed)try{
   Socket s=listener.accept();
   if(sockets.size()>=12||!(s.getInetAddress().isSiteLocalAddress()||s.getInetAddress().isLoopbackAddress())){s.close();continue;}
   sockets.add(s);start(()->serve(s));
  }catch(IOException ex){if(!closed)error="Hotspot connection stopped";break;}});
  start(()->{
   long next=System.nanoTime();
   while(!closed){
    g.step();next+=16666667;
    long wait=next-System.nanoTime();
    if(wait>0)nap(wait/1000000);else if(wait< -100000000)next=System.nanoTime();
   }
  });
 }
 static void nap(long delay){try{Thread.sleep(Math.max(1,delay));}catch(InterruptedException ignored){}}
 void serve(Socket s){
  int id=-1;
  try{
   s.setTcpNoDelay(true);s.setSoTimeout(5500);
   DataInputStream d=new DataInputStream(s.getInputStream());DataOutputStream out=new DataOutputStream(s.getOutputStream());
   if(d.readInt()!=VERSION||!code.equals(d.readUTF())){out.writeByte(255);return;}
   id=g.join(d.readUTF(),d.readUnsignedByte());
   out.writeByte(id<0?254:id);if(id<0)return;
   seats[id]=s;
   while(!closed&&!s.isClosed()){
    int flags=d.readUnsignedByte();g.input(id,flags);
    byte[] frame=snapshot();out.writeShort(frame.length);out.write(frame);
   }
  }catch(IOException ignored){}finally{
   if(id>=0){seats[id]=null;g.leave(id);}sockets.remove(s);try{s.close();}catch(IOException ignored){}
  }
 }
 void kick(int i){if(hosting&&i>0&&i<8&&seats[i]!=null)try{seats[i].close();}catch(IOException ignored){}}
 void input(int bits){
  if(me<0)return;
  if(hosting)g.input(me,bits);
  else pending.getAndUpdate(v->(v&~3)|bits);
 }
 void join(Socket socket,String pin,String name,int suit)throws IOException{
  sockets.add(socket);socket.setTcpNoDelay(true);socket.setSoTimeout(6000);
  DataOutputStream out=new DataOutputStream(socket.getOutputStream());
  DataInputStream d=new DataInputStream(new BufferedInputStream(socket.getInputStream()));
  out.writeInt(VERSION);out.writeUTF(pin);out.writeUTF(name);out.writeByte(suit);
  int id=d.readUnsignedByte();
  if(id>7)throw new IOException(id==254?"Room full or round underway":"Check the six-digit code");
  code=pin;me=id;
  start(()->{
   try{
    while(!closed){
     long then=System.nanoTime();out.writeByte(pending.getAndUpdate(v->v&3));
     byte[] frame=new byte[d.readUnsignedShort()];d.readFully(frame);
     read(frame);
     nap(30-(System.nanoTime()-then)/1000000);
    }
   }catch(IOException|RuntimeException ex){if(!closed)error="Disconnected. Rejoin the room.";}
   finally{try{socket.close();}catch(IOException ignored){}}
  });
 }
 byte[] snapshot()throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream(512);DataOutputStream d=new DataOutputStream(bytes);
  synchronized(g){
   for(int x:new int[]{g.n,g.room,g.mode,g.t,g.stage,g.charge,g.mask,g.hp,g.win,g.wave,g.seed,g.keys0,g.keys1,g.lie})d.writeInt(x);
   d.writeBoolean(g.bridge);d.writeBoolean(g.wild);d.writeFloat(g.crate);d.writeFloat(g.wall);
   if(g.route!=null)g.route.write(d);
   for(int j:g.arm)d.writeInt(j);
   d.writeByte(g.shots.size());for(float[] a:g.shots)for(float x:a)d.writeFloat(x);
   for(Game.P p:g.crew){
    d.writeBoolean(p!=null);if(p==null)continue;
    d.writeUTF(p.name);d.writeByte(p.suit);d.writeFloat(p.x);d.writeFloat(p.y);d.writeFloat(p.v);d.writeFloat(p.vx);
    d.writeByte(p.base);d.writeByte(p.face);d.writeInt(p.deaths);d.writeInt(p.emote);d.writeByte(p.team);
    d.writeBoolean(p.ready);d.writeBoolean(p.infected);d.writeBoolean(p.out);
   }
  }return bytes.toByteArray();
 }
 void read(byte[] frame)throws IOException{
  DataInputStream d=new DataInputStream(new ByteArrayInputStream(frame));
  synchronized(g){
   int oldN=g.n,oldR=g.room;
   g.n=d.readInt();g.room=d.readInt();g.m=g.maps[g.n][g.room];g.mode=d.readInt();g.t=d.readInt();
   g.stage=d.readInt();g.charge=d.readInt();g.mask=d.readInt();g.hp=d.readInt();g.win=d.readInt();g.wave=d.readInt();
   g.seed=d.readInt();g.keys0=d.readInt();g.keys1=d.readInt();g.lie=d.readInt();
   g.bridge=d.readBoolean();g.wild=d.readBoolean();g.crate=d.readFloat();g.wall=d.readFloat();
   if(g.arcade())g.route=null;else{
    if(oldN!=g.n||oldR!=g.room||g.route==null)g.route=new Route(g);g.route.read(d);
   }
   for(int i=0;i<10;i++)g.arm[i]=d.readInt();
   g.shots.clear();for(int j=d.readUnsignedByte();j>0;j--)g.shots.add(new float[]{d.readFloat(),d.readFloat(),d.readFloat()});
   for(int i=0;i<8;i++){
    if(!d.readBoolean()){g.crew[i]=null;continue;}
    Game.P p=new Game.P(d.readUTF(),d.readUnsignedByte());p.x=d.readFloat();p.y=d.readFloat();p.v=d.readFloat();p.vx=d.readFloat();
    p.base=d.readByte();p.face=d.readByte();p.deaths=d.readInt();p.emote=d.readInt();p.team=d.readByte();
    p.ready=d.readBoolean();p.infected=d.readBoolean();p.out=d.readBoolean();g.crew[i]=p;
   }
  }
 }
 public void close(){
  closed=true;try{if(listener!=null)listener.close();}catch(IOException ignored){}
  for(Socket s:sockets)try{s.close();}catch(IOException ignored){}
 }
}
