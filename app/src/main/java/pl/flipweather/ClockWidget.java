package pl.flipweather;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.RemoteViews;
import androidx.work.WorkManager;
public class ClockWidget extends AppWidgetProvider {
 static void updateAll(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(int id:m.getAppWidgetIds(new ComponentName(c,ClockWidget.class)))render(c,m,id,m.getAppWidgetOptions(id));}
 static void render(Context c,AppWidgetManager m,int id,Bundle o){
 RemoteViews v=new RemoteViews(c.getPackageName(),Store.light(c)?R.layout.widget_light:R.layout.widget_dark);
 float width=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,300),height=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,185);if(width<=0)width=300;if(height<=0)height=185;
 // Legacy launchers report minimum dimensions across orientations, not the current portrait bounds.
 boolean portrait=c.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_PORTRAIT;
 float screenWidth=c.getResources().getDisplayMetrics().widthPixels/c.getResources().getDisplayMetrics().density;
 float screenHeight=c.getResources().getDisplayMetrics().heightPixels/c.getResources().getDisplayMetrics().density;
 if(portrait){width=Math.max(width,o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,0));height=Math.max(height,o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,0));}
 if(android.os.Build.VERSION.SDK_INT>=31){
  java.util.ArrayList<android.util.SizeF> sizes=o.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
  if(sizes!=null&&!sizes.isEmpty()){
   android.util.SizeF best=null;
   for(android.util.SizeF s:sizes){if(s.getWidth()>screenWidth||s.getHeight()>screenHeight)continue;if(best==null||(portrait?s.getHeight()>best.getHeight():s.getWidth()>best.getWidth()))best=s;}
   if(best!=null){width=best.getWidth();height=best.getHeight();}
  }
 }
 // The reference occupies ~72% of the display in a full-width Nova slot.
 float desired=Math.min(screenWidth*.72f,width*.98f);
 float scale=Math.max(.25f,Math.min(desired/300f,height/185f));
 // Some Nova versions supply conservative size hints. Permit a user adjustment.
 float zoom=Store.p(c).getInt("widget_zoom",100)/100f;
 scale=Math.min(scale*zoom,Math.min(Math.min(width,screenWidth)/300f,height/185f));
 if(android.os.Build.VERSION.SDK_INT>=31){dim(v,R.id.content,300*scale,185*scale);dim(v,R.id.clock_row,300*scale,132*scale);dim(v,R.id.info,300*scale,53*scale);dim(v,R.id.clock_gap,16*scale,1);dim(v,R.id.weather_icon,106*scale,78*scale);v.setViewLayoutMargin(R.id.weather_icon,RemoteViews.MARGIN_TOP,93*scale,TypedValue.COMPLEX_UNIT_DIP);}
 android.graphics.Bitmap plate=Plate.render(Store.light(c));v.setImageViewBitmap(R.id.plate_hours,plate);v.setImageViewBitmap(R.id.plate_minutes,plate);
 size(v,R.id.hours,99*scale);size(v,R.id.minutes,99*scale);size(v,R.id.date,13*scale);size(v,R.id.city,15*scale);size(v,R.id.description,14*scale);size(v,R.id.temperature,29*scale);size(v,R.id.range,16*scale);
 SharedPreferences p=Store.p(c);String city=Store.city(c);v.setTextViewText(R.id.city,city);
 if(city.equals(p.getString("weatherCity",""))&&Store.provider(c).equals(p.getString("weatherProvider","open"))){int code=p.getInt("code",0);String desc=Weather.description(code);if(p.getBoolean("error",false)||System.currentTimeMillis()-p.getLong("updated",0)>3*3600000L)desc+=" • stare";v.setTextViewText(R.id.description,desc);v.setTextViewText(R.id.temperature,p.getString("now","—°"));v.setTextViewText(R.id.range,p.getString("range","—/—").replace("~","").replace("°",""));if(code>=0)v.setImageViewBitmap(R.id.weather_icon,WeatherIcon.render(c,code,p.getBoolean("day",true)));else v.setImageViewResource(R.id.weather_icon,0);}
 else{v.setTextViewText(R.id.description,p.getBoolean("error",false)?"Brak danych pogody":"Pobieranie pogody…");v.setTextViewText(R.id.temperature,"—°");v.setTextViewText(R.id.range,"—/—");v.setImageViewResource(R.id.weather_icon,0);}
 PendingIntent forecast=PendingIntent.getActivity(c,id,new Intent(c,ForecastActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 for(int view:new int[]{R.id.weather_icon,R.id.city,R.id.description,R.id.temperature,R.id.range,R.id.content})v.setOnClickPendingIntent(view,forecast);
 PendingIntent clock=PendingIntent.getActivity(c,id,new Intent(c,ShortcutActivity.class).setAction("pl.flipweather.CLOCK"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 v.setOnClickPendingIntent(R.id.hours,clock);v.setOnClickPendingIntent(R.id.minutes,clock);
 v.setOnClickPendingIntent(R.id.date,PendingIntent.getActivity(c,id,new Intent(c,ShortcutActivity.class).setAction("pl.flipweather.CALENDAR"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));m.updateAppWidget(id,v);
 }
 private static void dim(RemoteViews v,int id,float w,float h){v.setViewLayoutWidth(id,w,TypedValue.COMPLEX_UNIT_DIP);v.setViewLayoutHeight(id,h,TypedValue.COMPLEX_UNIT_DIP);}
 private static void size(RemoteViews v,int id,float dp){v.setTextViewTextSize(id,TypedValue.COMPLEX_UNIT_DIP,dp);}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)render(c,m,id,m.getAppWidgetOptions(id));WeatherWorker.schedule(c);WeatherWorker.refresh(c);UpdateWorker.kick(c);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){render(c,m,id,o);}
 @Override public void onDisabled(Context c){WorkManager.getInstance(c).cancelUniqueWork("weather-periodic");}
}