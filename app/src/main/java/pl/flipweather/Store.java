package pl.flipweather;
import android.content.Context;
import android.content.SharedPreferences;
final class Store {
 static SharedPreferences p(Context c){return c.getSharedPreferences("flip",Context.MODE_PRIVATE);}
 static String city(Context c){return p(c).getString("city","Gdańsk");}
 static double lat(Context c){return Double.parseDouble(p(c).getString("lat","54.3520"));}
 static double lon(Context c){return Double.parseDouble(p(c).getString("lon","18.6466"));}
 static boolean light(Context c){return p(c).getBoolean("light",false);}
 static synchronized void location(Context c,String city,double lat,double lon){p(c).edit().putString("city",city).putString("lat",Double.toString(lat)).putString("lon",Double.toString(lon)).remove("weatherCity").remove("updated").remove("error").apply();}
 static synchronized void save(Context c,Weather w,String city,double lat,double lon){if(!city.equals(city(c))||lat!=lat(c)||lon!=lon(c))return;p(c).edit().putString("weatherCity",city).putString("now",Weather.degrees(w.now)).putString("range",Weather.degrees(w.high)+"/"+Weather.degrees(w.low)).putInt("code",w.code).putBoolean("day",w.day).putLong("updated",System.currentTimeMillis()).remove("error").apply();}
}