package pl.flipweather;
import android.content.Context;
import androidx.work.*;
import java.util.concurrent.TimeUnit;
public class WeatherWorker extends Worker {
 public WeatherWorker(Context c,WorkerParameters p){super(c,p);}
 static void schedule(Context c){WorkManager.getInstance(c).enqueueUniquePeriodicWork("weather-periodic",ExistingPeriodicWorkPolicy.UPDATE,new PeriodicWorkRequest.Builder(WeatherWorker.class,30,TimeUnit.MINUTES).build());}
 static void refresh(Context c){WorkManager.getInstance(c).enqueueUniqueWork("weather-now",ExistingWorkPolicy.REPLACE,new OneTimeWorkRequest.Builder(WeatherWorker.class).build());}
 @Override public Result doWork(){Context c=getApplicationContext();String city=Store.city(c),provider=Store.provider(c);double lat=Store.lat(c),lon=Store.lon(c);
 try{IcmWeatherProvider icm="icm".equals(provider)?new IcmWeatherProvider(c):null;Weather w=ExtraForecast.isExtra(provider)?ExtraForecast.weather(ExtraForecast.get(c,provider,lat,lon,!"met".equals(provider)).data):icm==null?new OpenMeteo().read(lat,lon):icm.read(lat,lon);if(isStopped())return Result.success();Store.save(c,w,city,lat,lon,provider,icm!=null&&icm.partialDay);ClockWidget.updateAll(c);return Result.success();}
 catch(Exception e){if(isStopped())return Result.success();if(city.equals(Store.city(c))&&lat==Store.lat(c)&&lon==Store.lon(c)&&provider.equals(Store.provider(c)))Store.p(c).edit().putBoolean("error",true).apply();ClockWidget.updateAll(c);return Result.success();}
 }
}