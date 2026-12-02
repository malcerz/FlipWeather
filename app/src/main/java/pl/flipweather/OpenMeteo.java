package pl.flipweather;
import org.json.JSONObject;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
final class OpenMeteo implements WeatherProvider {
 static JSONObject get(String address)throws Exception {
 HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setRequestProperty("Accept","application/json");
 try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>2000000)throw new IOException("Za dużo danych");}return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));}}finally{c.disconnect();}
 }
 public Weather read(double lat,double lon)throws Exception {
 JSONObject j=get(String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1",lat,lon));
 JSONObject c=j.getJSONObject("current"),d=j.getJSONObject("daily");
 return new Weather(c.getDouble("temperature_2m"),d.getJSONArray("temperature_2m_max").getDouble(0),d.getJSONArray("temperature_2m_min").getDouble(0),c.getInt("weather_code"),c.getInt("is_day")==1);
 }
 static JSONObject cities(String city)throws Exception{return get("https://geocoding-api.open-meteo.com/v1/search?name="+URLEncoder.encode(city,"UTF-8")+"&count=10&language=pl&format=json");}
}