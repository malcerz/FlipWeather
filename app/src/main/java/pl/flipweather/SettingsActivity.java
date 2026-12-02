package pl.flipweather;
import android.Manifest;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;
public class SettingsActivity extends Activity {
 private final ExecutorService io=Executors.newSingleThreadExecutor();
 private EditText cityInput;private TextView status;private CancellationSignal gps;
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);
 ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(30),dp(20),dp(24));scroll.addView(root);setContentView(scroll);
 TextView title=new TextView(this);title.setText("Flip Weather");title.setTextSize(28);root.addView(title);
 text(root,"Zegar klapkowy i pogoda • 0.1.0");text(root,"Dodaj widżet Flip Weather z menu widżetów pulpitu. Przytrzymaj go, aby zmienić rozmiar. Dotknięcie widżetu otwiera te ustawienia.");
 text(root,"Wygląd zegara");RadioGroup themes=new RadioGroup(this);RadioButton dark=new RadioButton(this);dark.setId(View.generateViewId());dark.setText("Czarne klapki / białe cyfry");themes.addView(dark);RadioButton light=new RadioButton(this);light.setId(View.generateViewId());light.setText("Białe klapki / czarne cyfry");themes.addView(light);root.addView(themes);themes.check(Store.light(this)?light.getId():dark.getId());themes.setOnCheckedChangeListener((g,id)->{Store.p(this).edit().putBoolean("light",id==light.getId()).apply();ClockWidget.updateAll(this);});
 text(root,"Lokalizacja prognozy");cityInput=new EditText(this);cityInput.setSingleLine(true);cityInput.setHint("Nazwa miejscowości");cityInput.setText(Store.city(this));root.addView(cityInput);
 button(root,"Wyszukaj miejscowość",v->search());button(root,"Użyj bieżącej lokalizacji GPS",v->locate());button(root,"Odśwież pogodę",v->{WeatherWorker.refresh(this);status.setText("Zlecono odświeżenie prognozy.");});
 if(AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported())button(root,"Dodaj widżet na pulpit",v->AppWidgetManager.getInstance(this).requestPinAppWidget(new ComponentName(this,ClockWidget.class),null,null));
 status=text(root,"");text(root,"Dane pogodowe: Open-Meteo (open-meteo.com). Aktualizacja automatyczna co ok. 30 min, zależnie od systemu. Dane są prognozą modelu, nie odczytem termometru. Lokalizacja jest zapisywana lokalnie i przesyłana do dostawcy pogody w celu pobrania prognozy.");
 if(Build.VERSION.SDK_INT>=35){root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets a=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(dp(20)+a.left,dp(20)+a.top,dp(20)+a.right,dp(20)+a.bottom);return insets;});root.requestApplyInsets();}
 ClockWidget.updateAll(this);WeatherWorker.refresh(this);
 }
 private TextView text(LinearLayout root,String value){TextView t=new TextView(this);t.setText(value);t.setTextSize(16);t.setPadding(0,dp(12),0,dp(5));root.addView(t);return t;}
 private void button(LinearLayout root,String value,View.OnClickListener l){Button b=new Button(this);b.setText(value);b.setOnClickListener(l);root.addView(b);}
 private void search(){String query=cityInput.getText().toString().trim();if(query.length()<2){status.setText("Wpisz nazwę miejscowości.");return;}status.setText("Wyszukiwanie…");io.execute(()->{try{JSONArray a=OpenMeteo.cities(query).optJSONArray("results");if(a==null||a.length()==0){showStatus("Nie znaleziono miejscowości.");return;}ArrayList<String> labels=new ArrayList<>(),names=new ArrayList<>();ArrayList<Double> lats=new ArrayList<>(),lons=new ArrayList<>();for(int i=0;i<a.length();i++){JSONObject j=a.getJSONObject(i);String n=j.getString("name");names.add(n);labels.add(n+" • "+j.optString("admin1","")+" • "+j.optString("country",""));lats.add(j.getDouble("latitude"));lons.add(j.getDouble("longitude"));}runOnUiThread(()->{if(isFinishing()||isDestroyed())return;new AlertDialog.Builder(this).setTitle("Wybierz miejscowość").setItems(labels.toArray(new String[0]),(d,i)->save(names.get(i),lats.get(i),lons.get(i))).setNegativeButton("Anuluj",null).show();status.setText("");});}catch(Exception e){showStatus("Błąd wyszukiwania. Sprawdź internet.");}});}
 private void showStatus(String s){runOnUiThread(()->{if(!isDestroyed())status.setText(s);});}
 private void save(String name,double lat,double lon){Store.location(this,name,lat,lon);cityInput.setText(name);ClockWidget.updateAll(this);WeatherWorker.refresh(this);status.setText("Zapisano: "+name+". Pobieranie prognozy…");}
 private void locate(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},9);return;}
 LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);try{String provider=lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)?LocationManager.NETWORK_PROVIDER:LocationManager.GPS_PROVIDER;if(!lm.isProviderEnabled(provider)){status.setText("Włącz lokalizację w telefonie.");return;}status.setText("Ustalanie lokalizacji…");if(Build.VERSION.SDK_INT>=30){if(gps!=null)gps.cancel();gps=new CancellationSignal();lm.getCurrentLocation(provider,gps,getMainExecutor(),l->{if(l==null)status.setText("Nie ustalono lokalizacji. Wybierz miasto ręcznie.");else resolve(l);});}else{Location l=lm.getLastKnownLocation(provider);if(l==null||System.currentTimeMillis()-l.getTime()>15*60000L)status.setText("Brak aktualnej lokalizacji. Wybierz miasto ręcznie.");else resolve(l);}}catch(Exception e){status.setText("Nie udało się ustalić lokalizacji.");}}
 private void resolve(Location loc){io.execute(()->{String name="Moja lokalizacja";try{List<Address> a=new Geocoder(this,new Locale("pl","PL")).getFromLocation(loc.getLatitude(),loc.getLongitude(),1);if(a!=null&&!a.isEmpty()){Address x=a.get(0);if(x.getLocality()!=null)name=x.getLocality();else if(x.getSubAdminArea()!=null)name=x.getSubAdminArea();}}catch(Exception ignored){}final String n=name;runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())save(n,loc.getLatitude(),loc.getLongitude());});});}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==9){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED)locate();else status.setText("Brak zgody. Możesz wyszukać miasto ręcznie.");}}
 @Override protected void onDestroy(){if(gps!=null)gps.cancel();io.shutdownNow();super.onDestroy();}
}