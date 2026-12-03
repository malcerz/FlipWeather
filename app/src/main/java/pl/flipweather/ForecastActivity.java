package pl.flipweather;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
public class ForecastActivity extends Activity {
 private final ExecutorService io=Executors.newSingleThreadExecutor();
 private LinearLayout body;private TextView status;private int generation=0;
 private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);
 ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(20),dp(16),dp(20));scroll.addView(root);setContentView(scroll);
 if(Build.VERSION.SDK_INT>=35){root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(dp(16)+a.left,dp(16)+a.top,dp(16)+a.right,dp(16)+a.bottom);return i;});root.requestApplyInsets();}
 TextView title=label(root,Store.city(this),28,true);LinearLayout tools=new LinearLayout(this);root.addView(tools);
 Button refresh=new Button(this);refresh.setText("Odśwież");tools.addView(refresh);refresh.setOnClickListener(v->load());
 Button settings=new Button(this);settings.setText("Ustawienia");tools.addView(settings);settings.setOnClickListener(v->startActivity(new Intent(this,SettingsActivity.class)));
 status=label(root,"",14,false);body=new LinearLayout(this);body.setOrientation(1);root.addView(body);
 }
 @Override protected void onResume(){super.onResume();load();}
 private TextView label(LinearLayout parent,String text,int size,boolean bold){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);if(bold)v.setTypeface(null,1);v.setPadding(0,dp(5),0,dp(5));parent.addView(v);return v;}
 private void load(){int token=++generation;String provider=Store.provider(this),city=Store.city(this);double lat=Store.lat(this),lon=Store.lon(this);boolean icm="icm".equals(provider);status.setText("Pobieranie: "+city+" • "+(icm?"ICM UM4_60":"Open-Meteo"));body.removeAllViews();
 io.execute(()->{try{
 List<Hour> hours;ZoneId zone;boolean cached=false;
 if(icm){JSONObject data=new IcmWeatherProvider(this).forecast(lat,lon).getJSONObject("data");hours=icmHours(data);zone=ZoneId.of("Europe/Warsaw");}
 else{String key=IcmWeatherProvider.locationKey(lat,lon);android.content.SharedPreferences prefs=getSharedPreferences("open_forecast",MODE_PRIVATE);JSONObject j;
 try{j=OpenMeteo.get(String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f&hourly=temperature_2m,weather_code,precipitation,precipitation_probability,wind_speed_10m,relative_humidity_2m,pressure_msl,is_day&wind_speed_unit=kmh&timezone=auto&timeformat=unixtime&forecast_days=7",lat,lon));prefs.edit().putString("location",key).putString("data",j.toString()).apply();}
 catch(Exception e){if(!key.equals(prefs.getString("location","")))throw e;j=new JSONObject(prefs.getString("data","{}"));cached=true;}
 hours=openHours(j.getJSONObject("hourly"));zone=ZoneId.of(j.optString("timezone","Europe/Warsaw"));}
 final boolean offline=cached;runOnUiThread(()->{if(isDestroyed()||generation!=token)return;status.setText(city+" • "+(icm?"ICM UM4_60":"Open-Meteo")+(offline?" • dane zapisane":""));show(hours,zone,icm,lat,lon);});
 }catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&generation==token)status.setText("Brak prognozy: "+e.getClass().getSimpleName());});}});}
 private void show(List<Hour> all,ZoneId zone,boolean icm,double lat,double lon){
 body.removeAllViews();long now=Instant.now().getEpochSecond();Hour current=null;for(Hour h:all)if(h.time<=now&&now-h.time<3600)current=h;
 if(current!=null){LinearLayout headline=new LinearLayout(this);headline.setGravity(Gravity.CENTER_VERTICAL);body.addView(headline);ImageView img=new ImageView(this);if(current.code>=0)img.setImageBitmap(WeatherIcon.render(current.code,current.day));headline.addView(img,new LinearLayout.LayoutParams(dp(100),dp(75)));LinearLayout detail=new LinearLayout(this);detail.setOrientation(1);headline.addView(detail);label(detail,Weather.degrees(current.temp),36,true);label(detail,Weather.description(current.code),16,false);label(body,"Wiatr: "+fmt(current.wind," km/h")+"   Wilgotność: "+fmt(current.humidity,"%")+"   Ciśnienie: "+fmt(current.pressure," hPa"),15,false);}
 label(body,"Najbliższe godziny",20,true);
 HorizontalScrollView hs=new HorizontalScrollView(this);LinearLayout strip=new LinearLayout(this);hs.addView(strip);body.addView(hs);int shown=0;DateTimeFormatter hf=DateTimeFormatter.ofPattern("HH:mm");
 for(Hour h:all){if(h.time<now-3600||shown>=24)continue;shown++;LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setGravity(Gravity.CENTER);box.setPadding(dp(5),dp(3),dp(5),dp(3));strip.addView(box,new LinearLayout.LayoutParams(dp(76),-2));label(box,hf.format(Instant.ofEpochSecond(h.time).atZone(zone)),13,false);ImageView icon=new ImageView(this);if(h.code>=0)icon.setImageBitmap(WeatherIcon.render(h.code,h.day));box.addView(icon,new LinearLayout.LayoutParams(dp(60),dp(46)));label(box,Weather.degrees(h.temp),18,true);label(box,fmt(h.prob,"%"),12,false);label(box,fmt(h.rain," mm"),12,false);}
 label(body,"Kolejne dni",20,true);TreeMap<LocalDate,List<Hour>> days=new TreeMap<>();LocalDate today=Instant.now().atZone(zone).toLocalDate();for(Hour h:all){LocalDate d=Instant.ofEpochSecond(h.time).atZone(zone).toLocalDate();if(!d.isBefore(today))days.computeIfAbsent(d,k->new ArrayList<>()).add(h);}
 for(Map.Entry<LocalDate,List<Hour>> e:days.entrySet()){double hi=-Double.MAX_VALUE,lo=Double.MAX_VALUE,rain=0;int code=-1;for(Hour h:e.getValue()){if(Double.isFinite(h.temp)){hi=Math.max(hi,h.temp);lo=Math.min(lo,h.temp);}if(Double.isFinite(h.rain))rain+=h.rain;code=Math.max(code,h.code);}if(hi==-Double.MAX_VALUE)continue;boolean partial=e.getValue().size()<Duration.between(e.getKey().atStartOfDay(zone),e.getKey().plusDays(1).atStartOfDay(zone)).toHours();label(body,e.getKey().format(DateTimeFormatter.ofPattern("EEE, dd MMM",new Locale("pl")))+"   "+(partial?"~":"")+Weather.degrees(hi)+" / "+Weather.degrees(lo)+"   •   "+Weather.description(code)+"   •   "+fmt(rain," mm"),16,false);}
 if(icm){Button b=new Button(this);b.setText("Meteogram / Meteo ICM");body.addView(b);b.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(String.format(Locale.US,"https://app.meteo.pl/home/%.5f,%.5f",lat,lon))));}catch(ActivityNotFoundException ignored){}});label(body,"ICM: zakres ~ oznacza niepełną dobę; ikony obliczane z parametrów modelu.",13,false);}
 }
 private static String fmt(double v,String unit){return Double.isFinite(v)?String.format(Locale.getDefault(),"%.1f%s",v,unit):"—";}
 private static final class Hour{long time;double temp,rain,prob,wind,humidity,pressure;int code;boolean day;}
 private static double val(JSONObject j,String k,int i){JSONArray a=j.optJSONArray(k);return a==null?Double.NaN:a.optDouble(i,Double.NaN);}
 private static List<Hour> openHours(JSONObject j)throws JSONException{JSONArray t=j.getJSONArray("time");List<Hour> list=new ArrayList<>();for(int i=0;i<t.length();i++){Hour h=new Hour();h.time=t.getLong(i);h.temp=val(j,"temperature_2m",i);if(!Double.isFinite(h.temp))continue;h.code=(int)val(j,"weather_code",i);h.rain=val(j,"precipitation",i);h.prob=val(j,"precipitation_probability",i);h.wind=val(j,"wind_speed_10m",i);h.humidity=val(j,"relative_humidity_2m",i);h.pressure=val(j,"pressure_msl",i);h.day=val(j,"is_day",i)==1;list.add(h);}return list;}
 private static double iv(JSONObject d,String k,long ts){JSONObject s=d.optJSONObject(k);if(s==null)return Double.NaN;long step=s.optLong("interval",0);if(step<=0)return Double.NaN;int i=(int)Math.round((ts-s.optLong("first_timestamp"))/(double)step);double v=val(s,"data",i);return Math.abs(v)<1e7?v:Double.NaN;}
 private List<Hour> icmHours(JSONObject d)throws Exception{JSONObject s=d.getJSONObject("airtmp_point");JSONArray a=s.getJSONArray("data");long first=s.getLong("first_timestamp"),step=s.getLong("interval");List<Hour> list=new ArrayList<>();IcmWeatherProvider provider=new IcmWeatherProvider(this);JSONObject root=new JSONObject().put("data",d);
 for(int i=0;i<a.length();i++){Hour h=new Hour();h.time=first+i*step;h.temp=a.optDouble(i,Double.NaN);if(!Double.isFinite(h.temp)||Math.abs(h.temp)>100)continue;Weather w=provider.decode(root,h.time,Store.lat(this),Store.lon(this));h.code=w.code;h.day=w.day;h.rain=iv(d,"pcpttl_aver",h.time);h.prob=iv(d,"pcpttlprob_point",h.time);h.wind=iv(d,"wind10_sd_true_prev_point",h.time)*3.6;h.humidity=iv(d,"realhum_aver",h.time);h.pressure=iv(d,"slpres_point",h.time)/100;list.add(h);}return list;}
 @Override protected void onDestroy(){generation++;io.shutdownNow();super.onDestroy();}
}