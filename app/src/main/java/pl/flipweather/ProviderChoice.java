package pl.flipweather;
import android.app.*;
import android.content.*;
import android.text.InputType;
import android.widget.*;
final class ProviderChoice {
 static final String[] IDS={"open","icm","met","imgw"};
 static final String[] NAMES={"Open-Meteo","Meteo.pl / ICM UM4_60","MET Norway","IMGW-PIB / ALARO"};
 static String label(String id){for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return NAMES[i];return NAMES[0];}
 static void choose(Activity a,Runnable changed){
  String old=Store.provider(a);int selected=0;for(int i=0;i<IDS.length;i++)if(IDS[i].equals(old))selected=i;
  new AlertDialog.Builder(a).setTitle("Dostawca pogody").setSingleChoiceItems(NAMES,selected,(d,i)->{d.dismiss();String id=IDS[i];if(id.equals(old))return;
   Runnable apply=()->{Store.selectProvider(a,id);ClockWidget.updateAll(a);WeatherWorker.refresh(a);changed.run();};
   if("icm".equals(id)&&!Store.p(a).getBoolean("icm_consent",false)){new AlertDialog.Builder(a).setTitle("Meteo.pl – dostęp eksperymentalny").setMessage("Korzystaj po uzyskaniu odpowiedniej zgody ICM na wykorzystanie interfejsu.").setPositiveButton("Mam zgodę",(x,w)->{Store.p(a).edit().putBoolean("icm_consent",true).apply();apply.run();}).setNegativeButton("Anuluj",null).show();}
   else if("met".equals(id)&&!Store.p(a).getBoolean("met_consent",false)){new AlertDialog.Builder(a).setTitle("MET Norway").setMessage("Warunki: https://api.met.no/doc/TermsOfService. Współrzędne i adres IP trafiają do MET Norway. Prognoza jest pobierana podczas korzystania z aplikacji; widżet w tle używa zapisanego modelu. Dane CC BY 4.0, przetworzone przez FlipWeather.").setPositiveButton("Akceptuję",(x,w)->{Store.p(a).edit().putBoolean("met_consent",true).apply();apply.run();}).setNegativeButton("Anuluj",null).show();}
   else apply.run();
  }).setNegativeButton("Anuluj",null).show();
 }
 static void imgwToken(Activity a,Runnable changed){
  EditText field=new EditText(a);field.setSingleLine(true);field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);field.setText(Store.p(a).getString("imgw_token",""));field.setHint("Opcjonalny token IMGW");
  new AlertDialog.Builder(a).setTitle("Dostęp do IMGW ALARO").setMessage("Jeśli publiczny interfejs odrzuca zapytanie, wprowadź token uzyskany od IMGW. Pozostaw puste dla próby dostępu publicznego.").setView(field).setPositiveButton("Zapisz",(d,w)->{Store.p(a).edit().putString("imgw_token",field.getText().toString().trim()).apply();ExtraForecast.invalidate(a,"imgw");if("imgw".equals(Store.provider(a))){Store.selectProvider(a,"imgw");ClockWidget.updateAll(a);WeatherWorker.refresh(a);}changed.run();}).setNegativeButton("Anuluj",null).show();
 }
}