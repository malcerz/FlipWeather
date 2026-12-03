package pl.flipweather;
import android.graphics.*;
final class WeatherIcon {
 static Bitmap render(int code,boolean day){
 Bitmap b=Bitmap.createBitmap(240,180,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(3);
 if(code<3){if(day){p.setColor(0xFFFFCC52);c.drawCircle(120,72,37,p);p.setStrokeWidth(5);p.setStrokeCap(Paint.Cap.ROUND);for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine((float)(120+47*Math.cos(a)),(float)(72+47*Math.sin(a)),(float)(120+59*Math.cos(a)),(float)(72+59*Math.sin(a)),p);}}else{p.setColor(0xFFF0EACF);Path moon=new Path();moon.addCircle(120,72,41,Path.Direction.CW);Path cut=new Path();cut.addCircle(141,53,35,Path.Direction.CW);moon.op(cut,Path.Op.DIFFERENCE);c.drawPath(moon,p);}}
 if(code==45||code==48){p.setShader(new RadialGradient(120,105,95,new int[]{0xC0CCCCCC,0x88CCCCCC,0x00CCCCCC},new float[]{0,.4f,1},Shader.TileMode.CLAMP));c.drawOval(16,25,224,175,p);p.setShader(null);return b;}
 if(code>=2){
 // Original layered volumetric cloud artwork, no third-party assets.
 java.util.Random random=new java.util.Random(802);
 for(int layer=0;layer<3;layer++){
  for(int i=0;i<42;i++){float x=43+random.nextFloat()*154,y=83+random.nextFloat()*43;float r=15+random.nextFloat()*24;
   if(layer==0){y-=18;x+=12;r*=.85f;}
   if(layer==2){x=59+random.nextFloat()*120;y=89+random.nextFloat()*35;r*=.73f;}
   int shade=layer==0?180:layer==1?204:230;shade+=random.nextInt(20);
   p.setShader(new RadialGradient(x-r*.23f,y-r*.35f,r,new int[]{Color.argb(240,shade,shade,shade),Color.argb(215,shade-28,shade-25,shade-22),Color.argb(0,130,135,140)},new float[]{0,.55f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);
  }
 }p.setShader(null);
 }
 if(code>=51&&code<=99){p.setStrokeWidth(5);p.setStrokeCap(Paint.Cap.ROUND);boolean snow=(code>=71&&code<=77)||code==85||code==86;p.setColor(snow?0xFFF5F5F5:0xFF80BFFF);for(int i=0;i<4;i++){int x=74+i*29;if(snow){c.drawLine(x-5,148,x+5,158,p);c.drawLine(x+5,148,x-5,158,p);}else c.drawLine(x,145,x-7,163,p);}if(code>=95){p.setColor(0xFFFFD35A);Path bolt=new Path();bolt.moveTo(132,118);bolt.lineTo(114,147);bolt.lineTo(131,147);bolt.lineTo(118,175);bolt.lineTo(157,137);bolt.lineTo(137,137);bolt.close();c.drawPath(bolt,p);}}
 return b;
 }
}