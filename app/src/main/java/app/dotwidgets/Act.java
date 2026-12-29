package app.dotwidgets;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

/** Everything that a tap or an alarm does. */
public class Act extends BroadcastReceiver {
    private static final int[] LENGTHS = {15, 25, 45, 60};

    static PendingIntent send(Context c, String what, int arg) {
        Intent i = new Intent(c, Act.class).setAction(what).setData(Uri.parse("dot://" + what + "/" + arg)).putExtra("arg", arg).addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @Override public void onReceive(Context c, Intent i) {
        int arg = i.getIntExtra("arg", 0);
        switch (String.valueOf(i.getAction())) {
            case "task" -> Store.toggle(c, arg);
            case "water" -> Store.add(c, "water", arg);
            case "length" -> {
                int k = 0;
                while (k < LENGTHS.length && LENGTHS[k] <= Store.focusMin(c)) k++;
                Store.p(c).edit().putInt("focusMin", LENGTHS[k % LENGTHS.length]).apply();
            }
            case "focus" -> {
                if (arg == 1) { Store.p(c).edit().putLong("focusEnd", System.currentTimeMillis() + Store.focusMin(c) * 60000L).apply(); resume(c); }
                else { Store.p(c).edit().putLong("focusEnd", 0).apply(); c.getSystemService(AlarmManager.class).cancel(send(c, "over", 0)); }
            }
            case "media" -> {
                AudioManager a = c.getSystemService(AudioManager.class);
                a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, arg)); a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, arg));
                PendingResult r = goAsync(); // the player needs a moment before its state can be read
                new Handler(Looper.getMainLooper()).postDelayed(() -> { W.refresh(c); if (r != null) r.finish(); }, 700);
                return;
            }
            case "weather" -> { PendingResult r = goAsync(); new Thread(() -> { Online.run(c, true); W.refresh(c); if (r != null) r.finish(); }).start(); return; }
            default -> resume(c); // "tick" and "over"
        }
        W.refresh(c);
        if ("tick".equals(i.getAction()) && Online.due(c)) { PendingResult r = goAsync(); new Thread(() -> { if (Online.run(c, false)) W.refresh(c); if (r != null) r.finish(); }).start(); }
    }

    /** Gets the weather and the name of the place in the background, if they are due. */
    static void online(Context c, boolean now) { if (now || Online.due(c)) new Thread(() -> { if (Online.run(c, now)) W.refresh(c); }).start(); }

    /** Ends a focus session that is over, or sets its alarm (again after a restart of the phone). */
    static void resume(Context c) {
        long end = Store.focusEnd(c);
        if (end == 0) return;
        if (end <= System.currentTimeMillis()) {
            Store.p(c).edit().putLong("focusEnd", 0).apply();
            Store.add(c, "sessions", 1);
            NotificationManager n = c.getSystemService(NotificationManager.class);
            n.createNotificationChannel(new NotificationChannel("focus", "Focus timer", NotificationManager.IMPORTANCE_HIGH));
            n.notify(1, new Notification.Builder(c, "focus").setSmallIcon(R.drawable.ic_note).setColor(Dot.HOT).setContentTitle("Focus session done")
                .setContentText("Time for a break.").setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 99, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE)).build());
            return;
        }
        AlarmManager a = c.getSystemService(AlarmManager.class);
        if (Build.VERSION.SDK_INT < 31 || a.canScheduleExactAlarms()) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, send(c, "over", 0));
        else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, send(c, "over", 0));
    }
}
