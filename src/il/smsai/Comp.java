package il.smsai;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class Comp {
    public static class ComposeActivity extends Activity {
        @Override
        protected void onCreate(Bundle b) {
            super.onCreate(b);
            finish();
        }
    }

    public static class RespondService extends Service {
        @Override
        public IBinder onBind(Intent i) { return null; }
    }

    public static class MmsReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent i) { }
    }

    public static class NotificationService extends NotificationListenerService {
        public static volatile NotificationService inst;

        @Override
        public void onListenerConnected() { inst = this; }

        @Override
        public void onListenerDisconnected() { inst = null; }

        @Override
        public void onNotificationPosted(StatusBarNotification sbn) { Quiet.check(this, sbn); }
    }

    public static class ReplyService extends Service {
        static final ExecutorService EX = Executors.newSingleThreadExecutor();
        final AtomicInteger pending = new AtomicInteger();

        @Override
        public IBinder onBind(Intent i) { return null; }

        @Override
        public int onStartCommand(Intent i, int flags, int startId) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("svc", "SMS AI", NotificationManager.IMPORTANCE_LOW));
            Notification n = new Notification.Builder(this, "svc").setContentTitle("SMS AI מכין תשובה").setSmallIcon(android.R.drawable.stat_notify_chat).build();
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            else startForeground(1, n);
            if (i == null) { stopSelf(); return START_NOT_STICKY; }
            final String from = i.getStringExtra("from");
            final String text = i.getStringExtra("text");
            pending.incrementAndGet();
            EX.execute(new Runnable() {
                public void run() {
                    try {
                        String r = Engine.handle(ReplyService.this, from, text);
                        if (r != null && !r.isEmpty()) {
                            Engine.sendSms(ReplyService.this, from, r);
                            int k = 0;
                            try { k = Integer.parseInt(Prefs.get(ReplyService.this, "count", "0")); } catch (Exception e) { }
                            Prefs.put(ReplyService.this, "count", String.valueOf(k + 1));
                            Prefs.log(ReplyService.this, "נשלחה תשובה ל-" + from);
                        }
                    } catch (Throwable e) {
                        Prefs.log(ReplyService.this, "שגיאה: " + e.getMessage());
                    } finally {
                        if (pending.decrementAndGet() == 0) {
                            stopForeground(true);
                            stopSelf();
                        }
                    }
                }
            });
            return START_NOT_STICKY;
        }
    }
}
