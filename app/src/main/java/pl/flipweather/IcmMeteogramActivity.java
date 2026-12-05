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
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xFFF7F8FA);root.setPadding(dp(8),dp(8),dp(8),dp(8));setContentView(root);
  if(Build.VERSION.SDK_INT>=35){root.setOnApplyWindowInsetsListener((v,i)->{InsetsCompat.apply(root,i,dp(8));return i;});root.requestApplyInsets();}
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);root.addView(bar);
  Button back=new Button(this);back.setText("‹");back.setContentDescription("Wróć");bar.addView(back);back.setOnClickListener(v->finish());
  TextView title=label("Meteogram ICM",20);bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  zoom=new Button(this);zoom.setText("Powiększ");zoom.setEnabled(false);bar.addView(zoom);zoom.setOnClickListener(v->{enlarged=!enlarged;zoom.setText(enlarged?"Dopasuj":"Powiększ");resizePlot();});
  status=label(Store.place(this)+" • UM4_60",12);root.addView(status);
  refresh=new Button(this);refresh.setText("Odśwież prognozę");root.addView(refresh);refresh.setOnClickListener(v->load(true));
  details=label("Dotknij wykresu, aby odczytać wartości dla godziny.",12);root.addView(details);
  ScrollView vertical=new ScrollView(this);root.addView(vertical,new LinearLayout.LayoutParams(-1,0,1));
  horizontal=new HorizontalScrollView(this);horizontal.setFillViewport(true);vertical.addView(horizontal,new ScrollView.LayoutParams(-1,-2));
  charts=new LinearLayout(this);charts.setOrientation(1);horizontal.addView(charts,new HorizontalScrollView.LayoutParams(-2,-2));
  horizontal.addOnLayoutChangeListener((v,l,t,r,bt,ol,ot,or,ob)->{if(r-l!=or-ol)resizePlot();});
  load(false);
 }
 private TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xFF243247);t.setPadding(dp(4),dp(3),dp(4),dp(3));return t;}
 private void resizePlot(){if(plot==null)return;int w=horizontal.getWidth();if(w<=0)w=getResources().getDisplayMetrics().widthPixels-dp(16);int target=enlarged?Math.max(w*2,dp(720)):w;ViewGroup.LayoutParams lp=plot.getLayoutParams();if(lp!=null&&lp.width!=target){lp.width=target;plot.setLayoutParams(lp);}if(!enlarged)horizontal.scrollTo(0,0);}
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
    runOnUiThread(()->{if(isDestroyed()||generation!=token)return;charts.removeAllViews();plot=new Plot(model);charts.addView(plot,new LinearLayout.LayoutParams(-1,dp(48+model.panels.size()*130+30)));resizePlot();refresh.setEnabled(true);zoom.setEnabled(true);
     String runLabel=run>0?" • przebieg "+DATE.format(Instant.ofEpochSecond(run).atZone(ZONE)):"";
     boolean expired=model.end<Instant.now().getEpochSecond();
     status.setText(Store.place(this)+" • UM4_60"+runLabel+(expired?" • prognoza nieaktualna":saved?" • zapisane dane":""));
     details.setText("Dotknij wykresu, aby odczytać wartości dla godziny.");});
   }catch(Exception e){runOnUiThread(()->{if(isDestroyed()||generation!=token)return;refresh.setEnabled(true);status.setText("Brak meteogramu: "+(e.getMessage()==null?"brak danych":e.getMessage()));});}
  });
 }
 private static final class InsetsCompat {
  static void apply(View root,WindowInsets in,int p){android.graphics.Insets a=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(p+a.left,p+a.top,p+a.right,p+a.bottom);}
 }
 private static final class Series{
  final String label;final int color;final long first,step;final double[] values;final boolean bars;
  Series(JSONObject d,String key,String label,int color,boolean bars,double scale)throws JSONException{
   this.label=label;this.color=color;this.bars=bars;JSONObject s=d.getJSONObject(key);first=s.getLong("first_timestamp");step=s.getLong("interval");JSONArray a=s.getJSONArray("data");
   if(step<=0||a.length()==0||a.length()>1000)throw new JSONException("Nieprawidłowa seria "+key);
   values=new double[a.length()];for(int i=0;i<values.length;i++){double v=a.optDouble(i,Double.NaN);if(!Double.isFinite(v)||Math.abs(v)>=1e7)v=Double.NaN;if("slpres_point".equals(key)&&v>2000)v/=100;values[i]=v*scale;}
  }
  long end(){return first+step*(values.length-1);}
  double at(long time){long i=Math.round((time-first)/(double)step);return i>=0&&i<values.length?values[(int)i]:Double.NaN;}
  boolean valid(){for(double v:values)if(Double.isFinite(v))return true;return false;}
 }
 private static final class Panel{
  final String title,unit;final boolean zero,percent;final List<Series> series=new ArrayList<>();
  Panel(String t,String u,boolean z,boolean p){title=t;unit=u;zero=z;percent=p;}
 }
 private static final class Model{
  final List<Panel> panels=new ArrayList<>();final long start,end;
  Model(JSONObject d)throws JSONException{
   Series t=new Series(d,"airtmp_point","Powietrze",0xFFC63838,false,1);if(!t.valid()||t.end()<=t.first)throw new JSONException("Brak temperatury");start=t.first;end=t.end();
   Panel temp=panel("Temperatura","°C",false,false);temp.series.add(t);add(temp,d,"wchill_point","Odczuwalna",0xFF2976C2,false,1);
   add(panel("Opady","mm/h",true,false),d,"pcpttl_aver","Opad średni",0xFF17834A,true,1);
   add(panel("Prawdopodobieństwo opadów","%",true,true),d,"pcpttlprob_point","Prawdopodobieństwo",0xFF17834A,false,1);
   add(panel("Wilgotność względna","%",true,true),d,"realhum_aver","Wilgotność",0xFFB05A25,false,1);
   add(panel("Ciśnienie na poziomie morza","hPa",false,false),d,"slpres_point","Ciśnienie",0xFFA72B78,false,1);
   Panel wind=panel("Wiatr i porywy","km/h",true,false);add(wind,d,"wind10_sd_true_prev_point","Wiatr",0xFF227EC2,true,3.6);add(wind,d,"wind_gust_max","Porywy",0xFFD04B32,false,3.6);
   add(panel("Kierunek wiatru","°",true,false),d,"wind10_dr_deg_true_prev_point","Kierunek",0xFF38539B,true,1);
   add(panel("Widzialność","km",true,false),d,"visibl_min","Widzialność",0xFFC88316,false,.001);
   Panel clouds=panel("Zachmurzenie i mgła","%",true,true);add(clouds,d,"cldtot_aver","Zachmurzenie",0xFF606D80,true,100);add(clouds,d,"fog_max","Mgła",0xFFD39B24,false,100);
   panels.removeIf(p->p.series.isEmpty());
  }
  Panel panel(String t,String u,boolean z,boolean p){Panel a=new Panel(t,u,z,p);panels.add(a);return a;}
  void add(Panel p,JSONObject d,String key,String label,int color,boolean bars,double scale){try{Series s=new Series(d,key,label,color,bars,scale);if(s.valid())p.series.add(s);}catch(JSONException ignored){}}
 }
 private final class Plot extends View{
  final Model model;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);long selected=Long.MIN_VALUE;
  float downX,downY;
  Plot(Model m){super(IcmMeteogramActivity.this);model=m;setFocusable(true);setContentDescription("Meteogram: wykresy prognozy ICM");}
  private float left(){return dp(48);}private float right(){return getWidth()-dp(12);}
  private float x(long time){return left()+(right()-left())*(time-model.start)/(float)(model.end-model.start);}
  private void text(Canvas c,String s,float x,float y,int color,int size,Paint.Align align){p.setColor(color);p.setTextSize(dp(size));p.setTextAlign(align);c.drawText(s,x,y,p);}
  private String fmt(double n){return String.format(Locale.getDefault(),Math.abs(n-Math.round(n))<.05?"%.0f":"%.1f",n);}
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);c.drawColor(0xFFFFFFFF);if(right()<=left())return;
   long tickStep=(right()-left())/getResources().getDisplayMetrics().density>600?6*3600:12*3600;
   long tick=Math.floorDiv(model.start+tickStep-1,tickStep)*tickStep;
   text(c,"Czas lokalny (Polska)",left(),dp(14),0xFF46566C,11,Paint.Align.LEFT);
   for(long ts=tick;ts<=model.end;ts+=tickStep){ZonedDateTime z=Instant.ofEpochSecond(ts).atZone(ZONE);float xx=x(ts);if(xx>right()-dp(16))continue;text(c,z.format(DateTimeFormatter.ofPattern("dd.MM")),xx,dp(28),0xFF46566C,10,Paint.Align.CENTER);text(c,z.format(DateTimeFormatter.ofPattern("HH")),xx,dp(40),0xFF46566C,10,Paint.Align.CENTER);}
   int i=0;for(Panel panel:model.panels){float y=dp(48+i++*130),top=y+dp(22),bottom=y+dp(101);double min=panel.zero?0:Double.POSITIVE_INFINITY,max=panel.percent?100:Double.NEGATIVE_INFINITY;
    for(Series s:panel.series)for(double v:s.values)if(Double.isFinite(v)){min=Math.min(min,v);max=Math.max(max,v);}
    if(!Double.isFinite(min)||!Double.isFinite(max))continue;if(max-min<.01){max+=1;if(!panel.zero)min-=1;}if(!panel.zero){double margin=(max-min)*.1;min-=margin;max+=margin;}
    text(c,panel.title+" ("+panel.unit+")",left(),y+dp(15),0xFF243247,12,Paint.Align.LEFT);
    p.setColor(0xFFF1F4F7);c.drawRect(left(),top,right(),bottom,p);
    for(long ts=model.start;ts<model.end;ts+=3600){if(!IcmWeatherProvider.isDay(ts,lat,lon)){p.setColor(0xFFE1E7EF);c.drawRect(x(ts),top,x(Math.min(model.end,ts+3600)),bottom,p);}}
    p.setStrokeWidth(dp(1));p.setColor(0xFFCBD3DE);
    for(int k=0;k<3;k++){float yy=top+(bottom-top)*k/2;c.drawLine(left(),yy,right(),yy,p);text(c,fmt(max-(max-min)*k/2),left()-dp(4),yy+dp(4),0xFF56677D,10,Paint.Align.RIGHT);p.setColor(0xFFCBD3DE);}
    for(long ts=tick;ts<=model.end;ts+=tickStep)c.drawLine(x(ts),top,x(ts),bottom,p);
    c.save();c.clipRect(left(),top,right(),bottom);
    for(Series s:panel.series){p.setColor(s.color);p.setStrokeWidth(dp(1.7f));p.setStrokeCap(Paint.Cap.ROUND);float px=0,py=0;boolean prev=false;float half=Math.max(1,(right()-left())*s.step/(float)(model.end-model.start)*.32f);
     for(int k=0;k<s.values.length;k++){double v=s.values[k];if(!Double.isFinite(v)){prev=false;continue;}float xx=x(s.first+k*s.step),yy=bottom-(float)((v-min)/(max-min))*(bottom-top);if(s.bars)c.drawRect(xx-half,yy,xx+half,bottom,p);else{if(prev)c.drawLine(px,py,xx,yy,p);c.drawCircle(xx,yy,dp(1.5f),p);}px=xx;py=yy;prev=true;}
    }
    if(selected>=model.start&&selected<=model.end){p.setColor(0xFF17273D);p.setStrokeWidth(dp(1));c.drawLine(x(selected),top,x(selected),bottom,p);}
    c.restore();float legend=left();for(Series s:panel.series){p.setColor(s.color);c.drawRect(legend,y+dp(110),legend+dp(8),y+dp(117),p);text(c,s.label,legend+dp(12),y+dp(118),0xFF46566C,10,Paint.Align.LEFT);legend+=dp(12)+p.measureText(s.label)+dp(12);}
   }
   text(c,"Źródło: ICM UW • własna wizualizacja FlipWeather",left(),dp(48+model.panels.size()*130+13),0xFF46566C,10,Paint.Align.LEFT);
  }
  @Override public boolean onTouchEvent(android.view.MotionEvent e){
   if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();return true;}
   if(e.getAction()==MotionEvent.ACTION_UP){if(Math.abs(e.getX()-downX)<dp(12)&&Math.abs(e.getY()-downY)<dp(12)){float f=Math.max(0,Math.min(1,(e.getX()-left())/(right()-left())));selected=model.start+Math.round(f*(model.end-model.start)/3600)*3600L;selected=Math.min(selected,model.end);StringBuilder s=new StringBuilder(DATE.format(Instant.ofEpochSecond(selected).atZone(ZONE)));int index=(int)((e.getY()-dp(48))/dp(130));if(index>=0&&index<model.panels.size()){Panel panel=model.panels.get(index);for(Series a:panel.series){double v=a.at(selected);if(Double.isFinite(v))s.append(" • ").append(a.label).append(": ").append(fmt(v)).append(" ").append(panel.unit);}}details.setText(s.toString());invalidate();performClick();}return true;}return true;
  }
  @Override public boolean performClick(){super.performClick();return true;}
 }
 @Override protected void onDestroy(){generation++;io.shutdownNow();super.onDestroy();}
}