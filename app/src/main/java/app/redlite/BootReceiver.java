package app.redlite;
import android.content.*;import android.os.Build;
public final class BootReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())){android.content.SharedPreferences p=c.getSharedPreferences(MainActivity.PREF,0);if(p.getBoolean(MainActivity.BG,false)&&p.getBoolean(MainActivity.BOOT,false)){Intent s=new Intent(c,BackgroundService.class);if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s);else c.startService(s);}}}
}
