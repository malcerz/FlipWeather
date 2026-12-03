package pl.flipweather;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
public class ShortcutActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);try{if("pl.flipweather.CLOCK".equals(getIntent().getAction()))startActivity(new Intent(AlarmClock.ACTION_SHOW_ALARMS));else startActivity(new Intent(Intent.ACTION_VIEW,ContentUris.withAppendedId(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build(),System.currentTimeMillis())));}catch(ActivityNotFoundException e){startActivity(new Intent(this,SettingsActivity.class));}finish();}
}