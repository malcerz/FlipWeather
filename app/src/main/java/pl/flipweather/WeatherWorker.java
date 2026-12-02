package pl.flipweather;
import android.content.Context;
import androidx.work.*;
import java.util.concurrent.TimeUnit;
public class WeatherWorker extends Worker {
 public WeatherWorker(Context c,WorkerParameters p){super(c,p);}
 private static Constraints network(){return new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();}
 static void schedule(Context c){WorkManager.getInstance(c).enqueueUniquePeriodicWork("weather-periodic",ExistingPeriodicWorkPolicy.KEEP,new PeriodicWorkRequest.Builder(WeatherWorker.class,30,TimeUnit.MINUTES).setConstraints(network()).build());}
 static void refresh(Context c){WorkManager.getInstance(c).enqueueUniqueWork("weather-now",ExistingWorkPolicy.REPLACE,new OneTimeWorkRequest.Builder(WeatherWorker.class).setConstraints(network()).build());}
 @Override public Result doWork(){Context c=getApplicationContext();String city=Store.city(c);double lat=Store.lat(c),lon=Store.lon(c);try{Weather w=new OpenMeteo().read(lat,lon);if(isStopped())return Result.success();Store.save(c,w,city,lat,lon);ClockWidget.updateAll(c);return Result.success();}catch(Exception e){if(isStopped())return Result.success();if(city.equals(Store.city(c))&&lat==Store.lat(c)&&lon==Store.lon(c))Store.p(c).edit().putBoolean("error",true).apply();ClockWidget.updateAll(c);return Result.retry();}}
}