package pl.flipweather;
import android.graphics.*;
final class Plate {
 static Bitmap render(boolean light){
 Bitmap b=Bitmap.createBitmap(320,300,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(3);
 p.setColor(light?0xFF888888:0xFF303030);c.drawRoundRect(2,2,318,298,25,25,p);
 p.setColor(light?0xFFE0E0E0:0xFF686868);c.drawRoundRect(5,5,315,295,23,23,p);
 p.setColor(light?0xFF999999:0xFF252525);c.drawRoundRect(8,9,312,293,21,21,p);
 p.setShader(new LinearGradient(0,12,0,290,light?new int[]{0xFFEAEAEA,0xFFFFFFFF,0xFFD8D8D8,0xFFF8F8F8}:new int[]{0xFF080808,0xFF353535,0xFF000000,0xFF030303},new float[]{0,.499f,.5f,1},Shader.TileMode.CLAMP));c.drawRoundRect(10,12,310,290,20,20,p);p.setShader(null);
 p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setColor(light?0xFFBBBBBB:0xFF444444);c.drawRoundRect(10,12,310,290,20,20,p);return b;
 }
}