package app.dotwidgets;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Keeps the sensor widgets moving after a tap: until the next tap, the screen goes off, or the time is up. */
public class Live extends Service {
    private final Handler h = new Handler(Looper.getMainLooper());
    private Sense sense; private long until; private int frame; private Data base;
    private final BroadcastReceiver off = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { end(); } };
    private final Runnable step = new Runnable() { @Override public void run() {
        if (System.currentTimeMillis() > until) { end(); return; }
        if (frame % 50 == 0) base = Data.read(Live.this); else base.sense(Live.this);
        W.live(Live.this, base, frame % 3 == 0, frame % 6 == 0);
        if (frame % 50 == 20) Act.online(Live.this, false);
        frame++; h.postDelayed(this, 330);
    } };

    static PendingIntent toggle(Context c) { return PendingIntent.getForegroundService(c, 7, new Intent(c, Live.class).setAction("toggle"), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT); }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        // Android wants the notification at each start, also when the tap means stop
        if (!front()) { end(); return START_NOT_STICKY; }
        if (sense != null) { end(); return START_NOT_STICKY; }
        until = System.currentTimeMillis() + Store.p(this).getInt("liveMin", 5) * 60000L;
        sense = new Sense(this); sense.start(); Sense.live = true;
        registerReceiver(off, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        h.post(step);
        return START_NOT_STICKY;
    }

    private boolean front() {
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("live", "Live sensors", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "live").setSmallIcon(R.drawable.ic_note).setColor(Dot.HOT).setContentTitle("Sensor widgets are live").setOngoing(true)
            .addAction(new Notification.Action.Builder(null, "Stop", toggle(this)).build()).build();
        try {
            if (Build.VERSION.SDK_INT < 29) { startForeground(2, n); return true; }
            int other = Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0;
            if (Sense.mayLocate(this)) try { startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION); return true; } catch (RuntimeException e) { /* no location from here: the other sensors still run */ }
            startForeground(2, n, other);
            return true;
        } catch (RuntimeException e) { return false; }
    }

    private void end() { h.removeCallbacks(step); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (sense != null) { sense.stop(); sense = null; Sense.live = false; unregisterReceiver(off); W.refresh(this); }
        super.onDestroy();
    }
}
