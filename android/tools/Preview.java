package game.one4all;
import java.awt.*;
import java.awt.geom.*;
import java.io.*;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static java.lang.Math.*;
class Preview implements Terrain.Ink{
 BufferedImage sheet=new BufferedImage(1350,1210,BufferedImage.TYPE_INT_RGB);
 Graphics2D a=sheet.createGraphics();
 public void rect(float x,float y,float w,float h,float r,int col){
  a.setColor(new Color(col,true));a.fill(new RoundRectangle2D.Float(x,y,w,h,r*2,r*2));
 }
 public void dot(float x,float y,float r,int col){rect(x-r,y-r,r*2,r*2,r,col);}
 public void line(float x,float y,float u,float v,float w,int col){
  a.setColor(new Color(col,true));a.setStroke(new BasicStroke(w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));a.draw(new Line2D.Float(x,y,u,v));
 }
 public void text(String s,float x,float y,float size,int col){
  a.setColor(new Color(col,true));a.setFont(new Font("SansSerif",1,(int)size));a.drawString(s,x-a.getFontMetrics().stringWidth(s)/2,y);
 }
 void proof()throws Exception{
  a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  a.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
  rect(0,0,1350,1210,0,0xff0a1326);
  text("ONE4ALL    /    ANDROID  2.0                                      CAMPAIGN MAPS",675,53,28,0xff83f4ce);
  Game g=new Game(Game.load(new FileInputStream("assets/maps.bin")));
  g.join("Mona",0);g.join("Omar",1);
  BufferedImage art=ImageIO.read(new File("assets/suit0.png"));
  Set<String> unique=new HashSet<>();
  for(int n=0;n<200;n++)for(int r=0;r<g.maps[n].length;r++){
   g.select(n,r,1);String s="";
   for(Route.Room b:g.route.rooms)s+=b.kind+":"+b.w+" ";
   unique.add(s);
   if(r==0&&(s.contains("15:")||n<6||n>=100&&n<106))System.out.println(n+" "+s);
  }
  System.out.println("Unique room / width sequences "+unique.size());
  int top=82;
  for(int n:new int[]{0,5,106}){
   g.select(n,0,1);
   Route z=g.route;
   int low=421,high=421;
   String desc="";
   for(Route.Room r:z.rooms){
    desc+=(desc.isEmpty()?"":"   /   ")+Route.names[r.kind];
    low=min(low,r.endY);high=max(high,r.endY);
    if(r.kind==Route.TRAP||r.kind==Route.CRACK)r.armed=0;
    r.geometry();
   }
   g.t=56;for(Route.Room r:z.rooms)r.geometry();
   rect(28,top,1294,360,20,0xff1c3051);
   text((n<100?"NORMAL   ":"TRAP PARTY   ")+(n%100+1)+"      /      "+desc,675,top+34,21,0xffe7f1ff);
   AffineTransform old=a.getTransform();
   a.clip(new RoundRectangle2D.Float(28,top+42,1294,318,20,20));
   double scale=min(1260.0/(z.finish+126),305.0/(high-low+235));
   a.translate((1350-(z.finish+70)*scale)/2,top+47+(166-low)*scale);a.scale(scale,scale);
   Terrain.draw(this,g,-10,z.finish+80);
   a.drawImage(art,2,371,56,425,0,0,128,128,null);
   a.setTransform(old);a.setClip(null);top+=374;
  }
  ImageIO.write(sheet,"png",new File("ONE4ALL-maps.png"));
 }
 public static void main(String[] args)throws Exception{new Preview().proof();}
}
