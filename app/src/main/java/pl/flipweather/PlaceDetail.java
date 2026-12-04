package pl.flipweather;
import android.content.Context;
import android.location.*;
import java.util.*;
final class PlaceDetail {
 static String district(Context c,double lat,double lon){
  try{if(!Geocoder.isPresent())return "";List<Address> a=new Geocoder(c,new Locale("pl","PL")).getFromLocation(lat,lon,1);if(a==null||a.isEmpty())return "";Address x=a.get(0);String city=x.getLocality(),sub=x.getSubLocality();if(sub==null||sub.trim().isEmpty()||sub.equalsIgnoreCase(city)||sub.equalsIgnoreCase(Store.city(c)))return "";return sub.trim();}catch(Exception e){return "";}
 }
 static void resolve(Context c,double lat,double lon){
  String key=IcmWeatherProvider.locationKey(lat,lon);
  if(key.equals(Store.p(c).getString("district_key",""))&&System.currentTimeMillis()-Store.p(c).getLong("district_checked",0)<7*86400000L)return;
  String d=district(c,lat,lon);Store.saveDistrict(c,lat,lon,d);
 }
}