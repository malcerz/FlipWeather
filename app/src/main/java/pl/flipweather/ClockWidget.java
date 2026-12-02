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
 float scale=Math.max(.48f,Math.min(width/300f,height/185f));
 size(v,R.id.hours,96*scale);size(v,R.id.minutes,96*scale);size(v,R.id.date,13*scale);size(v,R.id.city,15*scale);size(v,R.id.description,14*scale);size(v,R.id.temperature,29*scale);size(v,R.id.range,16*scale);
 SharedPreferences p=Store.p(c);String city=Store.city(c);v.setTextViewText(R.id.city,city);
 if(city.equals(p.getString("weatherCity",""))&&Store.provider(c).equals(p.getString("weatherProvider","open"))){int code=p.getInt("code",0);String desc=Weather.description(code);if(p.getBoolean("error",false)||System.currentTimeMillis()-p.getLong("updated",0)>3*3600000L)desc+=" • stare";v.setTextViewText(R.id.description,desc);v.setTextViewText(R.id.temperature,p.getString("now","—°"));v.setTextViewText(R.id.range,p.getString("range","—/—"));if(code>=0)v.setImageViewBitmap(R.id.weather_icon,WeatherIcon.render(code,p.getBoolean("day",true)));else v.setImageViewResource(R.id.weather_icon,0);}
 else{v.setTextViewText(R.id.description,p.getBoolean("error",false)?"Brak danych pogody":"Pobieranie pogody…");v.setTextViewText(R.id.temperature,"—°");v.setTextViewText(R.id.range,"—/—");v.setImageViewResource(R.id.weather_icon,0);}
 v.setOnClickPendingIntent(R.id.root,PendingIntent.getActivity(c,id,new Intent(c,SettingsActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));m.updateAppWidget(id,v);
 }
 private static void size(RemoteViews v,int id,float dp){v.setTextViewTextSize(id,TypedValue.COMPLEX_UNIT_DIP,dp);}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)render(c,m,id,m.getAppWidgetOptions(id));WeatherWorker.schedule(c);WeatherWorker.refresh(c);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){render(c,m,id,o);}
 @Override public void onDisabled(Context c){WorkManager.getInstance(c).cancelUniqueWork("weather-periodic");}
}