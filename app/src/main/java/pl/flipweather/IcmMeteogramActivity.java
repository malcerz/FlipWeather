package pl.flipweather;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;

public class IcmMeteogramActivity extends Activity {
 private final ExecutorService io=Executors.newSingleThreadExecutor();
 private static final ZoneId ZONE=ZoneId.of("Europe/Warsaw");
 private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd.MM HH:mm");
 private TextView status,details;private Button refresh,zoom;
 private HorizontalScrollView horizontal;private LinearLayout charts;
 private Plot plot;private boolean enlarged;private int generation;
 private double lat,lon;
 private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);lat=Store.lat(this);lon=Store.lon(this);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xFFFFFFFF);root.setPadding(dp(2),dp(4),dp(2),dp(4));setContentView(root);
  if(Build.VERSION.SDK_INT>=35){root.setOnApplyWindowInsetsListener((v,i)->{InsetsCompat.apply(root,i,dp(4));return i;});root.requestApplyInsets();}
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);root.addView(bar);
  Button back=new Button(this);back.setMinWidth(0);back.setMinimumWidth(0);back.setText("‹");back.setContentDescription("Wróć");bar.addView(back);back.setOnClickListener(v->finish());
  TextView title=label("Meteogram ICM",18);bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  zoom=new Button(this);zoom.setText("Powiększ");zoom.setEnabled(false);bar.addView(zoom);zoom.setOnClickListener(v->{enlarged=!enlarged;zoom.setText(enlarged?"Dopasuj":"Powiększ");resizePlot();});
  status=label(Store.place(this)+" • UM4_60",12);root.addView(status);
  refresh=new Button(this);refresh.setText("↻");refresh.setContentDescription("Odśwież prognozę");refresh.setMinWidth(0);refresh.setMinimumWidth(0);bar.addView(refresh);refresh.setOnClickListener(v->load(true));
  details=label("Dotknij wykresu, aby odczytać godzinę i wszystkie parametry.",11);root.addView(details);details.setOnClickListener(v->{if(plot!=null&&plot.selected!=Long.MIN_VALUE)plot.showDetails();});
  ScrollView vertical=new ScrollView(this);root.addView(vertical,new LinearLayout.LayoutParams(-1,0,1));
  horizontal=new HorizontalScrollView(this);horizontal.setFillViewport(true);vertical.addView(horizontal,new ScrollView.LayoutParams(-1,-2));
  charts=new LinearLayout(this);charts.setOrientation(1);horizontal.addView(charts,new HorizontalScrollView.LayoutParams(-2,-2));
  horizontal.addOnLayoutChangeListener((v,l,t,r,bt,ol,ot,or,ob)->{if(r-l!=or-ol)resizePlot();});
  load(false);
 }
 private TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xFF243247);t.setPadding(dp(4),dp(3),dp(4),dp(3));return t;}
 private void resizePlot(){if(plot==null)return;int w=horizontal.getWidth();if(w<=0)w=getResources().getDisplayMetrics().widthPixels-dp(16);int target=enlarged?Math.max(w*2,dp(720)):w;ViewGroup.LayoutParams lp=plot.getLayoutParams();int h=Math.round(target*Plot.HEIGHT/Plot.WIDTH);if(lp!=null&&(lp.width!=target||lp.height!=h)){lp.width=target;lp.height=h;plot.setLayoutParams(lp);}if(!enlarged)horizontal.scrollTo(0,0);}
 private void load(boolean network){
  int token=++generation;refresh.setEnabled(false);status.setText(Store.place(this)+" • odczyt prognozy…");
  io.execute(()->{
   try{
    IcmWeatherProvider provider=new IcmWeatherProvider(this);JSONObject data;
    boolean fallback=false;
    try{data=network?provider.forecast(lat,lon):provider.cachedForecast(lat,lon);}
    catch(Exception e){if(network){data=provider.cachedForecast(lat,lon);fallback=true;}else{data=provider.forecast(lat,lon);}}
    Model model=new Model(data.getJSONObject("data"));
    final boolean saved=fallback;final long run=getSharedPreferences("icm_cache",MODE_PRIVATE).getLong("run",0);
    runOnUiThread(()->{if(isDestroyed()||generation!=token)return;charts.removeAllViews();plot=new Plot(model);charts.addView(plot,new LinearLayout.LayoutParams(-1,Math.round(horizontal.getWidth()*Plot.HEIGHT/Plot.WIDTH)));resizePlot();refresh.setEnabled(true);zoom.setEnabled(true);
     String runLabel=run>0?" • przebieg "+DATE.format(Instant.ofEpochSecond(run).atZone(ZONE)):"";
     boolean expired=model.end<Instant.now().getEpochSecond();
     status.setText(Store.place(this)+" • UM4_60"+runLabel+(expired?" • prognoza nieaktualna":saved?" • zapisane dane":""));
     details.setText("Dotknij wykresu, aby odczytać godzinę i wszystkie parametry.");});
   }catch(Exception e){runOnUiThread(()->{if(isDestroyed()||generation!=token)return;refresh.setEnabled(true);status.setText("Brak meteogramu: "+(e.getMessage()==null?"brak danych":e.getMessage()));});}
  });
 }
 private static final class InsetsCompat {
  static void apply(View root,WindowInsets in,int p){android.graphics.Insets a=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(p+a.left,p+a.top,p+a.right,p+a.bottom);}
 }
 private static final class Series {
  final long first,step;final double[] values;
  Series(JSONObject d,String key,double scale)throws JSONException{
   JSONObject s=d.getJSONObject(key);first=s.getLong("first_timestamp");step=s.getLong("interval");JSONArray a=s.getJSONArray("data");
   if(step<=0||a.length()==0||a.length()>1000)throw new JSONException("Nieprawidłowa seria "+key);
   values=new double[a.length()];for(int i=0;i<values.length;i++){double v=a.optDouble(i,Double.NaN);values[i]=Double.isFinite(v)&&Math.abs(v)<1e7?v*scale:Double.NaN;}
  }
  long end(){return first+step*(values.length-1);}
  double at(long time){long i=Math.round((time-first)/(double)step);return time>=first&&time<=end()&&i>=0&&i<values.length?values[(int)i]:Double.NaN;}
 }
 private static final class Model {
  final Map<String,Series> series=new HashMap<>();final long start,end;final double altitude,altMin,altMax;
  Model(JSONObject d)throws JSONException{
   Series t=new Series(d,"airtmp_point",1);start=t.first;end=t.end();if(end<=start||end-start>8*86400)throw new JSONException("Nieprawidłowy zakres prognozy");series.put("airtmp_point",t);
   for(String k:new String[]{"airtmp_max","airtmp_min","grdtmp_max","grdtmp_min","dwptmp_point","wchill_point","pcpttl_aver","pcpttl_max","pcpttlprob_point","realhum_aver","slpres_point","wind10_sd_true_prev_point","wind_gust_max","wind10_dr_deg_true_prev_point","visibl_min","cldbse01","cldbse25","cldbse45","cldbse65","cldbse79","cldtop","cldvlow_aver","cldlow_aver","cldmed_aver","cldhigh_aver","cldtot_aver","fog_max","storm_max"}){
    double scale=k.equals("slpres_point")?.01:k.equals("visibl_min")?.001:k.startsWith("cld")&&k.endsWith("_aver")?8:1;
    try{series.put(k,new Series(d,k,scale));}catch(JSONException ignored){}
   }
   altitude=scalar(d,"orography");altMin=scalar(d,"orography_min");altMax=scalar(d,"orography_max");
  }
  static double scalar(JSONObject d,String key){try{double v=d.getJSONObject(key).getJSONArray("data").optDouble(0,Double.NaN);return Math.abs(v)<1e7?v:Double.NaN;}catch(Exception e){return Double.NaN;}}
  double value(String key,long t){Series s=series.get(key);return s==null?Double.NaN:s.at(t);}
  double min(double fallback,String... keys){double out=Double.POSITIVE_INFINITY;for(String k:keys){Series s=series.get(k);if(s!=null)for(double v:s.values)if(Double.isFinite(v))out=Math.min(out,v);}return Double.isFinite(out)?out:fallback;}
  double max(double fallback,String... keys){double out=Double.NEGATIVE_INFINITY;for(String k:keys){Series s=series.get(k);if(s!=null)for(double v:s.values)if(Double.isFinite(v))out=Math.max(out,v);}return Double.isFinite(out)?out:fallback;}
 }
 private final class Plot extends View {
  static final float WIDTH=600,HEIGHT=790,L=88,R=512;
  final Model m;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  final int blue=0xff252c91,black=0xff222222,orange=0xffed650b,red=0xffdc2525,green=0xff159318;
  final float[] tops={64,151,238,325,412,499,545,632},heights={76,76,76,76,76,35,76,76};
  final DateTimeFormatter dayFormat=DateTimeFormatter.ofPattern("EEE, dd.MM",new Locale("pl","PL")),hourFormat=DateTimeFormatter.ofPattern("HH"),minuteFormat=DateTimeFormatter.ofPattern("HH:mm");
  long selected=Long.MIN_VALUE;float downX,downY;
  Plot(Model model){super(IcmMeteogramActivity.this);m=model;setContentDescription("Meteogram ICM, dotknij wybranej godziny");}
  float x(long time){return L+(R-L)*(time-m.start)/(float)(m.end-m.start);}
  float y(double value,double min,double max,float top,float bottom){return bottom-(float)((value-min)/(max-min))*(bottom-top);}
  void text(Canvas c,String s,float x,float y,float size,int color,Paint.Align align){p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTextSize(size);p.setTextAlign(align);c.drawText(s,x,y,p);}
  String fmt(double v){return !Double.isFinite(v)?"—":String.format(Locale.US,Math.abs(v-Math.rint(v))<.005?"%.0f":"%.1f",v);}
  String precise(double v,int digits){return Double.isFinite(v)?String.format(Locale.US,"%."+digits+"f",v):"—";}
  void line(Canvas c,float x1,float y1,float x2,float y2,int color,float width){p.setStyle(Paint.Style.STROKE);p.setColor(color);p.setStrokeWidth(width);c.drawLine(x1,y1,x2,y2,p);p.setStyle(Paint.Style.FILL);}
  void fill(Canvas c,float l,float t,float r,float b,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawRect(l,t,r,b,p);}
  String offset(ZoneId zone,long t){String id=Instant.ofEpochSecond(t).atZone(zone).getOffset().getId();return "UTC"+(id.endsWith(":00")?id.substring(0,3).replace("+0","+").replace("-0","-"):id);}
  String sun(boolean rise){LocalDate d=Instant.ofEpochSecond(m.start).atZone(ZONE).toLocalDate();long a=d.atStartOfDay(ZONE).toEpochSecond(),b=d.plusDays(1).atStartOfDay(ZONE).toEpochSecond();boolean prev=IcmWeatherProvider.isDay(a,lat,lon);for(long t=a+60;t<b;t+=60){boolean now=IcmWeatherProvider.isDay(t,lat,lon);if(now!=prev&&now==rise)return minuteFormat.format(Instant.ofEpochSecond(t).atZone(ZONE));prev=now;}return "—";}
  void side(Canvas c,String name,String unit,float xx,float cy,int color,boolean right){c.save();c.rotate(right?90:-90,xx,cy);text(c,name,xx,cy-3,11,color,Paint.Align.CENTER);text(c,"("+unit+")",xx,cy+10,10,color,Paint.Align.CENTER);c.restore();}
  void background(Canvas c,float top,float bottom,int base){
   fill(c,L,top,R,bottom,base);
   for(long t=m.start;t<m.end;t+=3600){if(!IcmWeatherProvider.isDay(t+1800,lat,lon))fill(c,x(t),top,x(Math.min(m.end,t+3600)),bottom,0x24909090);}
  }
  void grid(Canvas c,float top,float bottom,int divisions){
   p.setPathEffect(new DashPathEffect(new float[]{1.5f,2},0));
   for(int i=1;i<divisions;i++){float yy=top+(bottom-top)*i/divisions;line(c,L,yy,R,yy,0xb0222222,.8f);}
   for(long t=m.start+3*3600;t<m.end;t+=3*3600)line(c,x(t),top,x(t),bottom,0xb0222222,.8f);
   p.setPathEffect(null);p.setColor(black);p.setStrokeWidth(1.1f);p.setStyle(Paint.Style.STROKE);c.drawRect(L,top,R,bottom,p);p.setStyle(Paint.Style.FILL);
  }
  void axis(Canvas c,float top,float bottom,double min,double max,int n,boolean right,double factor,int color,boolean decimals){for(int i=0;i<=n;i++){double value=max-(max-min)*i/n;String s=decimals?precise(value*factor,2):fmt(value*factor);text(c,s,right?R+5:L-5,top+(bottom-top)*i/n+3,10,color,right?Paint.Align.LEFT:Paint.Align.RIGHT);}}
  void curve(Canvas c,String key,double min,double max,float top,float bottom,int color,boolean dash){
   Series s=m.series.get(key);if(s==null)return;Path path=new Path();boolean previous=false;
   for(int i=0;i<s.values.length;i++){double v=s.values[i];if(!Double.isFinite(v)){previous=false;continue;}float xx=x(s.first+i*s.step),yy=y(v,min,max,top,bottom);if(previous)path.lineTo(xx,yy);else path.moveTo(xx,yy);previous=true;}
   p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);if(dash)p.setPathEffect(new DashPathEffect(new float[]{5,2},0));c.drawPath(path,p);p.setPathEffect(null);p.setStyle(Paint.Style.FILL);
  }
  void area(Canvas c,String key,double min,double max,float top,float bottom,int color,boolean pressure){
   Series s=m.series.get(key);if(s==null)return;
   for(int i=1;i<s.values.length;i++){double a=s.values[i-1],b=s.values[i];if(!Double.isFinite(a)||!Double.isFinite(b))continue;float x1=x(s.first+(i-1)*s.step),x2=x(s.first+i*s.step);Path path=new Path();path.moveTo(x1,bottom);path.lineTo(x1,y(a,min,max,top,bottom));path.lineTo(x2,y(b,min,max,top,bottom));path.lineTo(x2,bottom);path.close();p.setStyle(Paint.Style.FILL);
    if(pressure){float f=(float)Math.max(0,Math.min(1,((a+b)/2-990)/35));p.setColor(Color.HSVToColor(new float[]{165-115*f,.95f,.95f}));}else p.setColor(color);c.drawPath(path,p);
   }
  }
  void bars(Canvas c,String key,double min,double max,float top,float bottom,int color,float proportion){Series s=m.series.get(key);if(s==null)return;float half=Math.max(.65f,(R-L)*s.step/(float)(m.end-m.start)*proportion/2);for(int i=0;i<s.values.length;i++){double v=s.values[i];if(Double.isFinite(v)&&v>min){float xx=x(s.first+i*s.step);fill(c,xx-half,y(v,min,max,top,bottom),xx+half,bottom,color);}}}
  void dots(Canvas c,String key,double min,double max,float top,float bottom,int color,boolean heightScale){Series s=m.series.get(key);if(s==null)return;p.setColor(color);p.setStyle(Paint.Style.FILL);for(int i=0;i<s.values.length;i++){double v=s.values[i];if(!Double.isFinite(v)||v<0)continue;double z=heightScale?cloudScale(v):v;float xx=x(s.first+i*s.step),yy=y(z,min,max,top,bottom);c.drawCircle(xx,yy,2.1f,p);}}
  double cloudScale(double v){return interp(v,new double[]{0,.5,2,7,15});}
  double visScale(double v){return interp(v,new double[]{0,1,5,20,100});}
  double interp(double value,double[] ticks){if(value<=ticks[0])return 0;for(int i=1;i<ticks.length;i++)if(value<=ticks[i])return i-1+(value-ticks[i-1])/(ticks[i]-ticks[i-1]);return ticks.length-1;}
  void visCurve(Canvas c,float top,float bottom){Series s=m.series.get("visibl_min");if(s==null)return;boolean prev=false;float px=0,py=0;for(int i=0;i<s.values.length;i++){double v=s.values[i];if(!Double.isFinite(v)||v<0){prev=false;continue;}float xx=x(s.first+i*s.step),yy=y(visScale(v),0,4,top,bottom);if(prev)line(c,px,py,xx,yy,orange,1.8f);px=xx;py=yy;prev=true;}}
  void rangeMarks(Canvas c,float top,float bottom,double min,double max){Series s=m.series.get("airtmp_point");for(int i=0;i<s.values.length;i++){long t=s.first+i*s.step;double lo=m.value("airtmp_min",t),hi=m.value("airtmp_max",t);if(Double.isFinite(lo)&&Double.isFinite(hi))line(c,x(t),y(lo,min,max,top,bottom),x(t),y(hi,min,max,top,bottom),0xffbd4848,.8f);}}
  void arrows(Canvas c,float top,float bottom){Series s=m.series.get("wind10_dr_deg_true_prev_point");if(s==null)return;for(int i=0;i<s.values.length;i++){double v=s.values[i];if(!Double.isFinite(v))continue;float xx=x(s.first+i*s.step),yy=(top+bottom)/2;c.save();c.translate(xx,yy);c.rotate((float)v+180);line(c,0,4,0,-4,blue,1.1f);line(c,0,-4,-2.5f,-1,blue,1.1f);line(c,0,-4,2.5f,-1,blue,1.1f);c.restore();}}
  void noData(Canvas c,float top,float bottom,String... keys){for(String k:keys){Series s=m.series.get(k);if(s!=null)for(double v:s.values)if(Double.isFinite(v))return;}text(c,"brak danych", (L+R)/2,(top+bottom)/2,11,black,Paint.Align.CENTER);}
  void timeAxis(Canvas c,boolean bottom){float yy=bottom?727:59,dayY=bottom?742:45;ZoneId zone=bottom?ZoneOffset.UTC:ZONE;String zoneName=bottom?"UTC":offset(ZONE,m.start);
   for(long t=m.start;t<=m.end;t+=3*3600)text(c,hourFormat.format(Instant.ofEpochSecond(t).atZone(zone)),x(t),yy,10,black,Paint.Align.CENTER);
   LocalDate date=Instant.ofEpochSecond(m.start).atZone(zone).toLocalDate();
   while(true){long a=date.atStartOfDay(zone).toEpochSecond(),b=date.plusDays(1).atStartOfDay(zone).toEpochSecond();if(a>m.end)break;float l=x(Math.max(a,m.start)),r=x(Math.min(b,m.end));if(r>l){if(date.getDayOfYear()%2==0)fill(c,l,dayY-11,r,dayY+3,0xffeeeeee);if(r-l>42)text(c,dayFormat.format(date),(l+r)/2,dayY,11,black,Paint.Align.CENTER);}date=date.plusDays(1);}
   text(c,zoneName,R+15,yy,10,black,Paint.Align.LEFT);
  }
  @Override protected void onDraw(Canvas canvas){
   super.onDraw(canvas);canvas.drawColor(Color.WHITE);if(getWidth()<=0)return;Canvas c=canvas;c.save();float scale=getWidth()/WIDTH;c.scale(scale,scale);
   text(c,"wschód słońca: "+sun(true)+" "+offset(ZONE,m.start),L,14,11,blue,Paint.Align.LEFT);text(c,"zachód słońca: "+sun(false)+" "+offset(ZONE,m.start),L,27,11,blue,Paint.Align.LEFT);
   String place=Store.place(IcmMeteogramActivity.this);if(place.length()>24)place=place.substring(0,23)+"…";
   text(c,place+" ("+precise(lat,2)+", "+precise(lon,2)+")",R,14,11,blue,Paint.Align.RIGHT);
   text(c,"wysokość: "+fmt(m.altitude)+" m ("+fmt(m.altMin)+"–"+fmt(m.altMax)+") · UM4 60h",R,27,11,blue,Paint.Align.RIGHT);
   timeAxis(c,false);
   for(int i=0;i<8;i++){
    float top=tops[i],bottom=top+heights[i],cy=(top+bottom)/2;double min=0,max=1;int div=5;
    background(c,top,bottom,i==6?0xffa4d8ee:0xfff9f9f9);c.save();c.clipRect(L,top,R,bottom);
    switch(i){
     case 0:
      min=5*Math.floor(Math.min(0,m.min(0,"airtmp_min","airtmp_point","wchill_point","dwptmp_point"))/5);max=5*Math.ceil(Math.max(5,m.max(5,"airtmp_max","airtmp_point","wchill_point","dwptmp_point"))/5);div=(int)Math.min(8,(max-min)/5);
      if(min<0)fill(c,L,y(0,min,max,top,bottom),R,bottom,0xff8ad1e8);
      area(c,"wchill_point",min,max,top,bottom,0x664a9edb,false);rangeMarks(c,top,bottom,min,max);curve(c,"dwptmp_point",min,max,top,bottom,0xff8953b3,true);curve(c,"wchill_point",min,max,top,bottom,0xff1683d7,false);curve(c,"airtmp_point",min,max,top,bottom,red,false);break;
     case 1:
      max=Math.max(5,Math.ceil(m.max(5,"pcpttl_max","pcpttl_aver")));bars(c,"pcpttl_max",0,max,top,bottom,0xff9edb8e,.8f);bars(c,"pcpttl_aver",0,max,top,bottom,green,.48f);double humidityMin=Math.max(0,Math.min(90,10*Math.floor(m.min(0,"realhum_aver")/10)));curve(c,"realhum_aver",humidityMin,100,top,bottom,orange,false);break;
     case 2:max=100;curve(c,"pcpttlprob_point",0,100,top,bottom,green,false);break;
     case 3:min=5*Math.floor(m.min(1000,"slpres_point")/5);max=5*Math.ceil(m.max(1020,"slpres_point")/5);if(max<=min)max=min+5;div=(int)Math.min(6,(max-min)/5);area(c,"slpres_point",min,max,top,bottom,green,true);curve(c,"slpres_point",min,max,top,bottom,black,false);break;
     case 4:max=Math.max(10,2*Math.ceil(m.max(10,"wind10_sd_true_prev_point","wind_gust_max")/2));area(c,"wind10_sd_true_prev_point",0,max,top,bottom,0xff00aaf0,false);curve(c,"wind10_sd_true_prev_point",0,max,top,bottom,blue,false);curve(c,"wind_gust_max",0,max,top,bottom,red,true);break;
     case 5:arrows(c,top,bottom);div=1;break;
     case 6:
      String[] cloud={"cldbse01","cldbse25","cldbse45","cldbse65","cldbse79","cldtop"};int[] colors={0xffffffff,0xffdddddd,0xffaaaaaa,0xff666666,0xff111111,0xffbd241e};for(int j=0;j<cloud.length;j++)dots(c,cloud[j],0,4,top,bottom,colors[j],true);visCurve(c,top,bottom);div=4;break;
     case 7:max=8;div=4;area(c,"cldtot_aver",0,8,top,bottom,0xffb0b0b0,false);area(c,"cldhigh_aver",0,8,top,bottom,0x664b4b4b,false);area(c,"cldmed_aver",0,8,top,bottom,0x88484848,false);area(c,"cldlow_aver",0,8,top,bottom,0xaa353535,false);curve(c,"cldvlow_aver",0,8,top,bottom,0xffeeeeee,false);curve(c,"cldtot_aver",0,8,top,bottom,0xff333333,false);bars(c,"fog_max",0,1,top,bottom,0xffffae00,.4f);break;
    }
    c.restore();grid(c,top,bottom,Math.max(1,div));
    switch(i){
     case 0:axis(c,top,bottom,min,max,Math.max(1,div),false,1,black,false);axis(c,top,bottom,min,max,Math.max(1,div),true,1,black,false);side(c,"temperatura","°C",16,cy,blue,false);side(c,"temperatura","°C",584,cy,blue,true);break;
     case 1:axis(c,top,bottom,0,max,5,false,1,black,false);axis(c,top,bottom,Math.max(0,Math.min(90,10*Math.floor(m.min(0,"realhum_aver")/10))),100,5,true,1,orange,false);side(c,"opad","mm/h",16,cy,blue,false);side(c,"wilgotność wzgl.","%",584,cy,blue,true);noData(c,top,bottom,"pcpttl_aver","pcpttl_max","realhum_aver");break;
     case 2:axis(c,top,bottom,0,100,5,false,1,black,false);axis(c,top,bottom,0,100,5,true,1,black,false);side(c,"szansa opadu","%",16,cy,blue,false);side(c,"szansa opadu","%",584,cy,blue,true);noData(c,top,bottom,"pcpttlprob_point");break;
     case 3:axis(c,top,bottom,min,max,Math.max(1,div),false,1,black,false);axis(c,top,bottom,min,max,Math.max(1,div),true,.750061683,black,false);side(c,"ciśnienie","hPa",16,cy,blue,false);side(c,"ciśnienie","mmHg",584,cy,blue,true);noData(c,top,bottom,"slpres_point");break;
     case 4:axis(c,top,bottom,0,max,5,false,1,black,false);axis(c,top,bottom,0,max,5,true,3.6,black,false);side(c,"wiatr","m/s",16,cy,blue,false);side(c,"wiatr","km/h",584,cy,blue,true);noData(c,top,bottom,"wind10_sd_true_prev_point","wind_gust_max");break;
     case 5:for(float xx:new float[]{48,550}){text(c,"N",xx,cy-8,11,blue,Paint.Align.CENTER);text(c,"W E",xx,cy+3,11,blue,Paint.Align.CENTER);text(c,"S",xx,cy+14,11,blue,Paint.Align.CENTER);}noData(c,top,bottom,"wind10_dr_deg_true_prev_point");break;
     case 6:double[] h={0,.5,2,7,15},v={0,1,5,20,100};for(int j=0;j<5;j++){float yy=y(j,0,4,top,bottom)+3;text(c,precise(h[j],1),L-5,yy,10,black,Paint.Align.RIGHT);text(c,fmt(v[j]),R+5,yy,10,orange,Paint.Align.LEFT);}side(c,"rozciągł. chmur","km",16,cy,blue,false);side(c,"widzialność","km",584,cy,blue,true);noData(c,top,bottom,"cldtop","cldbse01","visibl_min");break;
     case 7:axis(c,top,bottom,0,8,4,false,1,black,false);axis(c,top,bottom,0,1,4,true,1,orange,true);side(c,"zachmurzenie","oktanty",16,cy,blue,false);side(c,"mgła","frakcja",584,cy,blue,true);noData(c,top,bottom,"cldtot_aver","fog_max");break;
    }
    if(selected>=m.start&&selected<=m.end)line(c,x(selected),top,x(selected),bottom,0xff244d90,1.3f);
   }
   timeAxis(c,true);text(c,"Źródło: ICM UW · wizualizacja FlipWeather · wschód/zachód obliczone",L,765,9,blue,Paint.Align.LEFT);c.restore();
  }
  void append(StringBuilder s,String key,String label,String unit,double factor){double v=m.value(key,selected);if(Double.isFinite(v))s.append(label).append(": ").append(fmt(v*factor)).append(" ").append(unit).append("\n");}
  void showDetails(){
   StringBuilder s=new StringBuilder();append(s,"airtmp_point","Temperatura powietrza","°C",1);append(s,"wchill_point","Temperatura odczuwalna","°C",1);append(s,"dwptmp_point","Punkt rosy","°C",1);append(s,"grdtmp_min","Temperatura gruntu min.","°C",1);append(s,"grdtmp_max","Temperatura gruntu maks.","°C",1);append(s,"pcpttl_aver","Opad średni","mm/h",1);append(s,"pcpttl_max","Opad maks.","mm/h",1);append(s,"pcpttlprob_point","Szansa opadu","%",1);append(s,"realhum_aver","Wilgotność","%",1);append(s,"slpres_point","Ciśnienie","hPa",1);append(s,"wind10_sd_true_prev_point","Wiatr","m/s",1);append(s,"wind_gust_max","Porywy","m/s",1);append(s,"wind10_dr_deg_true_prev_point","Kierunek wiatru (z)","°",1);append(s,"visibl_min","Widzialność","km",1);append(s,"cldtop","Wierzchołek chmur","km",1);append(s,"cldbse79","Podstawa >7,9 okt.","km",1);append(s,"cldbse65","Podstawa >6,5 okt.","km",1);append(s,"cldbse45","Podstawa >4,5 okt.","km",1);append(s,"cldbse25","Podstawa >2,5 okt.","km",1);append(s,"cldbse01","Podstawa >0,1 okt.","km",1);append(s,"cldtot_aver","Zachmurzenie","%",12.5);append(s,"fog_max","Mgła","%",100);
   new android.app.AlertDialog.Builder(IcmMeteogramActivity.this).setTitle(DATE.format(Instant.ofEpochSecond(selected).atZone(ZONE))).setMessage(s.length()==0?"Brak danych":s.toString()).setPositiveButton("OK",null).show();
  }
  @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();return true;}if(e.getAction()==MotionEvent.ACTION_UP){if(Math.abs(e.getX()-downX)<dp(12)&&Math.abs(e.getY()-downY)<dp(12)){float f=Math.max(0,Math.min(1,(e.getX()*WIDTH/getWidth()-L)/(R-L)));selected=Math.min(m.end,m.start+Math.round(f*(m.end-m.start)/3600)*3600L);details.setText(DATE.format(Instant.ofEpochSecond(selected).atZone(ZONE))+" · dotknij, aby zobaczyć szczegóły");invalidate();performClick();showDetails();}return true;}return true;}
  @Override public boolean performClick(){super.performClick();return true;}
 }
 @Override protected void onDestroy(){generation++;io.shutdownNow();super.onDestroy();}
}