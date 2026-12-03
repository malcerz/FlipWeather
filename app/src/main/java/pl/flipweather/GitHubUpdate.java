package pl.flipweather;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

final class GitHubUpdate {
 static final String REPO="https://github.com/malcerz/FlipWeather";
 private static final String API="https://api.github.com/repos/malcerz/FlipWeather/releases?per_page=30";
 private static final long LIMIT=100L*1024*1024;
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("github_update",Context.MODE_PRIVATE);}
 static boolean enabled(Context c){return prefs(c).getBoolean("enabled",true);}
 static String current(Context c){try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(Exception e){return "—";}}
 static long code(PackageInfo i){return Build.VERSION.SDK_INT>=28?i.getLongVersionCode():i.versionCode;}
 static final class Release{
  final ReleaseVersion version;final String url,digest,notes;final long size;
  Release(ReleaseVersion v,String u,String d,long s,String n){version=v;url=u;digest=d;size=s;notes=n;}
 }
 static synchronized Release check(Context c)throws Exception {
  ReleaseVersion current=ReleaseVersion.parse(current(c));if(current==null)throw new IOException("Nieprawidłowa wersja aplikacji");
  HttpURLConnection conn=open(new URL(API),"application/vnd.github+json");JSONArray list;
  try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>3000000)throw new IOException("Za duża odpowiedź GitHub");}
   list=new JSONArray(new String(out.toByteArray(),StandardCharsets.UTF_8));
  }finally{conn.disconnect();}
  Release best=null;
  for(int i=0;i<list.length();i++){
   JSONObject r=list.getJSONObject(i);if(r.optBoolean("draft")||r.isNull("published_at"))continue;
   ReleaseVersion v=ReleaseVersion.parse(r.optString("tag_name"));if(v==null||v.compareTo(current)<=0||(best!=null&&v.compareTo(best.version)<=0))continue;
   String tag=r.optString("tag_name"),name="FlipWeather-"+v+".apk",expected=REPO+"/releases/download/"+tag+"/"+name;
   JSONArray assets=r.optJSONArray("assets");if(assets==null)continue;
   for(int j=0;j<assets.length();j++){
    JSONObject a=assets.getJSONObject(j);long size=a.optLong("size");String url=a.optString("browser_download_url"),digest=a.optString("digest","");
    if(!name.equals(a.optString("name"))||!"uploaded".equals(a.optString("state"))||!expected.equals(url)||size<=0||size>LIMIT)continue;
    if(!digest.isEmpty()&&!digest.equals("null")&&!digest.matches("sha256:[0-9a-fA-F]{64}"))continue;
    best=new Release(v,url,digest.equals("null")?"":digest,size,r.optString("body",""));break;
   }
  }
  prefs(c).edit().putLong("last_check",System.currentTimeMillis()).putString("available",best==null?"":best.version.toString()).apply();return best;
 }
 private static boolean allowed(URL u){String h=u.getHost();return "https".equals(u.getProtocol())&&(u.getPort()==-1||u.getPort()==443)&&u.getUserInfo()==null&&("api.github.com".equals(h)||"github.com".equals(h)||"release-assets.githubusercontent.com".equals(h)||"objects.githubusercontent.com".equals(h)||"github-releases.githubusercontent.com".equals(h));}
 private static HttpURLConnection open(URL url,String accept)throws IOException{
  for(int i=0;i<6;i++){
   if(!allowed(url))throw new IOException("Niedozwolony adres aktualizacji");
   HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent","FlipWeather-Android");c.setRequestProperty("Accept",accept);
   int status=c.getResponseCode();
   if(status==301||status==302||status==303||status==307||status==308){String next=c.getHeaderField("Location");c.disconnect();if(next==null)throw new IOException("Brak przekierowania");url=new URL(url,next);continue;}
   if(status!=200){c.disconnect();throw new IOException("GitHub HTTP "+status);}return c;
  }throw new IOException("Za dużo przekierowań");
 }
 interface Progress{void update(int value);}
 static synchronized File download(Context c,Release r,Progress progress)throws Exception{
  File dir=new File(c.getCacheDir(),"updates");if(!dir.exists()&&!dir.mkdirs())throw new IOException("Brak miejsca na aktualizację");
  File dest=new File(dir,"FlipWeather-"+r.version+".apk"),temp=new File(dir,dest.getName()+".part");
  if(dest.exists())dest.delete();if(temp.exists())temp.delete();
  HttpURLConnection conn=open(new URL(r.url),"application/octet-stream");MessageDigest sha=MessageDigest.getInstance("SHA-256");long total=0;int last=-1;
  try{
   try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(temp)){
    byte[] buffer=new byte[32768];int n;while((n=in.read(buffer))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Anulowano");total+=n;if(total>r.size||total>LIMIT)throw new IOException("Nieprawidłowy rozmiar APK");out.write(buffer,0,n);sha.update(buffer,0,n);int value=(int)(100*total/r.size);if(value!=last){last=value;progress.update(value);}}
   }
   if(total!=r.size)throw new IOException("Niekompletny plik APK");
   if(!r.digest.isEmpty()&&!r.digest.equalsIgnoreCase("sha256:"+hex(sha.digest())))throw new IOException("Niezgodna suma SHA-256");
   if(!temp.renameTo(dest))throw new IOException("Nie można zapisać APK");
   verify(c,dest,r.version);return dest;
  }catch(Exception e){dest.delete();throw e;}finally{conn.disconnect();temp.delete();}
 }
 static void verify(Context c,File apk,ReleaseVersion expected)throws Exception{
  PackageManager pm=c.getPackageManager();int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
  PackageInfo archive=pm.getPackageArchiveInfo(apk.getAbsolutePath(),flags),installed=pm.getPackageInfo(c.getPackageName(),flags);
  if(archive==null||!c.getPackageName().equals(archive.packageName))throw new IOException("APK innej aplikacji");
  ReleaseVersion v=ReleaseVersion.parse(archive.versionName),current=ReleaseVersion.parse(installed.versionName);
  if(v==null||current==null||v.compareTo(expected)!=0||v.compareTo(current)<=0||code(archive)<=code(installed))throw new IOException("Nieprawidłowa lub starsza wersja APK");
  Set<String> a=certificates(archive),b=certificates(installed);if(a.isEmpty()||!a.equals(b))throw new IOException("Niezgodny podpis developerski");
 }
 private static Set<String> certificates(PackageInfo i)throws Exception{
  Signature[] certs=Build.VERSION.SDK_INT>=28?(i.signingInfo==null?null:i.signingInfo.getApkContentsSigners()):i.signatures;
  Set<String> out=new HashSet<>();if(certs!=null)for(Signature s:certs)out.add(hex(MessageDigest.getInstance("SHA-256").digest(s.toByteArray())));return out;
 }
 private static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(Locale.US,"%02x",v&255));return s.toString();}
}