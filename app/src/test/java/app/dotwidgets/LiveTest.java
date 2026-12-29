package app.dotwidgets;

import static org.junit.Assert.*;

import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.*;
import android.os.BatteryManager;
import android.view.View;
import android.widget.FrameLayout;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class LiveTest {
    Context c;
    final File out = new File(System.getProperty("out"));

    @Before public void up() { c = RuntimeEnvironment.getApplication(); out.mkdirs(); }

    void save(Bitmap b, File f) throws IOException { f.getParentFile().mkdirs(); try (OutputStream o = new FileOutputStream(f)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); } }

    /** Each subject of the list takes a tap where it is painted and has its own description, and both clocks are there. */
    @Config(sdk = {26, 34}) @Test public void six() {
        for (int[] size : new int[][]{{390, 720}, {720, 320}, {250, 900}, {360, 420}}) for (String owner : new String[]{"", "Asha"}) {
            Owner.p(c).edit().putString("name", owner).apply();
            float den = c.getResources().getDisplayMetrics().density; int pw = Math.round(size[0] * den), ph = Math.round(size[1] * den);
            View v = W.build(c, Cards.ALL, Data.read(c), size[0], size[1]).apply(c, new FrameLayout(c)); Sheet.Plan a = Sheet.Plan.of(pw, ph, !owner.isEmpty()); assertEquals(!owner.isEmpty(), v.findViewById(R.id.img).hasOnClickListeners()); float u = Math.min(pw, ph) / Sheet.SIDE; int subject = 0;
            v.measure(View.MeasureSpec.makeMeasureSpec(pw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(ph, View.MeasureSpec.EXACTLY)); v.layout(0, 0, pw, ph);
            Set<String> tops = new HashSet<>();
            for (int id : new int[]{R.id.a0, R.id.a1, R.id.a2, R.id.a3, R.id.a4, R.id.a5}) {
                View p = v.findViewById(id); Rect r = new Rect(0, 0, p.getWidth(), p.getHeight()); ((android.view.ViewGroup) v).offsetDescendantRectToMyCoords(p, r);
                assertEquals(a.at(subject)[1] * u, r.top, 3); assertEquals(a.at(subject)[0] * u, r.left, 12 * u); assertEquals(Sheet.SIZE[subject++] * a.lh * u, r.height(), 3);
                assertTrue(p.hasOnClickListeners()); assertTrue(tops.add("" + p.getContentDescription()));
            }
            assertTrue(v.findViewById(R.id.ist) instanceof android.widget.TextClock); assertTrue(v.findViewById(R.id.gmt) instanceof android.widget.TextClock);
        }
    }

    @Config(sdk = {26, 31, 34}) @Test public void live() {
        var app = Shadows.shadowOf((android.app.Application) c);
        app.grantPermissions("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION");
        Sense.last = null; Sense.live = false;
        Sense s = new Sense(c); s.start();
        android.location.Location g = new android.location.Location("gps"); g.setLatitude(26.9); g.setLongitude(75.8); g.setTime(System.currentTimeMillis()); g.setSpeed(10); g.setBearing(90); g.setAccuracy(5); g.setAltitude(370); s.onLocationChanged(g);
        android.location.Location n = new android.location.Location(g); n.setProvider("network"); n.setLatitude(10); s.onLocationChanged(n);
        s.stop(); Sense.last = null; Data d = Data.read(c);
        assertEquals(26.9, d.s.lat, 1e-9); assertEquals(10, d.s.speed, 0); assertEquals(370, d.s.alt, 0); assertFalse(d.s.msl);
        var m = Shadows.shadowOf(AppWidgetManager.getInstance(c)); for (Class<?> k : W.KINDS) m.createWidget((Class) k, R.layout.w_plain);
        var ctl = Robolectric.buildService(Live.class, new Intent("toggle")).create().startCommand(0, 1);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3)); assertTrue(Sense.live);
        assertNotNull(Shadows.shadowOf(ctl.get()).getLastForegroundNotification());
        ctl.startCommand(0, 2); assertTrue(Shadows.shadowOf(ctl.get()).isStoppedBySelf()); ctl.destroy(); assertFalse(Sense.live);
    }

    void act(String a, int arg) { new Act().onReceive(c, new Intent(a).putExtra("arg", arg)); }

    @Config(sdk = {26, 31, 34}) @Test public void taps() {
        Store.setTaskLines(c, "a\nb\n\n b2 \n"); List<Store.Task> t = Store.tasks(c); assertEquals(3, t.size());
        act("task", t.get(1).id); assertTrue(Store.tasks(c).get(1).done);
        Store.setTaskLines(c, "new\nb\na"); assertTrue(Store.tasks(c).get(1).done); assertFalse(Store.tasks(c).get(0).done);
        act("water", -1); assertEquals(0, Store.today(c, "water")); act("water", 1); act("water", 1); assertEquals(2, Store.today(c, "water"));
        act("length", 0); assertEquals(45, Store.focusMin(c)); act("length", 0); act("length", 0); assertEquals(15, Store.focusMin(c));
        act("focus", 1); assertTrue(Data.read(c).focusing()); act("focus", 0); assertFalse(Data.read(c).focusing()); act("over", 0); assertEquals(0, Store.today(c, "sessions"));
        Store.p(c).edit().putLong("focusEnd", System.currentTimeMillis() - 5).apply(); act("over", 0); act("tick", 0);
        assertEquals(1, Store.today(c, "sessions")); assertEquals(0, Store.focusEnd(c));
        assertEquals(1, Shadows.shadowOf(c.getSystemService(android.app.NotificationManager.class)).size());
    }

    /** What is picked in the app reaches the widget: a see-through card by default, then a solid one in the person's colours. */
    @Config(sdk = {26, 34}) @Test public void style() {
        int kinds = Cards.COUNT; float[] solid = {0, 1};
        for (int step = 0; step < 2; step++) {
            if (step == 1) Store.p(c).edit().putInt("clear", 0).putInt("back", 0xFF0D2A57).putInt("font", 0xFFFFD93B).apply();
            Data d = Data.read(c); assertEquals(solid[step], d.look.solid(), 0);
            for (int k = 0; k < kinds; k++) {
                View v = W.build(c, k, d, 340, 340).apply(c, new FrameLayout(c)); android.widget.ImageView g = v.findViewById(R.id.ground);
                assertEquals(Math.round(255 * solid[step]), g.getImageAlpha()); assertEquals(new PorterDuffColorFilter(step == 0 ? Look.BACK : 0xFF0D2A57, PorterDuff.Mode.SRC_ATOP), g.getColorFilter());
                if (k == Cards.TIME || k == Cards.ALL) { assertEquals(1, ((android.view.ViewGroup) v.findViewById(R.id.clocks)).getChildCount()); assertEquals(step == 0 ? Dot.FG : 0xFFFFD93B, ((android.widget.TextView) v.findViewById(R.id.ist)).getCurrentTextColor()); }
            }
        }
    }

    /** A picture that the person picks is kept small, square and only while they want it. */
    @Config(sdk = {26, 34}) @Test public void owner() throws IOException {
        File f = new File(c.getCacheDir(), "big.png"); Bitmap b = Bitmap.createBitmap(900, 1600, Bitmap.Config.ARGB_8888); b.eraseColor(0xFF336699); save(b, f);
        assertFalse(Data.read(c).owned()); Owner.save(c, android.net.Uri.fromFile(f)); Bitmap face = Data.read(c).face; assertEquals(face.getWidth(), face.getHeight()); assertTrue("" + face.getWidth(), face.getWidth() >= 256 && face.getWidth() <= 512); assertEquals(0xFF336699, face.getPixel(9, 9));
        Owner.p(c).edit().putBoolean("on", false).putString("name", " Asha ").apply(); assertFalse(Data.read(c).owned()); Owner.p(c).edit().putBoolean("on", true).apply(); assertEquals("Asha", Data.read(c).owner);
        Owner.remove(c); assertNull(Data.read(c).face); assertThrows(IOException.class, () -> Owner.save(c, android.net.Uri.fromFile(new File(c.getCacheDir(), "none.png"))));
    }

    @Test public void batteryAndHost() {
        c.sendStickyBroadcast(new Intent(Intent.ACTION_BATTERY_CHANGED).putExtra(BatteryManager.EXTRA_LEVEL, 21).putExtra(BatteryManager.EXTRA_SCALE, 50)
            .putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING).putExtra(BatteryManager.EXTRA_TEMPERATURE, 305).putExtra(BatteryManager.EXTRA_VOLTAGE, 4100));
        Data d = Data.read(c); assertEquals(42, d.pct); assertTrue(d.charging); assertEquals(1, d.log.size());
        var m = Shadows.shadowOf(AppWidgetManager.getInstance(c));
        for (Class<?> k : W.KINDS) m.createWidget((Class) k, R.layout.w_plain);
        assertTrue(W.any(c)); W.refresh(c);
        assertNotNull(Shadows.shadowOf(c.getSystemService(android.app.AlarmManager.class)).getNextScheduledAlarm());
    }

    @Config(sdk = {26, 34}) @Test public void screens() throws IOException {
        batteryAndHost();
        for (String s : new String[]{"main", "tasks", "style", "style-owner"}) {
            if (s.equals("style-owner")) { Owner.p(c).edit().putString("name", "Rajesh Kumar").apply(); File f = new File(c.getCacheDir(), "face.png"); save(ShotTest.styled(Look.CLASSIC, "", true).face, f); Owner.save(c, android.net.Uri.fromFile(f)); Store.p(c).edit().putInt("clear", 40).putInt("back", 0xFF123D22).apply(); }
            android.app.Activity a = s.startsWith("style") ? Robolectric.buildActivity(LookActivity.class, new Intent(s.equals("style") ? "" : "owner")).setup().get() : s.equals("main") ? Robolectric.setupActivity(MainActivity.class) : Robolectric.buildActivity(EditActivity.class, new Intent().putExtra("what", "tasks")).setup().get();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); View v = a.getWindow().getDecorView(); Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888); Canvas k = new Canvas(b); if (s.startsWith("style")) { ShotTest.wall(k, b.getWidth(), b.getHeight()); v.setBackground(null); } v.draw(k); save(b, new File(out, s + ".png"));
        }
    }
}
