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
public class ShotTest {
    Context c;
    final File out = new File(System.getProperty("out"));

    @Before public void up() { c = RuntimeEnvironment.getApplication(); out.mkdirs(); }

    static Data sample() {
        Data d = new Data();
        d.now = java.time.ZonedDateTime.of(2026, 9, 17, 10, 9, 0, 0, java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        d.pct = 78; d.tempC10 = 314; d.mv = 4060; d.h24 = true; d.water = 5; d.goal = 8; d.sessions = 3; d.focusMin = 25; d.focusEnd = d.now + 1122000;
        d.diskAll = 256000000000L; d.diskUsed = 164000000000L; d.ramAll = 8000000000L; d.ramUsed = 5000000000L; d.music = true; d.calendarOk = true;
        int m = (int) (d.now / 60000);
        for (int i = 0; i <= 96; i++) { double h = i / 4.0; int v = (int) (h < 9 ? 70 - h * 4 : h < 11 ? 34 + (h - 9) * 32 : 98 - (h - 11) * 1.55); d.log.add(new int[]{m - 1440 + i * 15, i == 96 ? 78 : v}); }
        String[] t = {"Send invoice", "Book dentist", "Review budget", "Call Sam"};
        for (int i = 0; i < 4; i++) d.tasks.add(new Store.Task(i, t[i], i < 2));
        ev(d, "Design review", 51, 60); ev(d, "Lunch with Ana", 171, 60);
        d.health = 2; d.sdOk = true; d.sdAll = 128000000000L; d.sdUsed = 52000000000L; d.hasLux = d.hasCompass = d.weatherOn = d.mayLocate = d.live = true;
        Sense.Last l = d.s; l.lux = 18400; l.luxAt = l.fixAt = l.headingAt = l.weatherAt = d.now; l.outTemp = 24.6f; l.feels = 26; l.outHumid = 58; l.uv = 7;
        l.lat = 26.9124; l.lon = 75.7873; l.alt = 431; l.msl = true; l.acc = 4; l.speed = 12.8f; l.bearing = 48; l.heading = 42; l.trueNorth = true;
        d.placesOn = true; d.ma = -420; d.design = 5000; d.nowMah = 3780; d.capacity(); d.swapAll = 4000000000L; d.swapUsed = 1200000000L;
        l.place = "Sanganer, Jaipur"; l.area = "Rajasthan"; l.pin = "302029"; l.near = "Govt Senior Secondary School"; l.nearM = 240; l.placeAt = d.now; l.placeLat = l.lat; l.placeLon = l.lon;
        l.code = 2; l.cloud = 40; l.wind = 12; l.windDir = 315; l.trend = 1.2f;
        d.note = "Pick up the parcel before 6 pm. Code is in the email.";
        return d;
    }

    static void ev(Data d, String s, int in, int len) { Data.Event e = new Data.Event(); e.title = s; e.begin = d.now + in * 60000L; e.end = e.begin + len * 60000L; d.events.add(e); }

    static Data edge() {
        Data d = sample();
        d.pct = 100; d.charging = true; d.toFullMs = 5400000; d.focusEnd = 0; d.focusMin = 60; d.water = 11; d.music = false; d.log.clear(); d.h24 = false;
        d.tasks.clear(); String[] t = {"पानी का बिल भरना है और बैंक जाना है", "A very long task name that cannot fit", "Third", "Fourth", "Fifth"};
        for (int i = 0; i < 5; i++) d.tasks.add(new Store.Task(i, t[i], i == 2));
        d.events.clear(); ev(d, "Quarterly planning with the whole regional team", -10, 95);
        d.live = false; d.sdUsed = 125000000000L; Sense.Last l = d.s; l.lat = -33.86882; l.lon = -151.20929; l.alt = 8848; l.msl = false; l.acc = 1200; l.luxAt = l.fixAt = l.headingAt = l.weatherAt = d.now - 45 * 60000;
        l.lux = 98000; l.heading = 359.7f; l.trueNorth = false; l.trust = 0; l.outTemp = -12.4f; l.outHumid = 100; d.health = 3; d.mv = 3510;
        d.plugged = true; d.inMv = 9000; d.ma = 2850; d.healthPct = -1; d.swapAll = 0; d.thermal = 3; d.nowMah = 4890;
        l.place = "Shri Ganganagar Industrial Extension, Suratgarh"; l.area = "श्री गंगानगर, राजस्थान"; l.near = "राजकीय उच्च माध्यमिक विद्यालय"; l.nearM = 1340; l.placeLat = l.lat; l.placeLon = l.lon; l.placeAt = d.now;
        l.code = 95; l.cloud = 100; l.wind = 112; l.trend = -2; l.uv = 11;
        d.note = "नमस्ते दुनिया, कल सुबह दूध लाना\nSupercalifragilisticexpialidocious line two and three and four and five and six and seven and eight and nine";
        return d;
    }

    static Data empty() { Data d = new Data(); d.now = sample().now; d.goal = 8; d.focusMin = 25; d.pct = 9; return d; }

    void save(Bitmap b, File f) throws IOException { f.getParentFile().mkdirs(); try (OutputStream o = new FileOutputStream(f)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); } }

