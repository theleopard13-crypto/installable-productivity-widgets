package app.dotwidgets;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.CalendarContract;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.util.List;

/** Builds the widgets. The nested classes, in the order of Cards, are what the launcher lists. */
public abstract class W extends AppWidgetProvider {
    public static class Battery extends W { } public static class Trend extends W { } public static class Device extends W { }
    public static class Focus extends W { } public static class Tasks extends W { } public static class Water extends W { }
    public static class Next extends W { } public static class Month extends W { } public static class Year extends W { }
    public static class Media extends W { } public static class Clock extends W { } public static class Note extends W { }
    public static class Ram extends W { } public static class Internal extends W { } public static class Sd extends W { } public static class Volts extends W { } public static class Temp extends W { }
    public static class Sun extends W { } public static class Humid extends W { } public static class Place extends W { } public static class Speed extends W { } public static class Compass extends W { }
    public static class Power extends W { } public static class Disks extends W { } public static class Rams extends W { }
    public static class Where extends W { } public static class Weather extends W { } public static class Time extends W { }
    public static class All extends W { }
    static final Class<?>[] KINDS = {Battery.class, Trend.class, Device.class, Focus.class, Tasks.class, Water.class, Next.class, Month.class, Year.class, Media.class, Clock.class, Note.class,
        Ram.class, Internal.class, Sd.class, Volts.class, Temp.class, Sun.class, Humid.class, Place.class, Speed.class, Compass.class,
        Power.class, Disks.class, Rams.class, Where.class, Weather.class, Time.class, All.class};
    /** From the top of a line of the monospace font to the top of its digits, in type sizes, as on this phone. */
    private static final float CAP = cap();
    /** The width of a character of the ticking clocks at this type size: at small sizes phones round it. */
    private static float advance(float px) { android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG); p.setTypeface(android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD)); p.setTextSize(px); return p.measureText("00:00:00") / 8; }
    private static float cap() { android.graphics.Paint p = new android.graphics.Paint(); p.setTypeface(android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD)); p.setTextSize(1000); android.graphics.Rect r = new android.graphics.Rect(); p.getTextBounds("0", 0, 1, r); return (r.top - p.getFontMetrics().ascent) / 1000; }
    private static final long EVERY = 5 * 60000;
    private static final int[] ZONES = {R.id.z0, R.id.z1, R.id.z2, R.id.z3};

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { tick(c); Act.resume(c); refresh(c); }
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) { refresh(c); }
    @Override public void onDisabled(Context c) { if (!any(c)) c.getSystemService(AlarmManager.class).cancel(Act.send(c, "tick", 0)); }

    static int[] ids(Context c, int kind) { return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, KINDS[kind])); }
    static boolean any(Context c) { for (int k = 0; k < Cards.COUNT; k++) if (ids(c, k).length > 0) return true; return false; }

    /** Does not wake the phone: a refresh that is due while it sleeps runs as soon as it wakes. */
    static void tick(Context c) {
        c.getSystemService(AlarmManager.class).setInexactRepeating(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + EVERY, EVERY, Act.send(c, "tick", 0));
    }

    static void refresh(Context c) {
        if (!any(c)) return;
        Data d = Data.read(c);
        for (int k = 0; k < Cards.COUNT; k++) put(c, k, d);
    }

    /** The sensor widgets only: the compass at each frame, the others about once a second. */
    static void live(Context c, Data d, boolean all, boolean big) {
        if (big) put(c, Cards.ALL, d);
        for (int k = Cards.TEMP; k <= Cards.WEATHER; k++) if (all && (k <= Cards.COMPASS || k >= Cards.WHERE) || k == Cards.COMPASS) put(c, k, d); }

    private static void put(Context c, int k, Data d) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : ids(c, k)) {
            Bundle o = m.getAppWidgetOptions(id);
            int w0 = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), w1 = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH);
            int h0 = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT), h1 = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            if (w0 <= 0 || h0 <= 0) w0 = w1 = h0 = h1 = 170;
            RemoteViews up = build(c, k, d, w0, Math.max(h0, h1), .9f);
            m.updateAppWidget(id, w0 >= w1 && h0 >= h1 ? up : new RemoteViews(build(c, k, d, Math.max(w0, w1), h0, .45f), up));
        }
    }

    /** One widget for a cell of w x h dp. */
    static RemoteViews build(Context c, int kind, Data d, int w, int h) { return build(c, kind, d, w, h, .9f); }

    private static final int[] SUBJECT = {R.id.a0, R.id.a1, R.id.a2, R.id.a3, R.id.a4, R.id.a5};

    /** All six main subjects in one list. share: how much of a screen of pixels its picture may take; Android refuses more than 1.5 for both ways up. */
    private static RemoteViews all(Context c, Data d, int w, int h, float share) {
        android.util.DisplayMetrics m = c.getResources().getDisplayMetrics();
        float W = w * m.density, H = h * m.density, q = (float) Math.min(1, Math.sqrt((double) share * m.widthPixels * m.heightPixels / (W * H))), u = Math.min(W, H) / Sheet.SIDE;
        Sheet.Plan a = Sheet.Plan.of(W, H, d.owned());
        RemoteViews v = new RemoteViews(c.getPackageName(), a.cols.length == 1 ? R.layout.w_all1 : a.cols.length == 2 ? R.layout.w_all2 : R.layout.w_all3); ground(v, d.look);
        v.setImageViewBitmap(R.id.img, Cards.paint(Cards.ALL, d, Math.round(W * q), Math.round(H * q), false, false));
        int px = Math.round(Sheet.PADX * u); v.setViewPadding(R.id.zones, px, Math.round(a.top * u), px, Math.round(Sheet.PADY * u));
        if (d.owned()) { v.setContentDescription(R.id.img, "Owner " + d.owner); v.setOnClickPendingIntent(R.id.img, open(c, Cards.ALL, d)); }
        for (int i = 0; i < 6; i++) { v.setContentDescription(SUBJECT[i], says(Cards.POWER + i, d)); v.setOnClickPendingIntent(SUBJECT[i], open(c, Cards.POWER + i, d)); }
        float[][] at = new float[2][]; for (int i = 0; i < 2; i++) { float[] k = a.clock(i); at[i] = new float[]{k[0] * u - (d.h24 ? 8 : 11) * advance(k[2] * u), k[1] * u, k[2] * u}; }
        clocks(c, v, d, at);
        return v;
    }

    /** The card behind the dots: its colour, how solid it is, and a darker foot. */
    private static void ground(RemoteViews v, Look l) {
        v.setInt(R.id.ground, "setColorFilter", l.back); v.setInt(R.id.ground, "setImageAlpha", Math.round(255 * l.solid())); v.setInt(R.id.shade, "setImageAlpha", Math.round(255 * l.shade()));
    }

    /** Adds the two ticking clocks, each at its left edge, top of the digits and type size, in pixels. They stand behind the holes that a solid card leaves for them, or bare on a transparent one. */
    private static void clocks(Context c, RemoteViews v, Data d, float[][] at) {
        String f = d.h24 ? "HH:mm:ss" : "hh:mm:ss a"; // one format for both settings, so that it always fits what is painted
        RemoteViews k = new RemoteViews(c.getPackageName(), d.look.clear > 0 && !d.look.dark() ? R.layout.clocks_soft : R.layout.clocks);
        int[] hold = {R.id.hold, R.id.hold2}, text = {R.id.ist, R.id.gmt};
        for (int i = 0; i < 2; i++) {
            k.setViewPadding(hold[i], Math.round(at[i][0]), Math.max(0, Math.round(at[i][1] - at[i][2] * CAP)), 0, 0);
            k.setTextViewTextSize(text[i], TypedValue.COMPLEX_UNIT_PX, at[i][2]); k.setTextColor(text[i], d.look.map(i == 0 ? Dot.FG : 0xFFC8C8C5));
            k.setCharSequence(text[i], "setFormat12Hour", f); k.setCharSequence(text[i], "setFormat24Hour", f);
        }
        v.removeAllViews(R.id.clocks); v.addView(R.id.clocks, k);
    }

    private static RemoteViews build(Context c, int kind, Data d, int w, int h, float share) {
        if (kind == Cards.ALL) return all(c, d, w, h, share);
        float den = c.getResources().getDisplayMetrics().density, u = Math.min(w, h) * den / 160;
        float q = (float) Math.min(1, Math.sqrt(1.1e6 / (w * den * h * den))); // the system limits the memory of all pictures
        Bitmap b = Cards.paint(kind, d, Math.round(w * den * q), Math.round(h * den * q), false, false);
        int layout = switch (kind) { case Cards.TASKS -> R.layout.w_tasks; case Cards.FOCUS -> R.layout.w_focus; case Cards.WATER, Cards.MEDIA -> R.layout.w_buttons; case Cards.CLOCK -> android.os.Build.VERSION.SDK_INT < 31 && d.look.dark() ? R.layout.w_clock_dark : R.layout.w_clock; case Cards.TIME -> R.layout.w_time; default -> R.layout.w_plain; };
        RemoteViews v = new RemoteViews(c.getPackageName(), layout); ground(v, d.look);
        v.setImageViewBitmap(R.id.img, b);
        v.setContentDescription(R.id.img, says(kind, d));
        v.setOnClickPendingIntent(android.R.id.background, open(c, kind, d));
        int top = Math.round(Cards.TOP * u), foot = Math.round(Cards.FOOT * u), H = Math.round(h * den);
        switch (kind) {
            case Cards.TASKS -> {
                v.setViewPadding(R.id.zones, 0, top, 0, foot);
                List<Store.Task> rows = Store.rows(d.tasks);
                for (int i = 0; i < 4; i++) {
                    v.setViewVisibility(ZONES[i], i < rows.size() ? View.VISIBLE : View.INVISIBLE);
                    if (i < rows.size()) button(c, v, i, "task", rows.get(i).id, (rows.get(i).done ? "Done: " : "To do: ") + rows.get(i).text);
                }
            }
            case Cards.WATER -> {
                v.setViewPadding(R.id.zones, 0, H - Math.round(44 * u), 0, 0);
                button(c, v, 0, "water", -1, "Remove a glass"); button(c, v, 2, "water", 1, "Add a glass");
            }
            case Cards.MEDIA -> {
                v.setViewPadding(R.id.zones, 0, H - Math.round(44 * u), 0, 0);
                button(c, v, 0, "media", 88, "Previous"); button(c, v, 1, "media", 85, d.music ? "Pause" : "Play"); button(c, v, 2, "media", 87, "Next");
            }
            case Cards.FOCUS -> {
                v.setViewPadding(R.id.zones, 0, H - Math.round(44 * u), 0, 0);
                if (!d.focusing()) button(c, v, 0, "length", 0, "Change length");
                button(c, v, 2, "focus", d.focusing() ? 0 : 1, d.focusing() ? "Stop" : "Start");
                v.setViewPadding(R.id.hold, Math.round((Cards.PAD - 1) * u), Math.round((Cards.TOP - 3) * u), 0, 0);
                v.setTextViewTextSize(R.id.chrono, TypedValue.COMPLEX_UNIT_PX, 25 * u);
                v.setTextColor(R.id.chrono, d.look.font);
                v.setViewVisibility(R.id.chrono, d.focusing() ? View.VISIBLE : View.GONE);
                v.setChronometerCountDown(R.id.chrono, true);
                v.setChronometer(R.id.chrono, SystemClock.elapsedRealtime() + d.focusEnd - d.now, null, d.focusing());
            }
            case Cards.TIME -> { float[][] at = new float[2][]; for (int i = 0; i < 2; i++) { float[] k = Cards.clock(i, w * den / u, h * den / u, d.h24); at[i] = new float[]{k[0] * u, k[1] * u, k[2] * u}; } clocks(c, v, d, at); }
            case Cards.CLOCK -> {
                v.setViewPadding(R.id.hold, 0, top, 0, foot);
                if (android.os.Build.VERSION.SDK_INT >= 31) { // older phones keep the colours of the drawings
                    android.content.res.ColorStateList font = android.content.res.ColorStateList.valueOf(d.look.font);
                    v.setColorStateList(R.id.hands, "setDialTintList", font); v.setColorStateList(R.id.hands, "setHourHandTintList", font); v.setColorStateList(R.id.hands, "setMinuteHandTintList", android.content.res.ColorStateList.valueOf(d.look.hot));
                }
            }
            default -> { }
        }
        return v;
    }

    private static void button(Context c, RemoteViews v, int zone, String what, int arg, String says) {
        v.setOnClickPendingIntent(ZONES[zone], Act.send(c, what, arg));
        v.setContentDescription(ZONES[zone], says);
    }

    private static PendingIntent open(Context c, int kind, Data d) {
        boolean known = kind == Cards.TEMP ? d.hasT : d.hasH;
        if (kind == Cards.RAM || kind == Cards.RAMS) return Act.send(c, "tick", 0);
        if (kind == Cards.SUN || kind == Cards.COMPASS || (kind == Cards.PLACE || kind == Cards.SPEED || kind == Cards.WHERE || kind == Cards.WEATHER && d.weatherOn) && d.mayLocate || (kind == Cards.TEMP || kind == Cards.HUMID) && known) return Live.toggle(c);
        if ((kind == Cards.TEMP || kind == Cards.HUMID) && d.weatherOn && d.s.fixAt > 0) return Act.send(c, "weather", 0);
        Intent i = switch (kind) {
            case Cards.PLACE, Cards.SPEED, Cards.WHERE -> new Intent(c, MainActivity.class).setAction("location");
            case Cards.WEATHER -> new Intent(c, MainActivity.class).setAction(d.weatherOn ? "location" : "weather");
            case Cards.TEMP, Cards.HUMID -> new Intent(c, MainActivity.class).setAction("weather");
            case Cards.BATTERY, Cards.TREND, Cards.VOLTS, Cards.POWER -> new Intent(Intent.ACTION_POWER_USAGE_SUMMARY);
            case Cards.DEVICE, Cards.INTERNAL, Cards.SD, Cards.DISKS -> new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS);
            case Cards.TASKS -> new Intent(c, EditActivity.class).putExtra("what", "tasks").setAction("tasks");
            case Cards.NOTE -> new Intent(c, EditActivity.class).putExtra("what", "note").setAction("note");
            case Cards.NEXT -> !d.calendarOk ? new Intent(c, MainActivity.class).setAction("calendar")
                : d.events.isEmpty() ? new Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build(), d.now))
                : new Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, d.events.get(0).id))
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, d.events.get(0).begin).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, d.events.get(0).end);
            case Cards.MONTH -> new Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build(), d.now));
            case Cards.CLOCK, Cards.TIME -> new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS);
            case Cards.ALL -> new Intent(c, LookActivity.class).setAction("owner");
            default -> new Intent(c, MainActivity.class).setAction(Intent.ACTION_MAIN);
        };
        return PendingIntent.getActivity(c, kind, i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** What TalkBack reads for the picture. */
    static String says(int kind, Data d) {
        return switch (kind) {
            case Cards.BATTERY, Cards.TREND, Cards.POWER -> "Battery " + d.pct + " percent" + (d.charging ? ", charging" : "");
            case Cards.FOCUS -> d.focusing() ? "Focus timer running" : "Focus timer, " + d.focusMin + " minutes";
            case Cards.WATER -> "Water, " + d.water + " of " + d.goal + " glasses";
            case Cards.NEXT -> d.events.isEmpty() ? "Next up" : "Next up: " + d.events.get(0).title;
            case Cards.RAM, Cards.RAMS -> "Memory, " + (d.ramAll > 0 ? 100 * d.ramUsed / d.ramAll : 0) + " percent used";
            case Cards.DISKS, Cards.INTERNAL -> "Internal storage, " + (d.diskAll > 0 ? 100 * d.diskUsed / d.diskAll : 0) + " percent used";
            case Cards.SD -> d.sdOk ? "SD card, " + 100 * d.sdUsed / Math.max(1, d.sdAll) + " percent used" : "No SD card";
            case Cards.VOLTS -> "Battery voltage " + d.mv / 1000f;
            case Cards.SUN -> "Light, " + Math.round(d.s.lux) + " lux";
            case Cards.ALL -> "Battery, storage, RAM, location, weather and time in one";
            case Cards.WHERE -> "Location " + d.s.place + ", PIN code " + d.s.pin;
            case Cards.WEATHER -> "Weather, " + Math.round(d.s.outTemp) + " degrees, " + Online.sky(d.s.code, d.s.day).toLowerCase(java.util.Locale.US);
            case Cards.TIME -> { Panchang k = Panchang.at(d.now); yield ("Time and date, " + k.month(false) + " " + k.half(false) + " " + k.tithi(false)).toLowerCase(java.util.Locale.US); }
            case Cards.PLACE -> "Location " + d.s.lat + ", " + d.s.lon;
            case Cards.SPEED -> "Speed " + Math.round(d.s.speed * 3.6f) + " kilometres an hour";
            case Cards.COMPASS -> "Compass, " + Math.round(d.s.heading) + " degrees " + Cards.point(d.s.heading);
            case Cards.NOTE -> "Note: " + d.note;
            default -> Cards.TITLE[kind].toLowerCase(java.util.Locale.US);
        };
    }
}
