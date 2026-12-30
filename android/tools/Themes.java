package game.one4all;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
class Themes extends Preview {
 int[][] palettes={
 {0x66cafa,0xe0fff2,0xfff19f,0x90d9bf,0x56b591,0x267f65,0x764633,0xa56a43,0x86ed51},
 {0xff927a,0xffedb5,0xfff5c0,0xf4ae79,0xd57661,0x984660,0x733349,0xa54c43,0xffcf56},
 {0x637ce2,0xd0f6ff,0xeefaff,0x9ebded,0x6f97d0,0x42669c,0x283d75,0x4668a2,0xb0ffff},
 {0x29214f,0xbb68ab,0xffcc85,0x754388,0x522f71,0x362456,0x231c40,0x423365,0xff7bc8}};
 int[] p;int t;
 int ink(int n){return 0xff000000|n;}
 int map(int c){
  if(c==Terrain.INK)return ink(p[6]);
  if(c==0xff162744)return ink(p[7]);
  if(c==Terrain.COLORS[0])return ink(p[8]);
  if(c==Terrain.STEEL)return ink(p[5]);
  return c;
 }
 public void rect(float x,float y,float w,float h,float r,int col){
  super.rect(x,y,w,h,r,map(col));
  if(col==Terrain.COLORS[0]&&h==8){
   for(int k=0;k<w-10;k+=13)super.rect(x+k,y+4,14,8+(k%7),5,ink(p[8]));
   super.rect(x,y,w,3,1,0x88ffffff);
  }
 }
 public void text(String s,float x,float y,float size,int color){super.text(s,x,y,size,color==Terrain.MINT?0xff153453:color);}
 void disk(int x,int y,int r,int col){super.rect(x-r,y-r,r*2,r*2,r,col);}
 void tri(int x,int y,int w,int h,int col){a.setColor(new Color(col,true));a.fillPolygon(new int[]{x-w,x,x+w},new int[]{y,y-h,y},3);}
 void scene(int index,Game g)throws Exception{
  t=index;p=palettes[t];Graphics2D orig=a;a=(Graphics2D)a.create();
  a.translate(14+index%2*719,12+index/2*439);
  a.clip(new RoundRectangle2D.Float(0,0,704,425,32,32));
  super.rect(0,0,704,425,0,0xff1c2944);
  String[] title={"3    NATURE","5    SUNSET CANYON","5    FROST VALLEY","5    MOON GARDEN"};
  String[] range={"ALL LEVELS","LEVELS  01 - 10","LEVELS  11 - 20","LEVELS  21 - 30"};
  a.setColor(Color.WHITE);a.setFont(new Font("SansSerif",1,21));a.drawString(title[t],23,35);
  super.text(range[t],600,34,15,0xffc3d3ed);
  a.translate(0,54);a.scale(.8,.8);a.clipRect(0,0,880,465);
  a.setPaint(new GradientPaint(0,0,new Color(p[0]),0,355,new Color(p[1])));a.fillRect(0,0,880,470);
  disk(588,91,61,0x25ffffff);disk(588,91,46,ink(p[2]));
  if(t==3){disk(605,78,39,0xff4b3067);for(int j=0;j<76;j++)disk(j*137%880,j*j*19%220,1+j%2,0xaaffffff);}
  else for(int x:new int[]{80,390,783}){
   int y=x%61+48;super.rect(x-64,y,129,20,10,0xccffffff);disk(x-20,y,21,0xeaffffff);disk(x+10,y-9,30,0xeaffffff);
  }
  for(int k=0;k<2;k++)for(int i=-1;i<9;i++){
   int x=i*143+k*55,yy=155+(i*617+1000)%76+k*68;
   if(t==2){tri(x,425,170,425-yy,ink(p[3+k]));tri(x,yy+51,Math.round(170f*51/(425-yy)),51,0xffecfcff);}
   else super.rect(x-99,yy,204,420,t==1?24:102,ink(p[3+k]));
  }
  for(int j=0;j<21;j++){
   int x=j*47,y=320+j*19%52,c=ink(p[5]);
   if(t==2){tri(x,y+33,27,70,c);tri(x,y+4,20,60,c);}
   else if(t==1){super.rect(x,y-20,9,110,4,c);super.rect(x-10,y+8,28,8,4,c);}
   else {disk(x,y,36,c);if(t==3)disk(x,y-14,5,0xffffc1e6);}
  }
  a.translate(0,-54);
  Terrain.draw(this,g,0,880);
  for(int i=0;i<2;i++){
   BufferedImage art=ImageIO.read(new File("assets/suit"+i+".png"));int x=i==0?306:570,y=i==0?421:381;
   a.drawImage(art,x-32,y-58,x+32,y+6,0,i*128,128,i*128+128,null);
   super.rect(x-40,y-88,80,25,10,0xff132442);super.text(i==0?"Mona":"Omar",x,y-70,17,i==0?0xff69ffd1:0xffff9eaa);
  }
  a.dispose();a=orig;
 }
 void make()throws Exception{
  sheet=new BufferedImage(1440,888,BufferedImage.TYPE_INT_RGB);a=sheet.createGraphics();
  a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  a.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
  a.setColor(new Color(0x0b1226));a.fillRect(0,0,1440,888);
  Game g=new Game(Game.load(new FileInputStream("assets/maps.bin")));g.join("Mona",0);g.join("Omar",1);g.select(0,0,1);
  Route.Room r=g.route.rooms[0];r.solved=true;r.progress=24;r.geometry();
  for(int i=0;i<4;i++)scene(i,g);
  ImageIO.write(sheet,"png",new File("theme-samples.png"));
 }
 public static void main(String[] args)throws Exception{new Themes().make();}
}

