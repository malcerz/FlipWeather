package pl.flipweather;
import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
final class UpdatePermission{
 static void offer(Activity a){
  if(Build.VERSION.SDK_INT<33||!GitHubUpdate.enabled(a)||a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED||GitHubUpdate.prefs(a).getBoolean("permission_offered",false))return;
  GitHubUpdate.prefs(a).edit().putBoolean("permission_offered",true).apply();
  a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},72);
 }
}