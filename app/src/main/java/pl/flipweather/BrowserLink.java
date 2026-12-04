package pl.flipweather;
import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.widget.Toast;
import java.util.*;
final class BrowserLink {
 static void open(Activity a,String url){
  PackageManager pm=a.getPackageManager();
  Intent generic=new Intent(Intent.ACTION_VIEW,Uri.parse("https://example.com/")).addCategory(Intent.CATEGORY_BROWSABLE);
  Set<String> browsers=new LinkedHashSet<>();
  for(ResolveInfo ri:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER),0))if(ri.activityInfo!=null)browsers.add(ri.activityInfo.packageName);
  // Use public SDK APIs only: a generic web handler has no host restriction.
  for(ResolveInfo ri:pm.queryIntentActivities(generic,PackageManager.GET_RESOLVED_FILTER))if(ri.activityInfo!=null&&ri.filter!=null&&ri.filter.countDataAuthorities()==0)browsers.add(ri.activityInfo.packageName);
  ResolveInfo chosen=pm.resolveActivity(generic,PackageManager.MATCH_DEFAULT_ONLY);
  Intent target=new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE);
  try{
   if(chosen!=null&&chosen.activityInfo!=null&&browsers.contains(chosen.activityInfo.packageName)){a.startActivity(new Intent(target).setPackage(chosen.activityInfo.packageName));return;}
   ArrayList<Intent> available=new ArrayList<>();for(String pkg:browsers){Intent i=new Intent(target).setPackage(pkg);if(i.resolveActivity(pm)!=null)available.add(i);}
   if(available.size()==1){a.startActivity(available.get(0));return;}
   if(!available.isEmpty()){Intent chooser=Intent.createChooser(available.remove(0),"Otwórz w przeglądarce");chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS,available.toArray(new Intent[0]));a.startActivity(chooser);return;}
  }catch(ActivityNotFoundException ignored){}
  Toast.makeText(a,"Nie znaleziono przeglądarki internetowej",Toast.LENGTH_LONG).show();
 }
}