    /** The real widget as the launcher would lay it out: RemoteViews applied to a cell. */
    void sheet(String name, Data d, int w, int h, int cols, int[] n) throws IOException {
        float den = c.getResources().getDisplayMetrics().density; int pw = Math.round(w * den), ph = Math.round(h * den), g = 16;
        Bitmap b = Bitmap.createBitmap(cols * (pw + g) + g, ((n.length + cols - 1) / cols) * (ph + g) + g, Bitmap.Config.ARGB_8888);
        android.app.Activity a = Robolectric.buildActivity(android.app.Activity.class).setup().get();
        Canvas k = new Canvas(b); if (d.look.clear == 0) k.drawColor(0xFF6A574A); else wall(k, b.getWidth(), b.getHeight());
        for (int i = 0; i < n.length; i++) {
            FrameLayout host = new FrameLayout(c);
            View v = W.build(c, n[i], d, w, h).apply(c, host); host.addView(v); a.addContentView(host, new FrameLayout.LayoutParams(pw, ph)); Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); // a clock runs only on a screen
            host.measure(View.MeasureSpec.makeMeasureSpec(pw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(ph, View.MeasureSpec.EXACTLY));
            host.layout(0, 0, pw, ph);
            k.save(); k.translate(g + i % cols * (pw + g), g + i / cols * (ph + g)); host.draw(k); k.restore();
        }
        save(b, new File(out, name + ".png"));
    }

