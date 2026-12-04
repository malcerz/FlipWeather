package pl.flipweather;
import android.content.Context;
import android.content.SharedPreferences;
final class Store {
 static SharedPreferences p(Context c){return c.getSharedPreferences("flip",Context.MODE_PRIVATE);}
 static String city(Context c){return p(c).getString("city","Gdańsk");}
 static String place(Context c){String d=p(c).getString("district","");return d.isEmpty()?city(c):city(c)+" – "+d;}
 static synchronized void saveDistrict(Context c,double lat,double lon,String district){if(lat!=lat(c)||lon!=lon(c))return;p(c).edit().putString("district",district).putString("district_key",IcmWeatherProvider.locationKey(lat,lon)).putLong("district_checked",System.currentTimeMillis()).apply();}
 static String range(Weather w){return Math.round(w.high)+"/"+Math.round(w.low);}
 static double lat(Context c){return Double.parseDouble(p(c).getString("lat","54.3520"));}
 static double lon(Context c){return Double.parseDouble(p(c).getString("lon","18.6466"));}
 static boolean light(Context c){return p(c).getBoolean("light",false);}
 static String provider(Context c){return p(c).getString("provider","open");}
 static synchronized void selectProvider(Context c,String provider){p(c).edit().putString("provider",provider).remove("weatherCity").remove("updated").remove("error").apply();}
 static synchronized void location(Context c,String city,double lat,double lon){p(c).edit().remove("district").remove("district_key").remove("district_checked").putString("city",city).putString("lat",Double.toString(lat)).putString("lon",Double.toString(lon)).remove("weatherCity").remove("updated").remove("error").apply();}
 static synchronized void save(Context c,Weather w,String city,double lat,double lon,String provider,boolean partial){if(!city.equals(city(c))||lat!=lat(c)||lon!=lon(c)||!provider.equals(provider(c)))return;p(c).edit().putString("weatherCity",city).putString("weatherProvider",provider).putString("now",Weather.degrees(w.now)).putString("range",range(w)).putBoolean("partial_day",partial).putInt("code",w.code).putBoolean("day",w.day).putLong("updated",System.currentTimeMillis()).remove("error").apply();}
}