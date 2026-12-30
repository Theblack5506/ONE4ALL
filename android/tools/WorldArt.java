package game.one4all;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
class WorldArt extends Preview {
 int t;int[] p;
 int ink(int n){return 0xff000000|n;}
 void disk(int x,int y,int r,int col){super.rect(x-r,y-r,r*2,r*2,r,col);}
 void tri(int x,int y,int w,int h,int col){a.setColor(new Color(col,true));a.fillPolygon(new int[]{x-w,x,x+w},new int[]{y,y-h,y},3);}
 void sky(int index)throws Exception{
  t=index;p=Worlds.PALETTE[t];
  sheet=new BufferedImage(1120,540,BufferedImage.TYPE_INT_RGB);a=sheet.createGraphics();
  a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  a.setPaint(new GradientPaint(0,0,new Color(p[0]),0,405,new Color(p[1])));a.fillRect(0,0,1120,540);
  disk(588,142,61,0x25ffffff);disk(588,142,46,ink(p[2]));
  if(t==3||t==9){disk(605,129,39,t==9?0xff22637a:0xff4b3067);for(int j=0;j<76;j++)disk(j*137%1120,j*j*19%220,1+j%2,0xaaffffff);}
  else for(int x:new int[]{80,390,783}){
   int y=x%61+116;super.rect(x-64,y,129,20,10,0xccffffff);disk(x-20,y,21,0xeaffffff);disk(x+10,y-9,30,0xeaffffff);
  }
  if(t==9)for(int x=0;x<1120;x++){
    int y=110+(int)(42*Math.sin(x*.012)+28*Math.cos(x*.021));
    a.setPaint(new GradientPaint(x,y-80,new Color(0x006affab,true),x,y+80,new Color(0x906affab,true)));
    a.drawLine(x,y-80,x,y+80);
  }
  for(int k=0;k<2;k++)for(int i=-1;i<11;i++){
   int x=i*143+k*55,yy=199+(i*617+1000)%76+k*68;
   if(t==2||t==9){tri(x,540,170,540-yy,ink(p[3+k]));tri(x,yy+51,Math.round(170f*51/(540-yy)),51,0xffecfcff);}
   else if(t==6){
    super.rect(x-75,yy,137,400,5,ink(p[3+k]));
    for(int j=0;j<5;j++)for(int l=0;l<8;l++)if((i+j*l)%3==0)super.rect(x-60+23*j,yy+12+19*l,10,8,1,0x99ffde86);
   }else if(t==7||t==8){
    tri(x,540,148,540-yy,ink(p[3+k]));
    if(t==7)tri(x,0,89,yy-60,ink(p[4+k]));
    else tri(x,yy+47,Math.round(148f*47/(540-yy)),47,0xfffa7750);
   }else if(t==4){
    super.rect(x-100,yy+97,260,380,95,ink(p[3+k]));
   }else super.rect(x-99,yy,204,420,t==1?24:102,ink(p[3+k]));
  }
  for(int j=0;j<26;j++){
   int x=j*47,y=365+j*19%52,c=ink(p[5]);
   if(t==2||t==9){tri(x,y+33,27,70,c);tri(x,y+4,20,60,c);}
   else if(t==1){super.rect(x,y-20,9,110,4,c);super.rect(x-10,y+8,28,8,4,c);}
   else if(t==4){
    if(j%4==0){super.rect(x,y-57,8,126,4,c);
     for(int k=-2;k<=2;k++){a.setColor(new Color(c));a.fillOval(x-24+k*16,y-66+k*k*4,55,17);}}
    else super.rect(x,y+35,39,3,1,0x88ffffff);
   }else if(t==5){super.rect(x,y,9,100,4,c);disk(x,y,40,c);disk(x-10,y-14,32,0xffef90ba);}
   else if(t==6){super.rect(x,y-17,38,215,2,c);super.rect(x+15,y-47,9,42,1,c);}
   else if(t==7||t==8){tri(x,505,42,580-y,c);tri(x,505,18,560-y,ink(p[4]));}
   else {disk(x,y,36,c);if(t==3)disk(x,y-14,5,0xffffc1e6);}
  }
  a.dispose();
  ImageIO.write(sheet,"png",new File("assets/world"+index+".png"));
 }
 public static void main(String[] args)throws Exception{for(int i=0;i<10;i++)new WorldArt().sky(i);}
}
