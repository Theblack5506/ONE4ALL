package game.one4all;
import java.awt.*;
import java.awt.image.*;
import java.io.*;
import javax.imageio.ImageIO;
class Gallery extends Preview{
 void render()throws Exception{
  sheet=new BufferedImage(1240,1520,BufferedImage.TYPE_INT_RGB);a=sheet.createGraphics();
  a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  a.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
  rect(0,0,1240,1520,0,0xff0b132b);
  Game g=new Game(Game.load(new FileInputStream("assets/maps.bin")));
  g.join("Mona",0);g.join("Omar",1);g.select(0,0,1);
  Route.Room r=g.route.rooms[0];r.solved=true;r.progress=24;r.geometry();
  for(int i=0;i<10;i++){
   g.n=i*10;
   Graphics2D old=a;a=(Graphics2D)a.create();
   a.translate(12+i%2*614,10+i/2*302);a.clipRect(0,0,600,292);
   rect(0,0,600,292,0,0xff1d2b47);
   a.setFont(new Font("SansSerif",1,19));a.setColor(Color.WHITE);a.drawString(Worlds.NAMES[i],15,26);
   text("LEVELS  "+(i*10+1)+" - "+(i*10+10),518,26,14,0xffb3cce9);
   a.translate(0,39);a.scale(.625,.625);a.clipRect(0,0,960,405);
   a.drawImage(ImageIO.read(new File("assets/world"+i+".png")),0,-60,null);
   a.translate(0,-24);a.scale(1,.84);
   Terrain.draw(this,g,0,960);
   for(int j=0;j<2;j++){
    int x=j==0?306:570,y=j==0?421:381;
    a.drawImage(ImageIO.read(new File("assets/suit"+j+".png")),x-30,y-55,x+30,y+5,0,j*128,128,j*128+128,null);
    rect(x-37,y-84,74,24,9,0xff101934);text(j==0?"Mona":"Omar",x,y-66,17,j==0?0xff65f4cb:0xffff95ac);
   }
   a.dispose();a=old;
  }
  ImageIO.write(sheet,"png",new File("ONE4ALL-worlds.png"));
 }
 public static void main(String[] args)throws Exception{new Gallery().render();}
}
