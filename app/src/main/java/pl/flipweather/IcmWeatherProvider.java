package pl.flipweather;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

final class IcmWeatherProvider implements WeatherProvider {
 private static final String BASE="https://devmgramapi.meteo.pl/meteorograms/";
 private final Context context;
 boolean partialDay;
 IcmWeatherProvider(Context c){context=c.getApplicationContext();}
 static String locationKey(double lat,double lon){return Double.toString(lat)+","+Double.toString(lon);}
 JSONObject forecast(double lat,double lon)throws Exception{read(lat,lon);synchronized(IcmWeatherProvider.class){SharedPreferences p=cache();if(!locationKey(lat,lon).equals(p.getString("location","")))throw new IOException("Brak prognozy");return new JSONObject(p.getString("forecast","{}"));}}
 JSONObject cachedForecast(double lat,double lon)throws Exception{synchronized(IcmWeatherProvider.class){SharedPreferences p=cache();if(!locationKey(lat,lon).equals(p.getString("location","")))throw new IOException("Brak zapisanej prognozy dla tej lokalizacji");return new JSONObject(p.getString("forecast",""));}}
 private SharedPreferences cache(){return context.getSharedPreferences("icm_cache",Context.MODE_PRIVATE);}
 private static JSONObject request(String url,JSONObject body)throws Exception {
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
  c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setRequestProperty("Accept","application/json");
  try{
   if(body!=null){c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");byte[] b=body.toString().getBytes(StandardCharsets.UTF_8);c.setFixedLengthStreamingMode(b.length);try(OutputStream out=c.getOutputStream()){out.write(b);}}
   if(c.getResponseCode()!=200)throw new IOException("ICM HTTP "+c.getResponseCode());
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>4000000)throw new IOException("ICM: response too large");}return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));}
  }finally{c.disconnect();}
 }
 @Override public Weather read(double lat,double lon)throws Exception {
  synchronized(IcmWeatherProvider.class){
   long now=Instant.now().getEpochSecond();String key=locationKey(lat,lon);SharedPreferences p=cache();
   boolean same=key.equals(p.getString("location",""));String raw=same?p.getString("forecast",null):null;long cachedRun=same?p.getLong("run",0):0;
   JSONObject old=null;try{if(raw!=null)old=new JSONObject(raw);}catch(JSONException ignored){}
   try{
    long last=same?p.getLong("checked",0):0;
    if(old!=null&&now>=last&&now-last<1800)return decode(old,now,lat,lon);
    JSONArray a=request(BASE+"available",null).getJSONArray("um4_60");TreeSet<Long> runs=new TreeSet<>(Collections.reverseOrder());
    for(int i=0;i<a.length();i++){long r=a.getLong(i);if(r<=now)runs.add(r);}
    if(runs.isEmpty())throw new IOException("ICM: no model runs");
    for(long run:runs){
     if(run==cachedRun&&old!=null){
      Weather w=decode(old,now,lat,lon);p.edit().putLong("checked",now).apply();return w;
     }
     JSONObject point=new JSONObject().put("lat",lat).put("lon",lon);
     JSONObject j=request(BASE+"um4_60",new JSONObject().put("date",run).put("point",point));
     try{Weather w=decode(j,now,lat,lon);p.edit().putString("location",key).putString("forecast",j.toString()).putLong("run",run).putLong("checked",now).apply();return w;}
     catch(IllegalArgumentException ex){if(run<now-60*3600)throw ex;}
    }
    throw new IOException("ICM: forecast does not cover current time");
   }catch(Exception e){
    if(old!=null){try{return decode(old,now,lat,lon);}catch(Exception ignored){}}
    throw e;
   }
  }
 }
 Weather decode(JSONObject root,long now,double lat,double lon)throws JSONException {
  JSONObject d=root.getJSONObject("data");Series t=new Series(d,"airtmp_point");
  double temp=t.interpolate(now);if(!Double.isFinite(temp))throw new IllegalArgumentException("ICM: current hour not covered");
  ZoneId zone=ZoneId.of("Europe/Warsaw");LocalDate date=Instant.ofEpochSecond(now).atZone(zone).toLocalDate();
  long start=date.atStartOfDay(zone).toEpochSecond(),end=date.plusDays(1).atStartOfDay(zone).toEpochSecond();
  double hi=Double.NEGATIVE_INFINITY,lo=Double.POSITIVE_INFINITY;int count=0;
  // Point-temperature extrema, not undocumented spatial/hourly max/min fields.
  for(int i=0;i<t.a.length();i++){long ts=t.first+i*t.step;if(ts<start||ts>=end)continue;double v=t.value(i);if(Double.isFinite(v)){hi=Math.max(hi,v);lo=Math.min(lo,v);count++;}}
  if(count==0){hi=temp;lo=temp;}
  partialDay=count<(end-start)/3600;hi=Math.max(hi,temp);lo=Math.min(lo,temp);
  // Aggregate fields describe forecast intervals. Use the next available hourly endpoint.
  double cloud=sample(d,"cldtot_aver",now),fog=sample(d,"fog_max",now),vis=sample(d,"visibl_min",now);
  double rain=sample(d,"pcpttl_aver",now),kind=sample(d,"pcpttl_type_max",now),storm=sample(d,"storm_max",now);
  int code=-1;
  if(Double.isFinite(storm)&&storm>=0.5)code=95;
  else if(Double.isFinite(rain)&&rain>=0.05){
   // Only type=1 is observed as rain in the supplied sample. Other codes are not verified.
   code=kind==1?61: (temp<=0?71:61);
  }else if((Double.isFinite(vis)&&vis<1000)||(Double.isFinite(fog)&&fog>=0.75))code=45;
  else if(Double.isFinite(cloud)){code=cloud<0.15?0:cloud<0.4?1:cloud<0.8?2:3;}
  return new Weather(temp,hi,lo,code,isDay(now,lat,lon));
 }
 private static double sample(JSONObject d,String k,long now){try{return new Series(d,k).endpoint(now);}catch(Exception e){return Double.NaN;}}
 static boolean isDay(long time,double lat,double lon){
  ZonedDateTime z=Instant.ofEpochSecond(time).atZone(ZoneOffset.UTC);
  double g=2*Math.PI/365*(z.getDayOfYear()-1+(z.getHour()-12)/24.0);
  double eq=229.18*(0.000075+0.001868*Math.cos(g)-0.032077*Math.sin(g)-0.014615*Math.cos(2*g)-0.040849*Math.sin(2*g));
  double dec=0.006918-0.399912*Math.cos(g)+0.070257*Math.sin(g)-0.006758*Math.cos(2*g)+0.000907*Math.sin(2*g)-0.002697*Math.cos(3*g)+0.00148*Math.sin(3*g);
  double ha=Math.toRadians((z.getHour()*60+z.getMinute()+eq+4*lon)/4-180),phi=Math.toRadians(lat);
  return Math.sin(phi)*Math.sin(dec)+Math.cos(phi)*Math.cos(dec)*Math.cos(ha)>Math.sin(Math.toRadians(-0.833));
 }
 private static final class Series{
  final JSONArray a;final long first,step;
  Series(JSONObject d,String key)throws JSONException{JSONObject j=d.getJSONObject(key);a=j.getJSONArray("data");first=j.getLong("first_timestamp");step=j.getLong("interval");if(step<=0)throw new IllegalArgumentException("ICM invalid interval");}
  double value(int i){if(i<0||i>=a.length())return Double.NaN;double v=a.optDouble(i,Double.NaN);return Double.isFinite(v)&&Math.abs(v)<1e7?v:Double.NaN;}
  double endpoint(long now){return value((int)Math.ceil((now-first)/(double)step));}
  double interpolate(long now){double pos=(now-first)/(double)step;int i=(int)Math.floor(pos);double a=value(i);double frac=pos-i;if(frac==0)return a;double b=value(i+1);return Double.isFinite(a)&&Double.isFinite(b)?a+(b-a)*frac:Double.NaN;}
 }
}
