package app.dotwidgets;

import android.Manifest;
import android.app.ActivityManager;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.CalendarContract;
import android.text.format.DateFormat;
import java.util.ArrayList;
import java.util.List;

/** One reading of everything that the cards draw. */
final class Data {
    static final class Event { long id, begin, end; String title; }

    int pct = -1, tempC10, mv, water, goal, sessions, focusMin;
    boolean charging, full, h24, music, calendarOk;
    /** Charger volts (offered), current in mA (0: unknown), capacities in mAh, share of the design capacity left; -1: unknown. */
    int inMv = -1, ma, design = -1, nowMah = -1, healthPct = -1, thermal; boolean plugged, placesOn;
    long swapUsed, swapAll;
    int health; boolean sdOk, hasT, hasH, hasLux, hasCompass, weatherOn, mayLocate, live;
    long sdUsed, sdAll;
    Sense.Last s = new Sense.Last();
    long toFullMs = -1, focusEnd, now, diskUsed, diskAll, ramUsed, ramAll;
    List<int[]> log = new ArrayList<>();
    List<Event> events = new ArrayList<>();
    List<Store.Task> tasks = new ArrayList<>();
    String note = "", owner = ""; android.graphics.Bitmap face; Look look = Look.CLASSIC; boolean frame;

    /** What the person chose for the look of the widgets, and the owner if the list shows one. */
    void style(Context c) { look = Look.of(c); boolean on = Owner.shown(c); owner = on ? Owner.name(c) : ""; face = on ? Owner.face(c) : null; }
    boolean owned() { return face != null || !owner.isEmpty(); }

