package app.dotwidgets;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** The gallery: all cards with live data. A tap puts one on the Home screen. */
public class MainActivity extends Activity {
    private final ImageView[] cards = new ImageView[Cards.COUNT];
    private LinearLayout menu;
    private final android.graphics.Rect seen = new android.graphics.Rect();
    private int cell, frame;
    private Sense sense; private Data data;
    private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable step = new Runnable() { @Override public void run() {
        data.sense(MainActivity.this); data.live = true;
        for (int k = Cards.TEMP; k < Cards.COUNT; k++) if (k == Cards.COMPASS || frame % 5 == 0 && (k < Cards.COMPASS || k >= Cards.WHERE)) if (cards[k].getLocalVisibleRect(seen)) show(k); // what is scrolled away can wait
        if (frame++ % 50 == 20) Act.online(MainActivity.this, false);
        h.postDelayed(this, 200);
    } };
    private final BroadcastReceiver battery = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { paint(); } };

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int wide = getResources().getDisplayMetrics().widthPixels, cols = wide > dp(600) ? 4 : 2, gap = dp(12), side = dp(18);
        cell = (wide - 2 * side - (cols - 1) * gap) / cols;
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL); page.setPadding(side, dp(28), side, dp(32));
        page.addView(line("DOT WIDGETS", 3.4f, 0xFFFFF4E6, "Dot Widgets"));
        page.addView(line("TAP A CARD TO ADD IT", 1.5f, 0xFFFFF4E6, "Tap a card to add it to your Home screen"));
        item(page, "Colours and transparency", () -> startActivity(new Intent(this, LookActivity.class)));
        item(page, "Owner's name and picture", () -> startActivity(new Intent(this, LookActivity.class).setAction("owner")));
        ((LinearLayout.LayoutParams) page.getChildAt(2).getLayoutParams()).topMargin = dp(14);
        page.addView(line("ALL IN ONE", 1.8f, 0xFFFFF4E6, "All in one")); ((LinearLayout.LayoutParams) page.getChildAt(4).getLayoutParams()).topMargin = dp(18);
        ImageView one = cards[Cards.ALL] = new ImageView(this); one.setOnClickListener(x -> pin(Cards.ALL));
        LinearLayout.LayoutParams big = new LinearLayout.LayoutParams(2 * cell + gap, whole()); big.topMargin = gap; page.addView(one, big);
        for (int k = 0; k < Cards.ORDER.length; ) {
            if (k == 0 || k == Cards.MAIN || k == Cards.SENSORS) { View t = line(k == 0 ? "DETAILS" : k == Cards.MAIN ? "SINGLE READINGS" : "PRODUCTIVITY", 1.8f, 0xFFFFF4E6, k == 0 ? "Details" : k == Cards.MAIN ? "Single readings" : "Productivity"); t.setPadding(0, dp(22), 0, 0); page.addView(t); }
            int end = k < Cards.MAIN ? Cards.MAIN : k < Cards.SENSORS ? Cards.SENSORS : Cards.ORDER.length, across = k < Cards.MAIN ? cols / 2 : cols;
            LinearLayout row = new LinearLayout(this);
            for (int i = 0; i < across && k < end; i++, k++) {
                int kind = Cards.ORDER[k];
                ImageView v = cards[kind] = new ImageView(this);
                v.setOnClickListener(x -> pin(kind));
                LinearLayout.LayoutParams lp = kind >= Cards.POWER ? new LinearLayout.LayoutParams(2 * cell + gap, tall()) : new LinearLayout.LayoutParams(cell, cell);
                if (i > 0) lp.leftMargin = gap;
                row.addView(v, lp);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = gap;
            page.addView(row, lp);
        }
        menu = new LinearLayout(this); menu.setOrientation(LinearLayout.VERTICAL); menu.setPadding(0, dp(20), 0, 0);
        page.addView(menu);
        ScrollView s = new ScrollView(this); s.setFillViewport(true); s.addView(page);
        setContentView(s);
        String a = b == null ? String.valueOf(getIntent().getAction()) : "";
        if (a.equals("calendar")) askCalendar(); else if (a.equals("location")) askLocation(); else if (a.equals("weather")) askWeather();
        else if (b == null && !Store.p(this).getBoolean("setup3", false)) setUp();
    }

    @Override protected void onResume() {
        super.onResume();
        registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); // sticky: paints at once
        if (data == null) paint();
        sense = new Sense(this); sense.start(); h.post(step);
        buildMenu(); W.refresh(this);
    }

    @Override protected void onPause() { super.onPause(); h.removeCallbacks(step); sense.stop(); unregisterReceiver(battery); W.refresh(this); }

    private void paint() {
        data = Data.read(this); data.frame = true; data.live = true;
        for (int k = 0; k < Cards.COUNT; k++) show(k);
    }

    private int whole() { return Math.round((2 * cell + dp(12)) * 1.85f); }
    private int tall() { return Math.round((2 * cell + dp(12)) * .53f); }

    private void show(int k) { cards[k].setImageBitmap(k >= Cards.POWER ? Cards.paint(k, data, 2 * cell + dp(12), k == Cards.ALL ? whole() : tall(), true, true) : Cards.paint(k, data, cell, cell, true, true)); cards[k].setContentDescription(W.says(k, data) + ". Add to Home screen"); }

    private View line(String s, float pitch, int color, String says) {
        float den = getResources().getDisplayMetrics().density;
        Bitmap b = Bitmap.createBitmap(dp(Dot.width(s, pitch) + 2), dp(7 * pitch + 12), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b); c.scale(den, den);
        new Dot(c, 0, 0, Look.CLASSIC).text(s, 0, 2, pitch, color, -1);
        ImageView v = new ImageView(this); v.setImageBitmap(b); v.setScaleType(ImageView.ScaleType.FIT_START); v.setContentDescription(says);
        v.setLayoutParams(new LinearLayout.LayoutParams(-2, -2));
        return v;
    }

    private void buildMenu() {
        menu.removeAllViews();
        if (!Sense.ok(this, Manifest.permission.ACCESS_FINE_LOCATION)) item("Allow precise location, for GPS, place and weather", this::askLocation);
        item("Outdoor weather: " + (Online.weatherOn(this) ? "on (data by Open-Meteo.com)" : "off"), this::askWeather);
        item("Place names and PIN code: " + (Online.placesOn(this) ? "on (© OpenStreetMap contributors)" : "off"), this::askPlaces);
        int live = Store.p(this).getInt("liveMin", 5);
        item("A tap keeps sensors live for " + live + " min", () -> { Store.p(this).edit().putInt("liveMin", live == 5 ? 30 : live == 30 ? 120 : 5).apply(); buildMenu(); });
        item("Edit tasks", () -> startActivity(new Intent(this, EditActivity.class).putExtra("what", "tasks")));
        item("Edit note", () -> startActivity(new Intent(this, EditActivity.class).putExtra("what", "note")));
        item("Water goal: " + Store.goal(this) + " glasses", this::pickGoal);
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) item("Allow calendar, for Next up", this::askCalendar);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            item("Allow notifications, for the focus timer", () -> ask(Manifest.permission.POST_NOTIFICATIONS, 2));
    }

    private void item(String label, Runnable r) { item(menu, label, r); }
    private void item(LinearLayout to, String label, Runnable r) {
        TextView t = new TextView(this);
        t.setText(label); t.setTextSize(16); t.setTextColor(Dot.FG); t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(dp(54)); t.setPadding(dp(18), dp(8), dp(18), dp(8)); t.setBackgroundResource(R.drawable.field);
        t.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, -2); lp.topMargin = dp(8);
        to.addView(t, lp);
    }

    private void pin(int kind) {
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        if (kind == Cards.FOCUS && Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED && !Store.p(this).getBoolean("asked", false)) {
            Store.p(this).edit().putBoolean("asked", true).apply(); ask(Manifest.permission.POST_NOTIFICATIONS, 2); return;
        }
        if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(new ComponentName(this, W.KINDS[kind]), null, null))
            Toast.makeText(this, "Touch and hold the Home screen, tap Widgets, then Dot Widgets", Toast.LENGTH_LONG).show();
    }

    private void pickGoal() {
        String[] names = new String[13];
        for (int i = 0; i < names.length; i++) names[i] = (i + 4) + " glasses";
        new AlertDialog.Builder(this).setTitle("Water goal").setItems(names, (x, i) -> { Store.p(this).edit().putInt("goal", i + 4).apply(); buildMenu(); paint(); W.refresh(this); }).show();
    }

    private void askLocation() { requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 3); }

    private void askWeather() {
        if (Online.weatherOn(this)) { Online.set(this, "weather", false); buildMenu(); W.refresh(this); return; }
        new AlertDialog.Builder(this).setTitle("Turn on outdoor weather?")
            .setMessage("Few phones can measure air temperature and humidity. With this on, the app sends your location, rounded to about 1 km, to Open-Meteo.com about every 30 minutes to get them.")
            .setNegativeButton("Not now", null)
            .setPositiveButton("Turn on", (x, y) -> turnOn("weather")).show();
    }

    private void askPlaces() {
        if (Online.placesOn(this)) { Online.set(this, "places", false); buildMenu(); W.refresh(this); return; }
        new AlertDialog.Builder(this).setTitle("Turn on place names?")
            .setMessage("To find the nearest town, institution and PIN code, the app sends your location to the phone's address service (usually Google) and, rounded to about 100 m, to OpenStreetMap. It asks again only after you have moved about 250 m.")
            .setNegativeButton("Not now", null).setPositiveButton("Turn on", (x, y) -> turnOn("places")).show();
    }

    private void turnOn(String what) { Online.set(this, what, true); buildMenu(); if (!Sense.mayLocate(this)) askLocation(); else Act.online(this, true); }

    /** The first start: everything that the widgets need, in one go. */
    private void setUp() {
        new AlertDialog.Builder(this).setTitle("Set up your widgets")
            .setMessage("• Location shows altitude, coordinates and local weather. Choose Precise.\n\n• Notifications are for the focus timer and for when sensors are live.\n\n• Weather, place name and PIN code come from the internet. For them your location is sent to Open-Meteo, OpenStreetMap and the phone's address service (usually Google).\n\nYou can turn each of these off later, at the end of this screen.")
            .setNegativeButton("Not now", (x, y) -> Store.p(this).edit().putBoolean("setup3", true).apply())
            .setPositiveButton("Allow", (x, y) -> {
                Store.p(this).edit().putBoolean("setup3", true).putBoolean("asked", true).apply(); Online.set(this, "weather", true); Online.set(this, "places", true); buildMenu();
                java.util.ArrayList<String> p = new java.util.ArrayList<>(java.util.List.of(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION));
                if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS);
                requestPermissions(p.toArray(new String[0]), 4);
            }).show();
    }

    private void askCalendar() { ask(Manifest.permission.READ_CALENDAR, 1); }

    private void ask(String permission, int code) { requestPermissions(new String[]{permission}, code); }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        // refused for good: Android shows no dialog any more, only its settings can change it
        if (code != 4 && r.length > 0 && r[0] != PackageManager.PERMISSION_GRANTED && !shouldShowRequestPermissionRationale(p[0]) && Store.p(this).getBoolean("refused" + code, false))
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
        else if (r.length > 0 && r[0] != PackageManager.PERMISSION_GRANTED) Store.p(this).edit().putBoolean("refused" + code, true).apply();
        if (code >= 3 && sense != null) { sense.stop(); sense.start(); Act.online(this, true); }
        buildMenu(); W.refresh(this);
    }
}
