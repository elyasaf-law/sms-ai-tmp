package il.smsai;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import java.util.LinkedHashMap;
import java.util.Map;

public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        boolean deliver = Telephony.Sms.Intents.SMS_DELIVER_ACTION.equals(i.getAction());
        if (!deliver && Engine.isDefault(c)) return;
        SmsMessage[] ms = Telephony.Sms.Intents.getMessagesFromIntent(i);
        if (ms == null) return;
        Map<String, StringBuilder> map = new LinkedHashMap<>();
        for (SmsMessage m : ms) {
            String a = m.getOriginatingAddress();
            if (a == null) continue;
            StringBuilder sb = map.get(a);
            if (sb == null) { sb = new StringBuilder(); map.put(a, sb); }
            sb.append(m.getMessageBody());
        }
        boolean enabled = Prefs.flag(c, "enabled", true);
        String pre = Prefs.get(c, "prefix", "").trim();
        for (Map.Entry<String, StringBuilder> e : map.entrySet()) {
            String from = e.getKey();
            String body = e.getValue().toString();
            boolean ok = Prefs.allowed(c, from);
            boolean hide = ok && enabled && Prefs.flag(c, "quiet", false) && !pre.isEmpty() && body.trim().startsWith(pre);
            if (hide) { if (!deliver) Quiet.mark(c, from, body); }
            else if (deliver) store(c, from, body);
            if (!enabled) continue;
            Prefs.log(c, "התקבלה הודעה מ-" + from + (ok ? "" : " (לא ברשימת המורשים)"));
            if (!ok) continue;
            Intent s = new Intent(c, Comp.ReplyService.class);
            s.putExtra("from", from);
            s.putExtra("text", body);
            try { c.startForegroundService(s); } catch (Exception x) { Prefs.log(c, "שגיאת הפעלה: " + x.getMessage()); }
        }
    }

    void store(Context c, String from, String body) {
        try {
            ContentValues v = new ContentValues();
            v.put(Telephony.Sms.ADDRESS, from);
            v.put(Telephony.Sms.BODY, body);
            v.put(Telephony.Sms.DATE, System.currentTimeMillis());
            v.put(Telephony.Sms.READ, 0);
            c.getContentResolver().insert(Telephony.Sms.Inbox.CONTENT_URI, v);
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("in", "SMS", NotificationManager.IMPORTANCE_HIGH));
            PendingIntent pi = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            nm.notify(from.hashCode(), new android.app.Notification.Builder(c, "in").setContentTitle(from).setContentText(body)
                .setSmallIcon(android.R.drawable.sym_action_chat).setAutoCancel(true).setContentIntent(pi).build());
        } catch (Exception e) {
            Prefs.log(c, "שגיאת שמירה: " + e.getMessage());
        }
    }
}
