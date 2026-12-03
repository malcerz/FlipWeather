package pl.flipweather;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import java.io.File;
import java.util.concurrent.*;
public class UpdateActivity extends Activity {
 private final ExecutorService io=Executors.newSingleThreadExecutor();
 private TextView status,notes;private Button check,install;private ProgressBar progress;
 private GitHubUpdate.Release release;private File apk;private boolean busy,permissionPending;
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(24),dp(20),dp(20));scroll.addView(root);setContentView(scroll);
  if(Build.VERSION.SDK_INT>=35){root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(dp(20)+a.left,dp(20)+a.top,dp(20)+a.right,dp(20)+a.bottom);return i;});root.requestApplyInsets();}
  TextView title=new TextView(this);title.setText("Aktualizacje FlipWeather");title.setTextSize(25);root.addView(title);
  TextView version=new TextView(this);version.setText("Zainstalowana wersja: "+GitHubUpdate.current(this));root.addView(version);
  Switch auto=new Switch(this);auto.setText("Automatycznie sprawdzaj aktualizacje");auto.setChecked(GitHubUpdate.enabled(this));root.addView(auto);
  auto.setOnCheckedChangeListener((v,on)->{UpdateWorker.enable(this,on);if(on)requestNotifications();});
  Button notification=new Button(this);notification.setText("Włącz powiadomienia o aktualizacjach");root.addView(notification);notification.setOnClickListener(v->requestNotifications());
  status=new TextView(this);status.setPadding(0,dp(16),0,dp(8));root.addView(status);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setVisibility(View.GONE);root.addView(progress,new LinearLayout.LayoutParams(-1,dp(12)));
  check=new Button(this);check.setText("Sprawdź aktualizacje");root.addView(check);check.setOnClickListener(v->check());
  install=new Button(this);install.setText("Pobierz i zainstaluj");install.setEnabled(false);root.addView(install);install.setOnClickListener(v->{if(apk!=null)install();else download();});
  notes=new TextView(this);notes.setPadding(0,dp(12),0,dp(8));root.addView(notes);
  Button page=new Button(this);page.setText("GitHub Releases");root.addView(page);page.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(GitHubUpdate.REPO+"/releases")));}catch(ActivityNotFoundException ignored){}});
  UpdateWorker.schedule(this);check();
 }
 private void requestNotifications(){
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},71);return;}
  if(!getSystemService(NotificationManager.class).areNotificationsEnabled()){Intent i=new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName());startActivity(i);}
  else if(release!=null&&GitHubUpdate.enabled(this)){GitHubUpdate.prefs(this).edit().remove("notified").apply();UpdateWorker.notifyAvailable(this,release);}
 }
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==71&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED&&release!=null&&GitHubUpdate.enabled(this))UpdateWorker.notifyAvailable(this,release);}
 private boolean alive(){return !isFinishing()&&!isDestroyed();}
 private void setBusy(boolean b){busy=b;check.setEnabled(!b);install.setEnabled(!b&&release!=null);progress.setVisibility(b?View.VISIBLE:View.GONE);}
 private void check(){
  if(busy)return;release=null;apk=null;notes.setText("");status.setText("Sprawdzanie GitHub Releases…");install.setText("Pobierz i zainstaluj");progress.setIndeterminate(true);setBusy(true);
  io.execute(()->{try{GitHubUpdate.Release r=GitHubUpdate.check(this);runOnUiThread(()->{if(!alive())return;release=r;setBusy(false);if(r==null){status.setText("Masz najnowszą wersję.");UpdateWorker.notifyAvailable(this,null);}else{status.setText("Dostępna wersja: "+r.version+" • "+String.format(java.util.Locale.getDefault(),"%.1f MB",r.size/1048576.0));notes.setText(r.notes);}});}catch(Exception e){runOnUiThread(()->{if(alive()){setBusy(false);status.setText("Błąd sprawdzania: "+e.getMessage());}});}});
 }
 private void download(){
  if(busy||release==null)return;GitHubUpdate.Release r=release;status.setText("Pobieranie i weryfikacja APK…");progress.setIndeterminate(false);progress.setProgress(0);setBusy(true);
  io.execute(()->{try{File file=GitHubUpdate.download(this,r,n->runOnUiThread(()->{if(alive())progress.setProgress(n);}));runOnUiThread(()->{if(!alive())return;apk=file;setBusy(false);status.setText("APK zweryfikowany. Potwierdź instalację.");install.setText("Zainstaluj aktualizację");install();});}catch(Exception e){runOnUiThread(()->{if(alive()){setBusy(false);status.setText("Aktualizacja przerwana: "+e.getMessage());}});}});
 }
 private void install(){
  if(apk==null||release==null||busy)return;
  if(!getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(this).setTitle("Zezwolenie na instalację").setMessage("Android wymaga zezwolenia aplikacji FlipWeather na instalowanie aktualizacji spoza sklepu. Włącz zezwolenie i wróć.").setPositiveButton("Ustawienia",(d,w)->{permissionPending=true;try{startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}catch(ActivityNotFoundException e){permissionPending=false;status.setText("Zezwól na instalowanie aplikacji w ustawieniach Androida.");}}).setNegativeButton("Anuluj",null).show();return;
  }
  try{GitHubUpdate.verify(this,apk,release.version);Uri uri=FileProvider.getUriForFile(this,getPackageName()+".updates",apk);Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(intent);getSystemService(NotificationManager.class).cancel(UpdateWorker.NOTICE);}
  catch(Exception e){status.setText("Nie można uruchomić instalatora: "+e.getMessage());}
 }
 @Override protected void onResume(){super.onResume();if(permissionPending){permissionPending=false;if(getPackageManager().canRequestPackageInstalls())install();}}
 @Override protected void onDestroy(){io.shutdownNow();super.onDestroy();}
}