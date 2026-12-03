package pl.flipweather;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.work.*;
import java.util.concurrent.TimeUnit;
public class UpdateWorker extends Worker{
 static final int NOTICE=602;private static final String CHANNEL="app_updates";
 public UpdateWorker(Context c,WorkerParameters p){super(c,p);}
 private static Constraints network(){return new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();}
 static void schedule(Context c){if(GitHubUpdate.enabled(c))WorkManager.getInstance(c).enqueueUniquePeriodicWork("github-update-periodic",ExistingPeriodicWorkPolicy.KEEP,new PeriodicWorkRequest.Builder(UpdateWorker.class,12,TimeUnit.HOURS).setConstraints(network()).setInitialDelay(12,TimeUnit.HOURS).build());}
 static void kick(Context c){
  if(!GitHubUpdate.enabled(c))return;schedule(c);
  if(System.currentTimeMillis()-GitHubUpdate.prefs(c).getLong("last_check",0)>=6*60*60*1000L)WorkManager.getInstance(c).enqueueUniqueWork("github-update-now",ExistingWorkPolicy.KEEP,new OneTimeWorkRequest.Builder(UpdateWorker.class).setConstraints(network()).build());
 }
 static void enable(Context c,boolean on){
  GitHubUpdate.prefs(c).edit().putBoolean("enabled",on).apply();
  if(on){GitHubUpdate.prefs(c).edit().remove("last_check").apply();kick(c);}else{WorkManager wm=WorkManager.getInstance(c);wm.cancelUniqueWork("github-update-periodic");wm.cancelUniqueWork("github-update-now");c.getSystemService(NotificationManager.class).cancel(NOTICE);}
 }
 @Override public Result doWork(){
  Context c=getApplicationContext();if(!GitHubUpdate.enabled(c))return Result.success();
  try{GitHubUpdate.Release r=GitHubUpdate.check(c);if(!isStopped()&&GitHubUpdate.enabled(c))notifyAvailable(c,r);return Result.success();}catch(Exception e){return Result.success();}
 }
 static void notifyAvailable(Context c,GitHubUpdate.Release r){
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  if(r==null){nm.cancel(NOTICE);GitHubUpdate.prefs(c).edit().remove("notified").apply();return;}
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
  if(!nm.areNotificationsEnabled())return;
  nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Aktualizacje FlipWeather",NotificationManager.IMPORTANCE_DEFAULT));
  if(nm.getNotificationChannel(CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE)return;
  String version=r.version.toString();if(version.equals(GitHubUpdate.prefs(c).getString("notified","")))return;
  PendingIntent pi=PendingIntent.getActivity(c,NOTICE,new Intent(c,UpdateActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  nm.notify(NOTICE,new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_app).setContentTitle("FlipWeather "+version).setContentText("Dostępna aktualizacja. Dotknij, aby pobrać.").setContentIntent(pi).setAutoCancel(true).build());
  GitHubUpdate.prefs(c).edit().putString("notified",version).apply();
 }
}