    static Data read(Context any) {
        Context c = any.getApplicationContext();
        Data d = new Data();
        d.now = System.currentTimeMillis();
        d.h24 = DateFormat.is24HourFormat(c);
        Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b != null) {
            int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (level >= 0 && scale > 0) d.pct = Math.round(level * 100f / scale);
            int st = b.getIntExtra(BatteryManager.EXTRA_STATUS, 0);
            d.full = st == BatteryManager.BATTERY_STATUS_FULL;
            d.charging = st == BatteryManager.BATTERY_STATUS_CHARGING;
            d.tempC10 = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
            d.power(c, b);
            d.health = b.getIntExtra(BatteryManager.EXTRA_HEALTH, 0);
            d.mv = b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        }
        if (d.charging && Build.VERSION.SDK_INT >= 28) d.toFullMs = c.getSystemService(BatteryManager.class).computeChargeTimeRemaining();
        d.log = Store.log(c, d.pct);
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        d.diskAll = fs.getTotalBytes(); d.diskUsed = d.diskAll - fs.getAvailableBytes();
        try { // the size on the box, as the phone's own settings show it
            android.app.usage.StorageStatsManager sm = c.getSystemService(android.app.usage.StorageStatsManager.class);
            long all = sm.getTotalBytes(android.os.storage.StorageManager.UUID_DEFAULT), free = sm.getFreeBytes(android.os.storage.StorageManager.UUID_DEFAULT);
            if (all > 0 && free <= all) { d.diskAll = all; d.diskUsed = all - free; }
        } catch (java.io.IOException | RuntimeException ignored) { }
        for (java.io.File f : c.getExternalFilesDirs(null)) try {
            if (f == null || !Environment.isExternalStorageRemovable(f)) continue;
            StatFs q = new StatFs(f.getPath()); d.sdOk = true; d.sdAll = q.getTotalBytes(); d.sdUsed = d.sdAll - q.getAvailableBytes(); break;
        } catch (IllegalArgumentException ignored) { /* just taken out */ }
        d.hasT = Sense.has(c, android.hardware.Sensor.TYPE_AMBIENT_TEMPERATURE); d.hasH = Sense.has(c, android.hardware.Sensor.TYPE_RELATIVE_HUMIDITY);
        d.hasLux = Sense.has(c, android.hardware.Sensor.TYPE_LIGHT); d.hasCompass = Sense.hasCompass(c);
        d.sense(c);
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        c.getSystemService(ActivityManager.class).getMemoryInfo(m);
        d.ramAll = Build.VERSION.SDK_INT >= 34 && m.advertisedMem > 0 ? m.advertisedMem : m.totalMem;
        try { long[] w = swap(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("/proc/meminfo")))); d.swapAll = w[0]; d.swapUsed = w[1]; } catch (java.io.IOException | RuntimeException ignored) { }
        if (Build.VERSION.SDK_INT >= 29) d.thermal = c.getSystemService(android.os.PowerManager.class).getCurrentThermalStatus();
        d.ramUsed = m.totalMem - m.availMem;
        d.music = c.getSystemService(AudioManager.class).isMusicActive();
        d.water = Store.today(c, "water"); d.goal = Store.goal(c); d.sessions = Store.today(c, "sessions");
        d.focusMin = Store.focusMin(c); d.focusEnd = Store.focusEnd(c);
        d.style(c); d.tasks = Store.tasks(c); d.note = Store.p(c).getString("note", "");
        d.calendarOk = c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
        if (d.calendarOk) d.readEvents(c);
        return d;
    }

    /** Only what the sensors change: cheap enough for each frame. */
    void sense(Context c) { now = System.currentTimeMillis(); s = Sense.load(c); live = Sense.live; weatherOn = Online.weatherOn(c); placesOn = Online.placesOn(c); mayLocate = Sense.mayLocate(c); }

    private void power(Context c, Intent b) {
        BatteryManager m = c.getSystemService(BatteryManager.class);
        plugged = b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) > 0 || charging;
        int in = b.getIntExtra("max_charging_voltage", 0); // microvolts; not every phone tells
        inMv = in > 0 ? in >= 100000 ? in / 1000 : in : -1;
        ma = milli(m.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW));
        if (ma != 0) ma = Math.abs(ma) * (charging || full ? 1 : -1); // phones do not agree on the sign
        long q = m.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
        nowMah = q > 0 ? (int) (q > 100000 ? q / 1000 : q) : -1;
        try {
            Class<?> k = Class.forName("com.android.internal.os.PowerProfile");
            double v = (Double) k.getMethod("getBatteryCapacity").invoke(k.getConstructor(Context.class).newInstance(c));
            if (v > 1000) design = (int) Math.round(v); // 1000 is Android's filler value
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) { }
        capacity();
    }

    /** What a full charge holds, from the charge at this level, against the design. */
    void capacity() {
        if (nowMah <= 0 || pct < 20) return;
        int whole = Math.round(nowMah * 100f / pct);
        if (design > 0) { int h = Math.round(whole * 100f / design); if (h >= 40 && h <= 130) healthPct = Math.min(100, h); } else design = whole;
    }

    /** Microamps on most phones, milliamps on some. */
    static int milli(long v) { return v == Long.MIN_VALUE || v == Integer.MIN_VALUE ? 0 : (int) (Math.abs(v) < 10000 ? v : v / 1000); }

    /** All and used bytes of the extended memory out of /proc/meminfo. */
    static long[] swap(String s) {
        long all = 0, free = 0;
        for (String l : s.split("\n")) { String[] w = l.trim().split("\\s+"); if (w.length > 1) { if (w[0].equals("SwapTotal:")) all = Long.parseLong(w[1]) * 1024; if (w[0].equals("SwapFree:")) free = Long.parseLong(w[1]) * 1024; } }
        return new long[]{all, all - free};
    }

    private void readEvents(Context c) {
        Uri.Builder u = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(u, now); ContentUris.appendId(u, now + 7 * 86400000L);
        String[] cols = {CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END, CalendarContract.Instances.TITLE};
        try (Cursor q = c.getContentResolver().query(u.build(), cols, "visible=1 AND allDay=0", null, "begin ASC")) {
            while (q != null && q.moveToNext() && events.size() < 3) {
                Event e = new Event();
                e.id = q.getLong(0); e.begin = q.getLong(1); e.end = q.getLong(2);
                e.title = q.getString(3) == null || q.getString(3).trim().isEmpty() ? "Untitled" : q.getString(3).trim().replace('\n', ' ');
                if (e.end > now) events.add(e);
            }
        } catch (RuntimeException ignored) { /* a phone without a calendar */ }
    }

    boolean focusing() { return focusEnd > now; }

    /** Percent an hour since the last change of direction, or 0 while there is too little to tell. */
    float rate() {
        int n = log.size();
        if (n < 2) return 0;
        int i = n - 1, dir = 0;
        while (i > 0) {
            int s = Integer.signum(log.get(i)[1] - log.get(i - 1)[1]);
            if (s != 0 && dir != 0 && s != dir) break;
            if (s != 0) dir = s;
            i--;
            if (log.get(n - 1)[0] - log.get(i)[0] > 180) break;
        }
        int dt = log.get(n - 1)[0] - log.get(i)[0];
        return dt < 20 ? 0 : (log.get(n - 1)[1] - log.get(i)[1]) * 60f / dt;
    }
}
