package game.one4all;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.net.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import java.io.*;
import java.net.*;
import java.util.*;
import static java.lang.Math.*;

public final class Main extends Activity {
 Game.MapData[][] maps;
 Game game;
 Link link;
 Board board;
 String name,ip="",warning="";
 int suit;
 boolean busy;
 SharedPreferences prefs;
 Bitmap[] sprites=new Bitmap[4];
 static final int MINT=0xff64f3c8,GOLD=0xffffcf64,RED=0xffff788e,WHITE=0xfff6faff,SOFT=0xffabbfdf,NAVY=0xff0b1229,PANEL=0xff233459;
 static final int[] COLORS={MINT,0xffff899d,0xffffdc69,0xff9caaff,0xffff995b,0xffd89cff,0xff68dcff,0xffc1fa63};
 static final String[] SUITS={"Classic","Ninja","Star","Robot"};
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  prefs=getSharedPreferences("crew",0);name=prefs.getString("name","");suit=prefs.getInt("suit",0);
  try{
   maps=Game.load(getAssets().open("maps.bin"));
   for(int i=0;i<4;i++)try(InputStream stream=getAssets().open("suit"+i+".png")){sprites[i]=BitmapFactory.decodeStream(stream);}
  }catch(IOException e){throw new IllegalStateException(e);}
  board=new Board();setContentView(board);immersive();
 }
 void immersive(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)immersive();}
 @Override protected void onPause(){super.onPause();if(link!=null){link.input(0);synchronized(game){if(link.hosting&&game.mode==Game.PLAY)game.mode=Game.PAUSE;}}}
 @Override protected void onDestroy(){if(link!=null)link.close();super.onDestroy();}
 @Override public void onBackPressed(){
  if(link==null){if(!busy)finish();return;}
  if(link.hosting&&game.mode==Game.PLAY){synchronized(game){game.mode=Game.PAUSE;}return;}
  new AlertDialog.Builder(this).setMessage(link.hosting?"Close the room for everyone?":"Leave this room?").setPositiveButton("Leave",(d,w)->leave()).setNegativeButton("Stay",null).show();
 }
 void leave(){if(link!=null)link.close();link=null;game=null;warning="";board.left=board.right=-1;}
 EditText field(String hint,String value,int len,int type){
  EditText e=new EditText(this);e.setHint(hint);e.setInputType(type);e.setSingleLine();e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(len)});e.setText(value);return e;
 }
 void edit(){
  EditText e=field("Player name",name,12,InputType.TYPE_CLASS_TEXT);
  new AlertDialog.Builder(this).setTitle("Your name").setView(e).setPositiveButton("Save",(d,w)->{name=e.getText().toString().trim();prefs.edit().putString("name",name).apply();}).show();
 }
 void joinDialog(){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
  EditText code=field("Six-digit room code","",6,InputType.TYPE_CLASS_NUMBER);
  EditText address=field("Host IP (optional)", "",15,InputType.TYPE_CLASS_PHONE);
  box.addView(code);box.addView(address);
  new AlertDialog.Builder(this).setTitle("Join the host's hotspot first").setView(box).setPositiveButton("Join",(d,w)->{
   String pin=code.getText().toString();
   if(pin.length()!=6){warning="Enter all six digits.";return;}
   connect(pin,address.getText().toString().trim());
  }).setNegativeButton("Cancel",null).show();
 }
 static String addresses()throws SocketException{
  ArrayList<String> result=new ArrayList<>();
  for(NetworkInterface ni:Collections.list(NetworkInterface.getNetworkInterfaces())){
   if(!ni.isUp()||ni.isLoopback())continue;
   for(InetAddress a:Collections.list(ni.getInetAddresses()))if(a instanceof Inet4Address&&a.isSiteLocalAddress())result.add(a.getHostAddress());
  }
  return TextUtils.join("    ",result);
 }
 Socket dial(String ip,Network net)throws IOException{
  if(!ip.matches("[0-9.]{7,15}"))throw new IOException("Invalid host IP");
  InetAddress a=InetAddress.getByName(ip);
  if(!(a instanceof Inet4Address)||!a.isSiteLocalAddress())throw new IOException("Use the private Wi-Fi address");
  Socket socket=new Socket();
  try{if(net!=null)net.bindSocket(socket);socket.connect(new InetSocketAddress(a,Link.PORT),1600);return socket;}
  catch(IOException e){socket.close();throw e;}
 }
 Socket find(String address)throws IOException{
  ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
  for(Network net:cm.getAllNetworks()){
   NetworkCapabilities cap=cm.getNetworkCapabilities(net);LinkProperties props=cm.getLinkProperties(net);
   if(cap==null||props==null||!cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))continue;
   if(!address.isEmpty())return dial(address,net);
   for(RouteInfo route:props.getRoutes())if(route.isDefaultRoute()&&route.getGateway() instanceof Inet4Address)
    try{return dial(route.getGateway().getHostAddress(),net);}catch(IOException ignored){}
  }
  if(!address.isEmpty())return dial(address,null);
  throw new IOException("Join the hotspot or enter the host IP shown in the room.");
 }
 void connect(String pin,String address){
  if(busy)return;busy=true;warning="";
  final Link l=new Link(new Game(maps));
  Link.start(()->{
   try{
    if(pin==null){l.host(name,suit);ip=addresses();}
    else l.join(find(address),pin,name,suit);
    runOnUiThread(()->{busy=false;if(isFinishing()||isDestroyed()){l.close();return;}game=l.g;link=l;board.cam=0;});
   }catch(Exception ex){l.close();runOnUiThread(()->{busy=false;warning=ex.getMessage()==null?"Connection failed":ex.getMessage();});}
  });
 }
 final class Board extends View implements Terrain.Ink{
  Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  Canvas c;float scale=1,ox,oy,cam,cy;int left=-1,right=-1,old=-1;
  ArrayList<RectF> bounds=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
  Rect src=new Rect();RectF dst=new RectF();
  Board(){super(Main.this);setFocusable(true);brush.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));brush.setTextAlign(Paint.Align.CENTER);}
  public void rect(float x,float y,float w,float h,float r,int color){brush.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,brush);}
  public void dot(float x,float y,float r,int color){brush.setColor(color);c.drawCircle(x,y,r,brush);}
  public void line(float x,float y,float a,float b,float width,int color){brush.setColor(color);brush.setStrokeWidth(width);c.drawLine(x,y,a,b,brush);}
  public void text(String s,float x,float y,float size,int color){brush.setColor(color);brush.setTextSize(size);c.drawText(s,x,y,brush);}
  void fit(String s,float x,float y,float size,float width,int color){brush.setTextSize(size);text(s,x,y,min(size,size*width/max(1,brush.measureText(s))),color);}
  void btn(String title,float x,float y,float w,float h,int color,Runnable fn){
   rect(x,y,w,h,14,color);fit(title,x+w/2,y+h/2+7,21,w-14,color==PANEL?WHITE:NAVY);
   if(fn!=null){bounds.add(new RectF(x,y,x+w,y+h));actions.add(fn);}
  }
  void sprite(int i,int suit,int frame,float x,float y,float size,int face){
   int a=(frame%10)*128,b=i*128;src.set(a,b,a+128,b+128);
   c.save();c.translate(x,y);c.scale(face,1);dst.set(-size/2,-size*.915f,size/2,size*.085f);
   brush.setColor(WHITE);c.drawBitmap(sprites[suit],src,dst,brush);c.restore();
  }
  protected void onDraw(Canvas canvas){
   c=canvas;bounds.clear();actions.clear();scale=min(getWidth()/960f,getHeight()/540f);ox=(getWidth()-960*scale)/2;oy=(getHeight()-540*scale)/2;
   c.drawColor(NAVY);c.save();c.translate(ox,oy);c.scale(scale,scale);c.clipRect(0,0,960,540);
   brush.setShader(new LinearGradient(0,0,0,540,NAVY,0xff233761,Shader.TileMode.CLAMP));rect(0,0,960,540,0,WHITE);brush.setShader(null);
   long ms=SystemClock.uptimeMillis();
   for(int j=0;j<63;j++)dot((j*277+ms/54)%960,(j*j*33)%540,j%3==0?1.8f:1,0x55ffffff);
   if(link==null)home(ms);
   else if(!link.error.isEmpty()){text(link.error,480,230,24,WHITE);btn("Home",375,290,210,60,MINT,()->leave());}
   else synchronized(game){
    if(old!=game.mode){left=right=-1;link.input(0);old=game.mode;cam=cy=0;}
    if(game.mode==Game.LOBBY)lobby(game);else play(game);
   }
   c.restore();postInvalidateOnAnimation();
  }
  void home(long ms){
   text("LOCAL MULTIPLAYER     /     2 - 8 PLAYERS",480,55,17,SOFT);
   text("ONE4ALL",480,132,79,MINT);
   text("aboasi",480,155,16,MINT);
   rect(85,162,355,290,28,0x99213054);
   sprite(0,suit,(int)(ms/650%2),261,304,142,1);
   btn("<",107,230,55,52,PANEL,()->costume(-1));btn(">",359,230,55,52,PANEL,()->costume(1));
   text(SUITS[suit],261,343,23,WHITE);
   btn(name.isEmpty()?"Set your name":name+"  /  Edit",116,363,290,59,PANEL,()->edit());
   if(busy)text("Connecting...",675,292,28,MINT);
   else{
    btn("Host game",483,190,390,78,MINT,()->connect(null,""));
    btn("Join game",483,289,390,78,GOLD,()->joinDialog());
   }
   text("Turn on your hotspot before hosting.",678,407,18,SOFT);
   fit(warning.isEmpty()?"All players use this app on the same hotspot.":warning,480,504,19,890,warning.isEmpty()?SOFT:RED);
  }
  void costume(int d){suit=(suit+d+4)%4;prefs.edit().putInt("suit",suit).apply();}
  String chapter(int n){return n<100?"Normal":n<200?"Trap Party":n<230?"Chaos Adventure":"Arcade";}
  int start(int n){return n<100?0:n<200?100:n<230?200:230;}
  int end(int n){return n<100?99:n<200?199:n<230?229:235;}
  String title(Game g){return g.n>=230?g.m.name:chapter(g.n)+(Game.finale(g.n)?"  FINALE  ":"   ")+(g.n-start(g.n)+1)+" / "+(end(g.n)-start(g.n)+1);}
  void lobby(Game g){
   text("ROOM   "+link.code,175,55,37,MINT);text(g.size()+" / 8",479,50,24,WHITE);
   btn("Leave",805,18,125,48,PANEL,()->onBackPressed());
   fit(link.hosting?"Host IP   "+ip:"Connected to host",300,86,17,550,SOFT);
   for(int i=0;i<8;i++){
    final int seat=i;Game.P p=g.crew[i];float x=26+115*i;
    rect(x,111,104,133,16,p==null?0x40263865:PANEL);
    if(p==null){text("+",x+52,184,32,SOFT);continue;}
    sprite(i,p.suit,0,x+52,184,70,1);
    fit(p.name,x+52,207,17,97,COLORS[i]);
    text(i==0?"HOST":p.ready?"READY":"JOINED",x+52,231,13,p.ready?MINT:SOFT);
    if(link.hosting&&i!=0){bounds.add(new RectF(x,111,x+104,244));actions.add(()->kick(seat));}
   }
   if(link.hosting){
    int[] ids={0,100,200,230};
    for(int k=0;k<4;k++){int id=ids[k];btn(chapter(id),30+227*k,264,218,48,start(g.n)==id?MINT:PANEL,()->g.select(prefs.getInt("save"+id,id),0,Game.LOBBY));}
    btn("<",31,333,71,55,PANEL,()->g.select(g.n==start(g.n)?end(g.n):g.n-1,0,Game.LOBBY));
    btn(title(g),115,333,420,55,PANEL,()->choose(g));
    btn(">",548,333,71,55,PANEL,()->g.select(g.n==end(g.n)?start(g.n):g.n+1,0,Game.LOBBY));
    if(g.n>=100&&g.n<200)btn("Pranks "+(g.wild?"ON":"OFF"),640,333,284,55,g.wild?GOLD:PANEL,()->g.wild=!g.wild);
    fit((g.n<200?g.m.name+"    ":"")+(g.m.chain>0?"Linked    ":"")+(maps[g.n].length>1?maps[g.n].length+" stages":"")+(g.boss()?"Guardian":""),
     323,427,20,590,GOLD);
    btn(g.size()>1?"Start game":"Waiting for players",635,415,290,76,g.size()>1?MINT:PANEL,()->{if(g.size()>1)begin(g,g.n,0);});
    text("Tap a guest to remove them. Tap the level to choose.",324,480,17,SOFT);
   }else{
    text(title(g),480,323,32,WHITE);
    btn(g.crew[link.me]!=null&&g.crew[link.me].ready?"Ready!":"Ready up",325,365,310,70,MINT,()->link.input(16));
    text("The host starts the game.",480,485,19,SOFT);
   }
  }
  void kick(int i){new AlertDialog.Builder(Main.this).setMessage("Remove this guest?").setPositiveButton("Remove",(d,w)->{if(link!=null)link.kick(i);}).setNegativeButton("Cancel",null).show();}
  void choose(Game g){
   int low=start(g.n);String[] list=new String[end(g.n)-low+1];
   for(int i=0;i<list.length;i++){Game.MapData m=maps[i+low][0];list[i]=(i+1)+(Game.finale(i+low)?"   FINALE   ":"   ")+(low<230?Worlds.NAMES[Worlds.index(i+low)]+" / ":"")+m.name+(m.chain>0?"  /  Linked":"")+(maps[i+low].length>1?"  /  "+maps[i+low].length+" stages":"");}
   new AlertDialog.Builder(Main.this).setTitle(chapter(g.n)).setItems(list,(d,j)->g.select(low+j,0,Game.LOBBY)).show();
  }
  void begin(Game g,int n,int r){prefs.edit().putInt("save"+start(n),n).apply();g.select(n,r,Game.PLAY);}
  String goal(Game g){
   if(g.size()<2)return "Waiting for another player";
   if(g.lie>0)return "VICTORY ... ?";
   if(g.route!=null)return g.route.hint(g.crew[link.me]);

   if(g.n==230)return "Race to the portal";
   if(g.n==231)return "Jump the fireballs!";
   if(g.n==232)return "Green tags runners   "+max(0,60-g.t/60)+"s";
   if(g.n==233)return new String[]{"Moon jumps","Ice boots","Turbo","Ceiling walk"}[g.t/900%4]+"   "+(15-g.t/60%15)+"s";
   if(g.n==234)return "Keys    Mint "+Integer.bitCount(g.keys0)+"   Rose "+Integer.bitCount(g.keys1);
   if(g.n==235)return "Wave "+(g.wave+1)+"   Reach the exit together";
   if(g.crate<g.x(6))return g.n%3==2?"Push the anvil together":"Push the object to the mark";
   if(g.hp>0)return (g.enraged()?"RAGE!  Dodge and fire":"Near boss: tap ACT to fire")+"    HP "+g.hp;
   return "Everyone to the portal!";
  }
  Bitmap landscape;
  int currentWorld=-1;
  void play(Game g){
   int world=Worlds.index(g.n);
   if(currentWorld!=world){
    try(InputStream in=getAssets().open("world"+world+".png")){
     landscape=BitmapFactory.decodeStream(in);currentWorld=world;
    }catch(IOException ex){landscape=null;}
   }
   Game.P me=g.crew[link.me];if(me==null)return;
   float far=g.arcade()?g.x(g.last()):g.route.finish;
   cam+=(min(max(0,far-891),max(0,me.x-350))-cam)*.16f;
   if(g.arcade())cy+=(min(0,me.y-263)-cy)*.15f;
   else if(me.base>=0||me.y-cy<185||me.y-cy>416)cy+=(me.y-364-cy)*.16f;
   if(landscape!=null){
    brush.setColor(WHITE);
    c.drawBitmap(landscape,-160*cam/max(960f,far),0,brush);
   }
   c.save();c.translate(0,36);c.scale(1,.84f);
   if(g.flip()){c.translate(0,560);c.scale(1,-1);}
   c.translate(-cam,-cy);
   int last=g.last();
   if(g.route!=null)Terrain.draw(this,g,cam,cam+960);else{
   if(g.n!=231&&g.n!=232){
    int exit=g.n>=102&&g.n<200&&(g.mask&4)==0?8:last;
    float x=g.x(exit),y=g.height(exit);
    rect(x-29,y-84,58,84,25,g.hp>0?RED:GOLD);rect(x-22,y-77,44,77,20,NAVY);
    text(exit!=last?"FREE":">",x,y-36,16,GOLD);
   }
   for(int j=0;j<=last;j++){
    float x=g.x(j),y=g.height(j),w=g.arcade()?103:g.m.w;
    if(x<cam-80||x>cam+1040)continue;
    if(g.gap(j)){if(g.live(j))rect(x-w/2,y,w,3,1,RED);continue;}
    int col=Game.has(g.m.ice,j)?0xff77baff:g.n>=100&&g.n<200?0xffff986b:0xff93a7f9;
    rect(x-w/2,y,w,54,11,Worlds.color(world,6));rect(x-w/2+4,y+10,w-8,39,6,Worlds.color(world,7));Worlds.rim(this,world,x-w/2,y,w);
    if(Game.has(g.m.moving,j))text("< >",x,y+48,15,SOFT);
    if(Game.has(g.m.springs,j))text("^^",x,y+23,19,GOLD);
    if(g.pad(j)){rect(x-25,y-7,50,12,6,g.occupied(j)?WHITE:MINT);text(g.occupied(j)?"OK":"O",x,y+36,19,MINT);}
    if(j<10&&g.m.trap[j]!='.'){
     text(g.m.trap[j]=='f'?"//":g.m.trap[j]=='k'?">>>":"^^^",x,y+36,17,RED);
     if(g.arm[j]>0&&!g.live(j)){rect(x-w/2,y-5,w*(1-(g.t-g.arm[j])/(float)g.m.warn),5,2,GOLD);text("!",x,y-54,24,RED);}
     if(g.live(j)&&g.m.trap[j]=='k')text(">>>",x,y-12,21,RED);
    }
    if(Game.has(g.m.sparks,j))rect(x-w/2,y+45,w*(g.t%g.m.period)/g.m.period,5,2,RED);
    if(g.spike(j))for(int k=-2;k<=2;k++){float sx=x+k*w/5;line(sx-6,y,sx,y-20,6,RED);line(sx,y-20,sx+6,y,6,RED);}
    if(g.n==234&&(j==3||j==7||j==10))text("KEY",x,y-28,18,GOLD);
    for(int k=0;k<g.m.gems.length;k++)if(j==g.m.gems[k]&&(g.mask&(1<<k))==0){
     c.save();c.translate(x,y-37+(float)sin(g.t*.05+j)*3);c.rotate(45);rect(-12,-12,24,24,4,g.m.order>0&&Integer.bitCount(g.mask)!=k?SOFT:GOLD);c.restore();
     if(g.m.order>0)text(""+(k+1),x,y-31,16,NAVY);
    }
   }
   if(!g.open())rect(762,75,5,425,2,MINT);
   if(g.crate>0){float y=g.height(3);rect(g.crate-21,y-42,42,42,g.n%3==1?21:6,GOLD);text(g.n%3==2?"2x":">>",g.crate,y-14,17,NAVY);text("TARGET",g.x(6),y+34,16,GOLD);}
   if(g.wall>0){if(g.event()==1)rect(0,-200,g.wall,800,0,0x99fb5170);else dot(g.wall,g.height(min(last,max(0,round((g.wall-57)/(g.arcade()?108:94)))))-28,34,RED);}
   if(g.hp>0){rect(g.x(last)-50,g.height(last)-136,100,72,25,g.charge>0?SOFT:RED);text(">_<",g.x(last),g.height(last)-90,29,NAVY);}
   for(float[] shot:g.shots)dot(shot[0],shot[1],11,shot[2]>0?GOLD:RED);
   }
   Game.P prev=null;float[] xx=new float[8],yy=new float[8];
   for(int i=0;i<8;i++){
    Game.P p=g.crew[i];if(p==null||p.out)continue;
    int crowd=0,index=0;for(int j=0;j<8;j++){Game.P q=g.crew[j];if(q!=null&&!q.out&&abs(q.x-p.x)<10&&abs(q.y-p.y)<10){crowd++;if(j<i)index++;}}
    xx[i]=p.x+(index-(crowd-1)/2f)*min(23,70f/max(1,crowd-1));yy[i]=p.y;
    if(g.m.chain>0&&prev!=null){
     float len=(float)hypot(p.x-prev.x,p.y-prev.y);int col=len>g.m.chain?RED:len>g.m.chain*.8?GOLD:SOFT;
     line(prev.x,prev.y-14,p.x,p.y-14,3,col);
     for(int k=0;k<16;k++)dot(prev.x+(p.x-prev.x)*k/16,prev.y-14+(p.y-prev.y)*k/16,3,col);
    }
    prev=p;
   }
   for(int k=0;k<9;k++){
    int i=k==8?link.me:k;if(i==link.me&&k<8)continue;
    Game.P p=g.crew[i];if(p==null||p.out)continue;
    sprite(i,p.suit,p.base<0?(p.v>0?9:8):abs(p.vx)>1?2+g.t/5%6:g.t/40%2,xx[i],p.y,54,p.face);
   }
   c.restore();
   ArrayList<RectF> used=new ArrayList<>();
   for(int i=0;i<8;i++){
    Game.P p=g.crew[i];if(p==null||p.out)continue;
    float x=xx[i]-cam;if(x< -12||x>972)continue;
    float y=36+.84f*(g.flip()?560-yy[i]+cy:yy[i]-cy);
    String tag=(g.n==234?(p.team==0?"M ":"R "):"")+p.name+(p.emote>g.t?" :)":"");
    brush.setTextSize(16);float w=min(148,brush.measureText(tag)+18);
    float a=min(954-w/2,max(w/2+6,x)),b=max(80,y-(g.flip()?17:54));
    RectF r=new RectF(a-w/2,b-12,a+w/2,b+12);
    for(int z=0;z<30;z++){
     boolean hit=false;for(RectF u:used)if(RectF.intersects(u,r)){hit=true;break;}if(!hit)break;
     r.offset(0,-26);if(r.top<64)r.offsetTo(r.right+4>940-w?6:r.right+4,max(66,b-12));
    }
    used.add(r);int col=p.infected?0xff9afa45:COLORS[i];
    line(x,y-(g.flip()?0:36),r.centerX(),r.bottom,1.6f,col);
    rect(r.left-2,r.top-2,w+4,28,9,i==link.me?WHITE:col);rect(r.left,r.top,w,24,8,NAVY);
    fit(tag,r.centerX(),r.top+18,16,w-8,col);
   }
   rect(0,0,960,60,0,0xee0a1024);
   fit(title(g),147,25,21,282,MINT);fit(goal(g),497,26,21,390,WHITE);
   String detail=g.event()>=0?Game.EVENTS[g.event()]:(g.m.chain>0?"Linked  /  ":"")+g.m.name;
   if(g.route!=null){
    Route.Room here=g.route.at(me.x);
    detail=(g.m.chain>0?"Linked / ":"")+Route.names[here.kind]+"   "+(here.index+1)+"/"+g.route.rooms.length;
    line(32,430,928,430,3,PANEL);
    for(int j=0;j<8;j++)if(g.crew[j]!=null)dot(32+896*g.crew[j].x/(g.route.finish+64),430,j==link.me?6:4,COLORS[j]);
   }
   fit(Worlds.NAMES[world]+"  /  "+detail,147,48,15,280,SOFT);
   if(!g.arcade())text((g.lastTrial()?"Final trial  ":"Stage ")+(g.room+1)+"/"+maps[g.n].length+"    Crystals "+Integer.bitCount(g.mask)+"/3",497,49,16,GOLD);
   else for(int i=0;i<8;i++)if(g.crew[i]!=null)dot(320+360*g.crew[i].x/g.x(last),47,4,COLORS[i]);
   if(g.boss()&&g.hp>0)rect(320,55,360*g.hp/g.bossLife(),4,2,g.enraged()?RED:GOLD);
   if(g.mode==Game.PLAY){
    btn("Emote",717,7,99,44,PANEL,()->link.input(direction()|32));
    btn(link.hosting?"Pause":"Leave",825,7,121,44,PANEL,()->onBackPressed());
    btn("<",16,448,110,79,left<0?PANEL:MINT,null);btn(">",137,448,110,79,right<0?PANEL:MINT,null);
    btn(g.route!=null&&g.m.chain>0&&g.route.at(me.x).kind!=Route.TUNNEL?"PULL":"ACT",693,450,108,75,GOLD,null);
    btn("JUMP",813,441,132,87,MINT,null);
    if(me.out)text("Spectating",480,505,19,WHITE);
   }else overlay(g);
  }
  void overlay(Game g){
   boolean clear=g.mode==Game.CLEAR;
   rect(145,117,670,305,25,0xf70b1229);
   String msg=clear?(Game.finale(g.n)?"World finale clear!":"Stage clear!"):"Paused";
   if(clear&&g.n==232)msg=g.win==1?"Infected win!":"Runners win!";
   else if(clear&&g.win>=0&&g.crew[g.win]!=null)msg=(g.n==234?(g.crew[g.win].team==0?"Mint":"Rose"):g.crew[g.win].name)+" wins!";
   else if(clear&&g.n==231)msg="Draw";
   else if(clear&&g.n==end(g.n))msg="Campaign complete!";
   fit(msg,480,183,36,620,MINT);
   int deaths=0;for(Game.P p:g.crew)if(p!=null)deaths+=p.deaths;
   text((g.t/60)+"s     /     "+deaths+" falls",480,228,20,SOFT);
   if(link.hosting){
    boolean next=clear&&g.n<230&&g.n<end(g.n);
    btn(clear?(next?"Next level":"Replay"):"Resume",172,267,193,66,MINT,()->{if(clear)begin(g,g.n+(next?1:0),0);else g.mode=Game.PLAY;});
    btn("Restart",383,267,193,66,GOLD,()->begin(g,g.n,g.room));
    btn("Lobby",594,267,193,66,PANEL,()->g.select(g.n,0,Game.LOBBY));
   }else text("Waiting for the host",480,316,23,WHITE);
  }
  int direction(){return (left>=0?1:0)|(right>=0?2:0);}
  public boolean onTouchEvent(MotionEvent e){
   int a=e.getActionMasked(),k=e.getActionIndex(),id=e.getPointerId(k);
   float x=(e.getX(k)-ox)/scale,y=(e.getY(k)-oy)/scale;
   if(a==MotionEvent.ACTION_CANCEL){left=right=-1;if(link!=null)link.input(0);return true;}
   if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP){
    if(left==id)left=-1;if(right==id)right=-1;if(link!=null)link.input(direction());return true;
   }
   if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){
    if(link!=null&&game.mode==Game.PLAY&&y>=430){
     if(x<132)left=id;else if(x<265)right=id;
     link.input(direction()|(x>805?4:x>675?8:0));return true;
    }
    for(int j=bounds.size()-1;j>=0;j--)if(bounds.get(j).contains(x,y)){
     if(link==null)actions.get(j).run();else synchronized(game){actions.get(j).run();}break;
    }
   }
   return true;
  }
 }
}
