package app.dotwidgets;

import static app.dotwidgets.Dot.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** All six main subjects as one list: a heading for each, then a line for each detail. Measured in units, the shorter side is 360. */
final class Sheet {
    static final float SIDE = 360, PADX = 18, PADY = 15, GAP = 22;
    private static final float HEAD = 1.3f, TALL = 1.4f; // heights of a heading and of a clock line, in lines
    /** Lines that each subject takes: battery, storage, RAM, location, weather, time. The weights in w_all*.xml are the same. */
    static final float[] SIZE = {HEAD + 9, HEAD + 3, HEAD + 3, HEAD + 7, HEAD + 6, HEAD + 3 + 2 * TALL};
    /** Which subjects stand in which column, for 1, 2 and 3 columns. */
    static final int[][][] COLUMNS = {{{0, 1, 2, 3, 4, 5}}, {{0, 1, 2}, {3, 4, 5}}, {{0, 1}, {2, 3}, {4, 5}}};
    private static final String[] NAME = {"BATTERY", "STORAGE", "RAM", "LOCATION", "WEATHER", "TIME"};

    /** Where all of it goes in a widget of one shape. */
    static final class Plan {
        final float W, H, w, lh, p, top; final int[][] cols; // top: where the list starts, under the owner
        private Plan(float W, float H, int[][] cols, boolean owned) {
            this.W = W; this.H = H; top = PADY + (owned ? Math.max(42, Math.min(76, H * .095f)) : 0); this.cols = cols; w = (W - 2 * PADX - (cols.length - 1) * GAP) / cols.length;
            lh = (H - PADY - top) / longest(cols); p = Math.min(.58f * lh / 7, w / 125);
        }
        static float longest(int[][] cols) { float m = 0; for (int[] c : cols) { float n = 0; for (int k : c) n += SIZE[k]; m = Math.max(m, n); } return m; }
        /** As few columns as leave type that is large enough to read. */
        static Plan of(float w, float h, boolean owned) {
            float u = Math.min(w, h) / SIDE; Plan best = null;
            for (int[][] c : COLUMNS) { Plan t = new Plan(w / u, h / u, c, owned); if (best == null || best.p < .9f && t.p > best.p) best = t; }
            return best;
        }
        /** The top left corner of a subject. */
        float[] at(int subject) {
            for (int i = 0; i < cols.length; i++) { float y = top; for (int k : cols[i]) { if (k == subject) return new float[]{PADX + i * (w + GAP), y}; y += SIZE[k] * lh; } }
            throw new IllegalArgumentException();
        }
        /** The right edge, the top of the digits and the type size of clock i. */
        float[] clock(int i) { float[] a = at(5); float s = 13.5f * p; return new float[]{a[0] + w, a[1] + (HEAD + TALL * (i + .5f)) * lh - s * .35f, s}; }
    }

    private final Dot g; private final Data d; private final Plan a; private final boolean still;
    private float x, y; // where the next line goes

    private Sheet(Dot g, Data d, Plan a, boolean still) { this.g = g; this.d = d; this.a = a; this.still = still; }

