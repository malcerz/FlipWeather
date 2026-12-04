package pl.flipweather;

import android.content.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

final class ExtraForecast {
 static boolean isExtra(String id){return "met".equals(id)||"imgw".equals(id);}
 static final String[] FIELDS={"time","temperature_2m","weather_code","precipitation","precipitation_probability","wind_speed_10m","relative_humidity_2m","pressure_msl","is_day","cloud_cover","wind_gusts_10m","wind_direction_10m","apparent_temperature","visibility","uv_index"};
 private static SharedPreferences cache(Context c,String id){return c.getSharedPreferences("extra_forecast_"+id,Context.MODE_PRIVATE);}
 static synchronized void invalidate(Context c,String id){cache(c,id).edit().clear().apply();}
 static final class Result {final JSONObject data;final boolean cached;Result(JSONObject j,boolean cached){data=j;this.cached=cached;}}
 static synchronized Result get(Context c,String id,double lat,double lon,boolean allowNetwork)throws Exception{
  if(!isExtra(id))throw new IOException("Nieznany dostawca");
  if("met".equals(id)&&!Store.p(c).getBoolean("met_consent",false))throw new IOException("Najpierw zaakceptuj warunki MET Norway");
  String key=IcmWeatherProvider.locationKey(lat,lon);SharedPreferences p=cache(c,id);
  boolean same=key.equals(p.getString("key",""));JSONObject old=null;
  try{if(same)old=new JSONObject(p.getString("data",""));}catch(Exception ignored){}
  long now=System.currentTimeMillis();
  if(old!=null&&(!allowNetwork||now<p.getLong("expires",0)))return new Result(old,!allowNetwork||now-p.getLong("fetched",0)>3*3600000L);
  if(!allowNetwork)throw new IOException("Otwórz ekran prognozy, aby pobrać dane MET Norway");
  boolean met="met".equals(id);
  // MET requires at most four decimal places, cache headers, an identifying UA and gzip support.
  double y=((long)(lat*10000))/10000.0,x=((long)(lon*10000))/10000.0;
  String url=met?String.format(Locale.US,"https://api.met.no/weatherapi/locationforecast/2.0/complete?lat=%.4f&lon=%.4f",y,x):String.format(Locale.US,"https://meteo.imgw.pl/api/v1/forecast/fcapi?m=alaro&lat=%.4f&lon=%.4f",y,x);
  if(!met){String token=Store.p(c).getString("imgw_token","");if(!token.isEmpty())url+="&token="+URLEncoder.encode(token,"UTF-8");}
  HttpURLConnection conn=null;
  try{
   conn=(HttpURLConnection)new URL(url).openConnection();conn.setConnectTimeout(12000);conn.setReadTimeout(18000);
   conn.setRequestProperty("User-Agent","FlipWeather/0.7 github.com/malcerz/FlipWeather");
   conn.setRequestProperty("Accept","application/json");conn.setRequestProperty("Accept-Encoding","gzip");
   if(same&&!p.getString("modified","").isEmpty())conn.setRequestProperty("If-Modified-Since",p.getString("modified",""));
   int status=conn.getResponseCode();long expires=Math.max(now+30*60000L,conn.getHeaderFieldDate("Expires",now+30*60000L));
   if(status==304&&old!=null){p.edit().putLong("expires",expires).putLong("fetched",now).apply();return new Result(old,false);}
   if(status!=200){if(status==429||status==403){long wait=3600000L;try{wait=Math.max(wait,Long.parseLong(conn.getHeaderField("Retry-After"))*1000);}catch(Exception ignored){}if(same)p.edit().putLong("expires",now+wait).apply();}throw new IOException(ProviderChoice.label(id)+" HTTP "+status+(!met&&(status==401||status==403)?" – sprawdź dostęp/token IMGW w ustawieniach":""));}
   JSONObject raw;
   try(InputStream base=conn.getInputStream();InputStream in="gzip".equalsIgnoreCase(conn.getContentEncoding())?new GZIPInputStream(base):base;ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>8000000)throw new IOException("Za duża odpowiedź prognozy");}
    raw=new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
   }
   JSONObject data=met?parseMet(raw,lat,lon):parseImgw(raw,lat,lon);
   if(data.getJSONObject("hourly").getJSONArray("time").length()==0)throw new IOException("Brak prawidłowych godzin prognozy");
   p.edit().putString("key",key).putString("data",data.toString()).putString("modified",conn.getHeaderField("Last-Modified")==null?"":conn.getHeaderField("Last-Modified")).putLong("expires",expires).putLong("fetched",now).apply();
   return new Result(data,false);
  }catch(Exception e){if(old!=null)return new Result(old,true);throw e;}finally{if(conn!=null)conn.disconnect();}
 }
 private static JSONObject empty()throws JSONException{JSONObject j=new JSONObject();for(String f:FIELDS)j.put(f,new JSONArray());return j;}
 private static void add(JSONObject h,long time,double[] vals)throws JSONException{
  h.getJSONArray("time").put(time);
  for(int i=1;i<FIELDS.length;i++)h.getJSONArray(FIELDS[i]).put(Double.isFinite(vals[i-1])?vals[i-1]:JSONObject.NULL);
 }
 private static double val(JSONObject j,String k){return j==null?Double.NaN:j.optDouble(k,Double.NaN);}
 private static double celsius(double v){return v>150?v-273.15:v;}
 private static double temp(double v){v=celsius(v);return Math.abs(v)<=100?v:Double.NaN;}
 private static JSONObject child(JSONObject j,String k){return j==null?null:j.optJSONObject(k);}
 private static double wind(double v){return v>=0?v*3.6:Double.NaN;}
 private static JSONObject wrapper(JSONObject h,String zone)throws JSONException{return new JSONObject().put("hourly",h).put("timezone",zone);}
 private static JSONObject parseMet(JSONObject raw,double lat,double lon)throws Exception{
  JSONObject h=empty();JSONArray a=raw.getJSONObject("properties").getJSONArray("timeseries");
  for(int i=0;i<a.length();i++){
   JSONObject r=a.getJSONObject(i),data=r.getJSONObject("data"),d=child(child(data,"instant"),"details");long ts=Instant.parse(r.getString("time")).getEpochSecond();double t=temp(val(d,"air_temperature"));if(!Double.isFinite(t))continue;
   JSONObject next=child(data,"next_1_hours");boolean hourly=next!=null;if(next==null)next=child(data,"next_6_hours");JSONObject details=child(next,"details"),summary=child(next,"summary");
   String symbol=summary==null?"":summary.optString("symbol_code");double cloud=val(d,"cloud_area_fraction"),speed=wind(val(d,"wind_speed"));
   boolean day=symbol.endsWith("_day")||(!symbol.endsWith("_night")&&IcmWeatherProvider.isDay(ts,lat,lon));
   double feels=t<=10&&speed>4.8?13.12+.6215*t-11.37*Math.pow(speed,.16)+.3965*t*Math.pow(speed,.16):Double.NaN;
   add(h,ts,new double[]{t,metCode(symbol,cloud),hourly?val(details,"precipitation_amount"):Double.NaN,hourly?val(details,"probability_of_precipitation"):Double.NaN,speed,val(d,"relative_humidity"),val(d,"air_pressure_at_sea_level"),day?1:0,cloud,wind(val(d,"wind_speed_of_gust")),val(d,"wind_from_direction"),feels,Double.NaN,val(d,"ultraviolet_index_clear_sky")});
  }return wrapper(h,ZoneId.systemDefault().getId());
 }
 private static int metCode(String symbol,double cloud){
  if(symbol.contains("thunder"))return 95;if(symbol.contains("sleet"))return 66;
  if(symbol.contains("snow"))return symbol.contains("heavy")?75:71;if(symbol.contains("rain"))return symbol.contains("heavy")?65:symbol.contains("light")?61:63;
  if(symbol.contains("fog"))return 45;if(symbol.startsWith("clearsky"))return 0;if(symbol.startsWith("fair"))return 1;if(symbol.startsWith("partlycloudy"))return 2;if(symbol.startsWith("cloudy"))return 3;
  return Double.isFinite(cloud)?cloud<15?0:cloud<40?1:cloud<80?2:3:-1;
 }
 private static JSONObject parseImgw(JSONObject raw,double lat,double lon)throws Exception{
  JSONObject h=empty();JSONArray rows=raw.getJSONObject("data").getJSONArray("Data");TreeMap<Long,JSONObject> sorted=new TreeMap<>();
  for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r==null)continue;try{String date=r.getString("Date");long ts=OffsetDateTime.parse(date).toEpochSecond();sorted.put(ts,r);}catch(Exception ignored){}}
  for(Map.Entry<Long,JSONObject> item:sorted.entrySet()){
   long ts=item.getKey();JSONObject r=item.getValue();double t=temp(val(r,"Temperature"));if(!Double.isFinite(t))continue;
   String icon=r.optString("Icon");java.util.regex.Matcher m=java.util.regex.Pattern.compile("z(\\d{2})",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(icon);int code=m.find()?Integer.parseInt(m.group(1)):-1;
   double rain=val(r,"Precipitation"),speed=wind(val(r,"Wind_Speed"));
   // Only the fields whose meaning is established by the public frontend payload are mapped.
   add(h,ts,new double[]{t,code,rain,Double.NaN,speed,Double.NaN,Double.NaN,IcmWeatherProvider.isDay(ts,lat,lon)?1:0,Double.NaN,Double.NaN,Double.NaN,temp(val(r,"Chill")),Double.NaN,Double.NaN});
  }return wrapper(h,"Europe/Warsaw");
 }
 static Weather weather(JSONObject data)throws Exception{
  JSONObject h=data.getJSONObject("hourly");JSONArray times=h.getJSONArray("time"),temps=h.getJSONArray("temperature_2m");long now=Instant.now().getEpochSecond();int nearest=-1;long delta=Long.MAX_VALUE;
  ZoneId zone=ZoneId.of(data.optString("timezone","Europe/Warsaw"));LocalDate today=Instant.ofEpochSecond(now).atZone(zone).toLocalDate();double hi=-Double.MAX_VALUE,lo=Double.MAX_VALUE;
  for(int i=0;i<times.length();i++){long ts=times.getLong(i);double t=temps.optDouble(i,Double.NaN);if(!Double.isFinite(t))continue;long d=Math.abs(now-ts);if(d<delta){nearest=i;delta=d;}if(Instant.ofEpochSecond(ts).atZone(zone).toLocalDate().equals(today)){hi=Math.max(hi,t);lo=Math.min(lo,t);}}
  if(nearest<0||delta>3*3600)throw new IOException("Prognoza nie obejmuje aktualnej godziny");
  double t=temps.getDouble(nearest);if(hi==-Double.MAX_VALUE){hi=t;lo=t;}
  return new Weather(t,hi,lo,h.getJSONArray("weather_code").optInt(nearest,-1),h.getJSONArray("is_day").optInt(nearest,0)==1);
 }
 static void publish(Context c,String id,double lat,double lon,Result r)throws Exception{
  Weather w=weather(r.data);Store.save(c,w,Store.city(c),lat,lon,id,false);ClockWidget.updateAll(c);
 }
}