    /** A stand-in for a photo: a bright sky, hills and dark ground. */
    static void wall(Canvas k, int w, int h) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF6FB1E8, 0xFFF3E3C8, 0xFF4F7F4A, 0xFF16261C}, new float[]{0, .4f, .55f, 1}, Shader.TileMode.CLAMP)); k.drawRect(0, 0, w, h, p); p.setShader(null);
        Random r = new Random(4); for (int i = 0; i < 60; i++) { p.setColor(r.nextInt(0xFFFFFF) | 0x50000000); k.drawCircle(r.nextInt(w), r.nextInt(h), h / 40f + r.nextInt(h / 12), p); }
    }

    static Data styled(Look l, String owner, boolean face) {
        Data d = sample(); d.look = l; d.owner = owner; if (!face) return d;
        d.face = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888); Canvas k = new Canvas(d.face); k.drawColor(0xFF8FB7C9); Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(0xFF7A3B2E); k.drawCircle(150, 330, 130, p); p.setColor(0xFFC98F6B); k.drawCircle(150, 135, 68, p); p.setColor(0xFF2B1B14); k.drawArc(78, 55, 222, 190, 180, 180, true, p); return d;
    }

    @Test public void looks() throws IOException {
        int[] one = {Cards.ALL}, six = Arrays.copyOf(Cards.ORDER, 6), rest = Arrays.copyOfRange(Cards.ORDER, 6, 28); Look bare = new Look(100, Look.BACK, Dot.FG, Dot.HOT), half = new Look(50, 0xFF0D2A57, 0xFFFFD93B, 0xFF4DE8F4), paper = new Look(0, 0xFFFFFFFF, 0xFF111111, 0xFFE0202A);
        sheet("look-bare", styled(bare, "Rajesh Kumar", true), 390, 720, 1, one); sheet("look-half", styled(half, "राजेश कुमार", true), 390, 720, 1, one); sheet("look-paper", styled(paper, "Rajesh Kumar", false), 390, 720, 1, one);
        sheet("look-4x5", styled(new Look(30, 0xFF5A1020, 0xFFFFE9C4, 0xFFFFD93B), "Venkatanarasimharajuvaripeta S. Subramaniam", true), 360, 540, 1, one); sheet("look-face", styled(bare, "", true), 720, 320, 1, one);
        sheet("look-six", styled(bare, "", false), 374, 204, 2, six); sheet("look-six-paper", styled(paper, "", false), 374, 204, 2, six); sheet("look-rest", styled(half, "", false), 179, 179, 6, rest); sheet("look-rest-dark", styled(new Look(100, 0, 0xFF111111, 0xFFE0202A), "", false), 179, 179, 6, rest);
    }

    /** The classic look changes nothing; any other keeps the order of the greys and gives the font colour in full to plain text. */
    @Test public void colours() {
        for (int c : new int[]{Dot.FG, Dot.DIM, Dot.FAINT, Dot.HOT, 0xFFFFFFFF}) assertEquals(c, Look.CLASSIC.map(c));
        for (int clear : new int[]{0, 40, 100}) { Look l = new Look(clear, 0xFFFFFFFF, 0xFF102030, 0xFFFFD93B); assertEquals(0xFF102030, l.map(Dot.FG)); assertEquals(0xFFFFD93B, l.map(Dot.HOT)); assertEquals(0xFF000000, l.map(0xFFFFFFFF));
            int dim = l.map(Dot.DIM) >>> 24, faint = l.map(Dot.FAINT) >>> 24; assertTrue(dim < 255 && dim > 120 && faint < dim && faint > 30); }
        assertEquals(.75f, new Look(25, 0, 0, 0).solid(), 0); assertEquals(100, new Look(400, 0, 0, 0).clear); assertEquals(21, Look.contrast(0xFF000000, 0xFFFFFFFF), .01);
    }

    @Test public void shots() throws IOException {
        int[] m = Arrays.copyOf(Cards.ORDER, 6), a = Arrays.copyOfRange(Cards.ORDER, 6, 18), b = Arrays.copyOfRange(Cards.ORDER, 18, 28);
        sheet("main-wide", sample(), 374, 204, 2, m); sheet("main-square", sample(), 179, 204, 3, m); sheet("main-edge", edge(), 160, 160, 3, m); sheet("main-edge-wide", edge(), 340, 160, 2, m); sheet("main-tall", edge(), 179, 380, 6, m); sheet("main-empty", empty(), 300, 160, 2, m);
        sheet("sensors", sample(), 179, 204, 4, a); sheet("work", sample(), 179, 204, 4, b); sheet("small", edge(), 130, 130, 4, a);
        int[] one = {Cards.ALL};
        sheet("all-full", sample(), 390, 720, 1, one); sheet("all-4x5", edge(), 360, 540, 1, one); sheet("all-land", sample(), 720, 320, 1, one); sheet("all-small", edge(), 300, 380, 1, one); sheet("all-narrow", sample(), 250, 900, 1, one); sheet("all-empty", empty(), 390, 720, 1, one); sheet("all-4x4", sample(), 360, 420, 1, one); Data most = sample(); most.diskAll = 2048L << 30; most.diskUsed = 1990L << 30; sheet("all-most", most, 390, 720, 1, one);
        Data rain = sample(); String[] sky = {"0", "1n", "3", "45", "63", "73"}; int[] codes = {0, 1, 3, 45, 63, 73}; float den = c.getResources().getDisplayMetrics().density;
        Bitmap w = Bitmap.createBitmap(1000, 1380, Bitmap.Config.ARGB_8888); for (int i = 0; i < 6; i++) { rain.s.code = codes[i]; rain.s.day = i != 1; new Canvas(w).drawBitmap(Cards.paint(Cards.WEATHER, rain, i % 2 == 0 ? 640 : 320, 440, true, true), i % 2 * 660, i / 2 * 460, null); } save(w, new File(out, "sky.png"));
        String[] n = {"battery", "trend", "device", "focus", "tasks", "water", "next", "month", "year", "media", "clock", "note", "ram", "internal", "sd", "volts", "temp", "sun", "humid", "place", "speed", "compass", "power", "disks", "rams", "where", "weather", "time", "all"};
        for (int i = 0; i < Cards.COUNT; i++) save(Cards.paint(i, sample(), i == Cards.ALL ? 640 : i >= Cards.POWER ? 760 : 400, i == Cards.ALL ? 1184 : 400, true, true), new File("src/main/res/drawable-nodpi/p_" + n[i] + ".png"));
    }

    static void tithi(String utc, int number, String name, String ends) {
        Panchang.at(0); Panchang p = Panchang.at(java.time.Instant.parse(utc).toEpochMilli());
        assertEquals(number, p.number); assertEquals(name, p.month(false) + " " + p.half(false) + " " + p.tithi(false));
        assertEquals(name + java.time.Instant.ofEpochMilli(p.ends), 0, Math.abs(p.ends - java.time.Instant.parse(ends).toEpochMilli()) / 1000, 180);
    }

    /** Android refuses a widget whose pictures, for both ways up, take more than 6 bytes for each pixel of the screen. */
    @Test @Config(sdk = 34, qualifiers = "w411dp-h891dp-420dpi") public void memory() throws Exception {
        var how = W.class.getDeclaredMethod("build", Context.class, int.class, Data.class, int.class, int.class, float.class); how.setAccessible(true);
        var est = android.widget.RemoteViews.class.getMethod("estimateMemoryUsage"); var m = c.getResources().getDisplayMetrics();
        for (int k : new int[]{Cards.ALL, Cards.POWER, Cards.CLOCK}) {
            var both = new android.widget.RemoteViews((android.widget.RemoteViews) how.invoke(null, c, k, sample(), 830, 380, .45f), (android.widget.RemoteViews) how.invoke(null, c, k, sample(), 400, 800, .9f));
            int used = (int) est.invoke(both); assertTrue(k + ": " + used, used > 0 && used < 6 * m.widthPixels * m.heightPixels);
        }
    }

    @Test public void almanac() {
        // ends from pyephem; names from the festivals: Holika, Janmashtami, Diwali, adhik maas 2026
        tithi("2026-03-03T06:00:00Z", 15, "PHALGUN SHUKLA PURNIMA", "2026-03-03T11:38:29Z"); tithi("2026-06-01T06:00:00Z", 16, "ADHIK JYESHTHA KRISHNA PRATIPADA", "2026-06-01T11:08:19Z");
        tithi("2026-09-04T06:00:00Z", 23, "BHADRAPAD KRISHNA ASHTAMI", "2026-09-04T18:44:38Z"); tithi("2026-11-08T13:00:00Z", 30, "KARTIK KRISHNA AMAVASYA", "2026-11-09T07:02:45Z");
        tithi("2026-12-29T13:00:00Z", 22, "PAUSH KRISHNA SAPTAMI", "2026-12-30T07:07:32Z"); tithi("2027-01-14T03:00:00Z", 6, "PAUSH SHUKLA SHASHTHI", "2027-01-14T08:29:43Z"); tithi("2028-08-13T06:00:00Z", 23, "BHADRAPAD KRISHNA ASHTAMI", "2028-08-14T00:07:47Z");
    }

    @Test public void lookups() throws Exception {
        Object[] r = Online.nearby("{\"elements\":[{\"type\":\"node\",\"id\":1,\"lat\":26.92,\"lon\":75.80,\"tags\":{\"amenity\":\"bank\",\"name\":\"Far Bank\"}},{\"type\":\"way\",\"id\":2,\"center\":{\"lat\":26.9130,\"lon\":75.7873},\"nodes\":[1],\"tags\":{\"amenity\":\"school\",\"name\":\"विद्यालय\",\"name:en\":\"Village School\"}},{\"type\":\"node\",\"id\":3,\"lat\":26.93,\"lon\":75.79,\"tags\":{\"place\":\"village\",\"name\":\"Rampura\"}}]}", 26.9124, 75.7873);
        assertEquals("Village School", r[0]); assertEquals(67, (int) r[1], 2); assertEquals("Rampura", r[2]);
        assertEquals("", Online.nearby("{\"elements\":[]}", 1, 1)[0]);
        var a = new android.location.Address(Locale.ENGLISH); a.setLocality("Jaipur"); a.setSubAdminArea("Jaipur"); a.setAdminArea("Rajasthan"); var b = new android.location.Address(Locale.ENGLISH); b.setSubLocality("Sanganer"); b.setPostalCode("302029");
        assertArrayEquals(new String[]{"Sanganer, Jaipur", "Rajasthan", "302029"}, Online.address(List.of(a, b)));
        assertEquals(-420, Data.milli(-420000)); assertEquals(1500, Data.milli(1500)); assertEquals(0, Data.milli(Long.MIN_VALUE));
        assertArrayEquals(new long[]{4096000, 1024000}, Data.swap("MemTotal:  8 kB\nSwapTotal:       4000 kB\nSwapFree:        3000 kB\n"));
        Sense.last = null; Sense.Last l = Sense.load(c); l.place = "X"; l.placeAt = 5; Sense.save(c); Sense.last = null; assertEquals("X", Sense.load(c).place); Sense.last = null;
    }

    @Test public void maths() throws Exception {
        assertEquals(545.4, Sense.gga("$GPGGA,123519,4807.038,N,01131.000,E,1,08,0.9,545.4,M,46.9,M,,*47"), 1e-6);
        assertTrue(Double.isNaN(Sense.gga("$GNGGA,,,,,,0,,,,,,,,*78"))); assertTrue(Double.isNaN(Sense.gga("$GPRMC,1,2")));
        // London, 21 June 2026: 04:43 and 21:21 BST. Jaipur, 29 December 2026: about 07:14 and 17:42 IST. Sydney, 1 January: 05:48 and 20:09
        rise(51.5074, -.1278, "2026-06-21T10:00+01:00[Europe/London]", "04:43", "21:21"); rise(26.9124, 75.7873, "2026-12-29T10:00+05:30[Asia/Kolkata]", "07:14", "17:43"); rise(-33.8688, 151.2093, "2027-01-01T01:00+11:00[Australia/Sydney]", "05:48", "20:09");
        assertNull(Sense.sun(70, 25, java.time.ZonedDateTime.parse("2026-06-21T10:00Z")));
        assertEquals(12.0, Cards.dew(20, 60), .1);
        Sense.Last l = new Sense.Last(); Online.parseWeather("{\"latitude\":26.875,\"current\":{\"time\":\"2026-12-29T13:15\",\"interval\":900,\"temperature_2m\":21.3,\"relative_humidity_2m\":38,\"apparent_temperature\":19.9,\"uv_index\":3.2,\"weather_code\":61,\"cloud_cover\":90,\"wind_speed_10m\":8.4,\"wind_direction_10m\":270,\"is_day\":1},\"hourly\":{\"time\":[],\"temperature_2m\":[20.1,21.3,22.1]}}", l);
        assertEquals(21.3f, l.outTemp, 0); assertEquals(38, l.outHumid, 0); assertEquals("LIGHT RAIN", Online.sky(l.code, l.day)); assertEquals(1f, l.trend, .001); assertEquals("W", Cards.point(l.windDir)); assertEquals(8.4f, l.wind, .001);
        // flat, top edge to the east; then upright with the back to the east
        assertArrayEquals(new float[]{1, 0}, Sense.ahead(new float[]{0, 1, 0, -1, 0, 0, 0, 0, 1}), 1e-4f); assertArrayEquals(new float[]{1, 0}, Sense.ahead(new float[]{0, 0, -1, -1, 0, 0, 0, 1, 0}), 1e-4f);
        assertEquals("N", Cards.point(359)); assertEquals("SW", Cards.point(225));
    }

    static void rise(double lat, double lon, String t, String up, String down) {
        var z = java.time.ZonedDateTime.parse(t); long[] s = Sense.sun(lat, lon, z);
        String[] want = {up, down};
        for (int i = 0; i < 2; i++) { var got = java.time.Instant.ofEpochMilli(s[i]).atZone(z.getZone()); assertEquals(z.toLocalDate(), got.toLocalDate()); assertEquals(up + down + " got " + got, 0, Math.abs(java.time.Duration.between(java.time.LocalTime.parse(want[i]), got.toLocalTime()).toMinutes()), 3); }
    }
}