    static Bitmap paint(Data d, int w, int h, boolean still, boolean ground) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b);
        Plan a = Plan.of(w, h, d.owned()); float u = Math.min(w, h) / SIDE; c.scale(u, u);
        Sheet s = new Sheet(new Dot(c, a.W, a.H, d.look), d, a, still);
        if (d.owned()) s.owner();
        s.battery(); s.storage(); s.ram(); s.location(); s.weather(); s.time();
        d.look.under(b, u, 28 * u, ground, d.frame);
        return b;
    }

    private void owner() {
        float h = a.top - PADY, r = h / 2 - 4, x = PADX, cy = PADY + r + 1;
        if (d.face != null) { g.photo(d.face, x + r + 1, cy, r); x += 2 * r + 14; }
        if (d.owner.isEmpty()) return;
        float w = a.W - PADX - x, p = Math.max(1.3f, Math.min(h / 24, w / Math.max(1, g.ownWidth(d.owner, 1)))), q = Math.min(1.2f, h / 50), y = cy - (7 * q + 6 + 7 * p) / 2;
        g.text("OWNER", x, y, q, HOT, -1); g.own(d.owner, x, y + 7 * q + 6, p, FG, w + p);
    }

    /** The heading of a subject. note: a few dim words at the right, where they fit; null for the light that says "live". */
    private void head(int k, String note) {
        float[] at = a.at(k); x = at[0]; y = at[1]; float p = a.p * 1.12f, t = y + HEAD * a.lh - 7 * p - (a.lh - 7 * a.p) / 2, n = (NAME[k].length() + 3) * 6 * p;
        g.text(String.format(Locale.US, "%02d", k + 1), x, t, p, HOT, -1); g.text(NAME[k], x + 18 * p, t, p, FG, -1);
        if (note == null) g.dot(x + a.w - 3 * a.p, t + 3.5f * p, 2.6f * a.p, HOT);
        else if (n + Dot.width(note, a.p * .9f) < a.w) g.text(note, x + a.w, t + .7f * a.p, a.p * .9f, DIM, 1);
        y += HEAD * a.lh; g.line(x, y, x + a.w, y, .9f, 0xFF606163);
    }

    private void row(String label, String value) { row(label, value, -1, false); }

    /** A line: the label at the left, the value at the right. '!' in front makes the value hot, what follows '|' is hot too. share: a bar between them, from 0 to 1. */
    private void row(String label, String value, float share, boolean full) {
        float p = a.p, t = y + (a.lh - 7 * p) / 2, r = x + a.w, room = a.w - Dot.width(label, p) - 7 * p;
        g.text(label, x, t, p, 0xFFA2A2A0, -1);
        boolean hot = value.startsWith("!"); if (hot) value = value.substring(1);
        int cut = value.indexOf('|'); String tail = cut < 0 ? "" : value.substring(cut + 1), all = cut < 0 ? value : value.substring(0, cut) + tail;
        float q = Math.max(.72f * p, Math.min(p, p * room / Math.max(1, g.ownWidth(all, p)))), w = Math.min(room, g.ownWidth(all, q)), v = t + (p - q) * 3.5f;
        if (cut < 0) g.own(value, r - w, v, q, hot ? HOT : FG, room + q); else { g.text(value.substring(0, cut), r - w, v, q, FG, -1); g.text(tail, r, v, q, HOT, 1); }
        float x0 = x + 74 * p, x1 = r - Math.max(62 * p, w + 7 * p); // the bars of all lines start and end together, unless a value is very long
        if (share >= 0 && x1 - x0 > 30 * p) {
            int n = Math.round((x1 - x0) / (3.5f * p)), k = share == 0 ? 0 : Math.max(1, Math.round(Math.min(1, share) * n)); float st = (x1 - x0) / n;
            for (int i = 0; i < n; i++) for (int j = -1; j <= 1; j += 2) g.dot(x0 + (i + .5f) * st, y + a.lh / 2 + j * st / 2, st * .37f, i >= k ? FAINT : full || i == k - 1 ? HOT : FG);
        }
        end(a.lh);
    }

    private void end(float h) { y += h; g.line(x, y, x + a.w, y, .6f, 0xFF2D2E30); }

    private static float share(long used, long all) { return all > 0 ? (float) used / all : 0; }
    private void used(String label, long used, long all) { float s = share(used, all); row(label, (s > .9f ? "!" : "") + Cards.gb(used) + "/" + Cards.gb(all), s, s > .9f); }

    private void battery() {
        head(0, d.charging && d.toFullMs > 0 ? "FULL IN " + Cards.dur(d.toFullMs) : "");
        boolean low = d.pct >= 0 && d.pct <= 20 && !d.charging;
        row("LEVEL", d.pct < 0 ? "--" : (low ? "!" : "") + d.pct + "%", Math.max(0, d.pct) / 100f, low);
        String flow = d.ma == 0 ? "" : (d.ma > 0 ? " +" : " ") + d.ma + "MA";
        row("STATUS", (d.full ? "!FULL" : d.charging ? "!CHARGING" : d.plugged ? "NOT CHARGING" : low ? "!DISCHARGING" : "DISCHARGING") + flow);
        row("VOLTAGE", Cards.volt(d.mv));
        row("INPUT VOLTS", !d.plugged ? "NONE" : d.inMv > 0 ? Cards.volt(d.inMv) : "ON");
        row("OUTPUT VOLTS", d.plugged ? "NONE" : Cards.volt(d.mv));
        String h = switch (d.health) { case 2 -> "GOOD"; case 3 -> "!HOT"; case 4 -> "!DEAD"; case 5 -> "!OVER VOLTAGE"; case 6 -> "!FAILED"; case 7 -> "!COLD"; default -> ""; };
        row("HEALTH", h.isEmpty() && d.healthPct <= 0 ? "--" : (h + (d.healthPct > 0 ? " " + d.healthPct + "%" : "")).trim());
        row("FULL CAPACITY", d.design > 0 ? d.design + " MAH" : "--");
        row("CHARGE NOW", d.nowMah > 0 ? d.nowMah + " MAH" : "--");
        row("TEMPERATURE", (d.tempC10 >= 420 ? "!" : "") + String.format(Locale.US, "%.1f°C", d.tempC10 / 10f));
    }

    private void storage() {
        head(1, "USED/TOTAL");
        used("ALL STORAGE", d.diskUsed + (d.sdOk ? d.sdUsed : 0), d.diskAll + (d.sdOk ? d.sdAll : 0));
        used("INTERNAL", d.diskUsed, d.diskAll);
        if (d.sdOk) used("EXTERNAL", d.sdUsed, d.sdAll); else row("EXTERNAL", "NO SD CARD");
    }

    private void ram() {
        head(2, "USED/TOTAL");
        used("RAM", d.ramUsed, d.ramAll);
        if (d.swapAll > 0) row("EXTENDED RAM", Cards.gb(d.swapUsed) + "/" + Cards.gb(d.swapAll), share(d.swapUsed, d.swapAll), false); else row("EXTENDED RAM", "NONE");
        boolean warm = d.thermal > 0 || d.tempC10 >= 420;
        row("DEVICE TEMP", (warm ? "!" : "") + String.format(Locale.US, "%.1f°C", d.tempC10 / 10f) + (d.thermal >= 3 ? " HOT" : warm ? " WARM" : " OK"));
    }

    /** How old a reading is, null while it is live. */
    private String age(long at) { return at == 0 ? "" : d.live ? null : d.now - at > 90000 ? Cards.dur(d.now - at - 59999) + " AGO" : ""; }

    private void location() {
        Sense.Last s = d.s; boolean fix = d.mayLocate && s.fixAt > 0, named = fix && d.placesOn && s.placeAt > 0 && Online.metres(s.lat, s.lon, s.placeLat, s.placeLon) < 2000;
        head(3, fix ? age(s.fixAt) : d.live ? null : "");
        row("PLACE", !d.mayLocate ? "!TAP TO ALLOW" : !fix ? d.live ? "!SEARCHING" : "!TAP TO START" : !d.placesOn ? "NAMES ARE OFF" : !named ? "FINDING NAME" : s.place.isEmpty() ? "NO NAME HERE" : s.place);
        boolean near = named && !s.near.isEmpty();
        row(near ? "NEAR " + (s.nearM < 1000 ? s.nearM + "M" : String.format(Locale.US, "%.1fKM", s.nearM / 1000f)) : "NEAREST", near ? s.near : "--");
        row("PIN CODE", named && !s.pin.isEmpty() ? s.pin : "--");
        row("LATITUDE", fix ? String.format(Locale.US, "%.5f°%s", Math.abs(s.lat), s.lat < 0 ? "S" : "N") : "--");
        row("LONGITUDE", fix ? String.format(Locale.US, "%.5f°%s", Math.abs(s.lon), s.lon < 0 ? "W" : "E") : "--");
        row(s.msl || !fix || Double.isNaN(s.alt) ? "ALTITUDE" : "ALTITUDE GPS", !fix || Double.isNaN(s.alt) ? "--" : Math.round(s.alt) + " M");
        boolean faces = d.hasCompass && s.headingAt > 0 && d.now - s.headingAt < 120000;
        row("FACING", !d.hasCompass ? "NO COMPASS" : faces ? "!" + Cards.point(s.heading) + " " + Cards.deg(s.heading) : d.mayLocate ? "TAP TO READ" : "--");
    }

    private void weather() {
        Sense.Last s = d.s; boolean ok = d.weatherOn && s.weatherAt > 0;
        head(4, ok ? age(s.weatherAt) == null ? null : age(s.weatherAt) : "");
        row(a.w < 160 * a.p ? "TEMP" : "TEMPERATURE", !d.weatherOn ? "!TAP TO SET UP" : !ok ? !d.mayLocate ? "!TAP TO ALLOW" : "WAITING" : String.format(Locale.US, "%.1f°C ", s.outTemp) + "|" + (s.trend >= .2f ? "RISING" : s.trend <= -.2f ? "FALLING" : "STEADY"));
        row("SKY", ok ? Online.sky(s.code, s.day) : "--");
        row("CLOUD COVER", ok && s.cloud >= 0 ? s.cloud + "%" : "--");
        row("HUMIDITY", ok ? Math.round(s.outHumid) + "%" : "--");
        row("WIND FROM", ok && s.wind >= 0 ? Cards.point(s.windDir) + " " + Math.round(s.wind) + " KM/H" : "--");
        boolean lux = d.hasLux && s.luxAt > 0 && d.now - s.luxAt < 600000;
        row("LIGHT", !d.hasLux ? "NO SENSOR" : lux ? Cards.lux(s.lux) + " LUX" : ok && d.mayLocate ? "TAP TO READ" : "--");
    }

    private void time() {
        ZonedDateTime t = Instant.ofEpochMilli(d.now).atZone(Cards.IST); Panchang k = Panchang.at(d.now); ZonedDateTime e = Instant.ofEpochMilli(k.ends).atZone(Cards.IST);
        head(5, "TITHI TILL " + (e.toLocalDate().equals(t.toLocalDate()) ? "" : up(e, "EEE ")) + up(e, d.h24 ? "HH:mm" : "h:mm a"));
        for (int i = 0; i < 2; i++) {
            float[] c = a.clock(i); float p = c[2] / 10, h = TALL * a.lh, left = c[0] - (d.h24 ? 8 : 11) * 6 * p;
            // plain type ticks behind these holes on the Home screen
            if (still && d.look.clear > 0) g.digits(up(t.withZoneSameInstant(ZoneId.of(i == 0 ? "Asia/Kolkata" : "GMT")), d.h24 ? "HH:mm:ss" : "hh:mm:ss a"), c[0], c[1], c[2], i == 0 ? FG : 0xFFC8C8C5, 1);
            else if (still) g.text(up(t.withZoneSameInstant(ZoneId.of(i == 0 ? "Asia/Kolkata" : "GMT")), d.h24 ? "HH:mm:ss" : "hh:mm:ss a"), c[0], c[1], p, i == 0 ? FG : 0xFFC8C8C5, 1);
            else if (d.look.clear == 0) g.mesh(left - 2 * p, Math.max(y + .5f, c[1] - 2 * p), c[0] + p, Math.min(y + h - .5f, c[1] + 9 * p), left, c[1], p);
            g.text(i == 0 ? "IST" : "GMT", x, y + (h - 7 * a.p) / 2, a.p, 0xFFA2A2A0, -1);
            end(h);
        }
        row("DAY", up(t, "EEEE")); row("DATE", up(t, "d MMM yyyy"));
        String name = k.half(false) + " " + k.tithi(false), whole = k.month(false) + " " + name;
        row("TITHI", "!" + (Dot.width(whole, a.p) + 40 * a.p < a.w ? whole : name));
    }

    private static String up(ZonedDateTime t, String f) { return t.format(DateTimeFormatter.ofPattern(f, Locale.US)).toUpperCase(Locale.US); }
}
