package pl.flipweather;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.util.HashMap;
import java.util.Map;

/**
 * Unmodified Oxygen weather PNGs (KDE, LGPL-3.0-or-later).
 * Original files and license notices are preserved in this repository.
 * Transparency is cropped only in memory to center the visible graphic.
 */
final class WeatherIcon {
 private static final Map<Integer,Bitmap> CACHE=new HashMap<>();
 private static int resource(int code,boolean day){
  if(code==0)return day?R.drawable.wx_clear:R.drawable.wx_clear_night;
  if(code==1||code==2)return day?R.drawable.wx_few_clouds:R.drawable.wx_few_clouds_night;
  if(code==3)return R.drawable.wx_many_clouds;
  if(code==45||code==48)return R.drawable.wx_mist;
  if(code==56||code==57||code==66||code==67)return R.drawable.wx_freezing_rain;
  if(code>=95)return R.drawable.wx_storm;
  if((code>=71&&code<=77)||code==85||code==86)return R.drawable.wx_snow;
  if(code>=51&&code<=82)return R.drawable.wx_showers;
  return R.drawable.wx_clouds;
 }
 static synchronized Bitmap render(Context context,int code,boolean day){
  int id=resource(code,day);
  Bitmap cached=CACHE.get(id);if(cached!=null&&!cached.isRecycled())return cached;
  Bitmap b=BitmapFactory.decodeResource(context.getResources(),id);
  if(b==null)return Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);
  int w=b.getWidth(),h=b.getHeight(),left=w,top=h,right=-1,bottom=-1;
  int[] pixels=new int[w*h];b.getPixels(pixels,0,w,0,0,w,h);
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){if((pixels[y*w+x]>>>24)>12){left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x);bottom=Math.max(bottom,y);}}
  if(right>=left&&bottom>=top){
   left=Math.max(0,left-2);top=Math.max(0,top-2);right=Math.min(w-1,right+2);bottom=Math.min(h-1,bottom+2);
   b=Bitmap.createBitmap(b,left,top,right-left+1,bottom-top+1);
  }
  CACHE.put(id,b);return b;
 }
}