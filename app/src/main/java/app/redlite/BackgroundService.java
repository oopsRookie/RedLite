package app.redlite;
import android.app.*;import android.content.*;import android.os.*;

/** Opt-in foreground-service shell. No polling or network traffic in this prototype. */
public final class BackgroundService extends Service {
    private static final String CHANNEL="redlite_background"; private static final int ID=2601;
    @Override public void onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(CHANNEL,"RedLite 后台运行",NotificationManager.IMPORTANCE_LOW);c.setDescription("RedLite 后台任务状态");((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
    @Override public int onStartCommand(Intent intent,int flags,int startId){Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);Notification n=b.setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("RedLite 后台运行已启用").setContentText("当前版本尚未执行后台同步任务").setOngoing(true).build();startForeground(ID,n);return START_STICKY;}
    @Override public void onDestroy(){stopForeground(true);super.onDestroy();}
    @Override public android.os.IBinder onBind(Intent i){return null;}
}
