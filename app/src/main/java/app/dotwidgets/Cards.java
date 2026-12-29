package app.dotwidgets;

import static app.dotwidgets.Dot.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** The faces of the widgets. `still` also paints what moves by itself on the Home screen (hands, countdown). */
final class Cards {
    static final int BATTERY = 0, TREND = 1, DEVICE = 2, FOCUS = 3, TASKS = 4, WATER = 5, NEXT = 6, MONTH = 7, YEAR = 8, MEDIA = 9, CLOCK = 10, NOTE = 11,
        RAM = 12, INTERNAL = 13, SD = 14, VOLTS = 15, TEMP = 16, SUN = 17, HUMID = 18, PLACE = 19, SPEED = 20, COMPASS = 21,
        POWER = 22, DISKS = 23, RAMS = 24, WHERE = 25, WEATHER = 26, TIME = 27, ALL = 28, COUNT = 29;
    /** The order in the app, and so the number on each card. */
    static final int[] ORDER = {POWER, DISKS, RAMS, WHERE, WEATHER, TIME, BATTERY, RAM, INTERNAL, SD, CLOCK, VOLTS, TEMP, SUN, HUMID, PLACE, SPEED, COMPASS, TREND, DEVICE, FOCUS, TASKS, WATER, NEXT, MONTH, YEAR, MEDIA, NOTE};
    static final int MAIN = 6, SENSORS = 18; // where the second and third headings come in ORDER
    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final int[] NUMBER = new int[COUNT];
    static { for (int i = 0; i < ORDER.length; i++) NUMBER[ORDER[i]] = i + 1; }
    static final String[] TITLE = {"BATTERY", "BATTERY TREND", "DEVICE", "FOCUS", "TASKS", "WATER", "NEXT UP", "MONTH", "YEAR", "MEDIA", "CLOCK", "NOTE", "MEMORY", "INTERNAL", "SD CARD", "VOLTAGE", "TEMPERATURE", "SUNLIGHT", "HUMIDITY", "LOCATION", "SPEED", "COMPASS", "BATTERY", "STORAGE", "RAM", "LOCATION", "WEATHER", "TIME", "ALL"};
    /** Where the middle of a card starts and how far above the bottom edge it ends, in units. */
    static final float TOP = 30, FOOT = 38, PAD = 14;

    static Bitmap paint(int kind, Data d, int w, int h, boolean still, boolean ground) {
        if (kind == ALL) return Sheet.paint(d, w, h, still, ground);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        float s = Math.min(w, h) / 160f;
        c.scale(s, s);
        float W = w / s, H = h / s;
        new Cards(new Dot(c, W, H, d.look), d, still).draw(kind);
        d.look.under(b, s, 18 * s, ground, d.frame);
        return b;
    }

    private final Dot g; private final Data d; private final boolean still; private final float W, H, cx, cy, mid;
    private final ZonedDateTime now;

    private Cards(Dot g, Data d, boolean still) {
        this.g = g; this.d = d; this.still = still; W = g.W; H = g.H; cx = W / 2; mid = H - FOOT - TOP; cy = TOP + mid / 2;
        now = Instant.ofEpochMilli(d.now).atZone(ZoneId.systemDefault());
    }

    private int kind;

    private void draw(int kind) {
        this.kind = kind;
        g.text(String.format(Locale.US, "%02d", NUMBER[kind]), PAD, PAD, 1.1f, DIM, -1);
        g.text(TITLE[kind], PAD + 17, PAD, 1.1f, FG, -1);
        switch (kind) {
            case BATTERY -> battery(); case TREND -> trend(); case DEVICE -> device(); case FOCUS -> focus();
            case TASKS -> tasks(); case WATER -> water(); case NEXT -> next(); case MONTH -> month();
            case YEAR -> year(); case MEDIA -> media(); case CLOCK -> clock();
            case RAM -> ram(); case INTERNAL -> internal(); case SD -> sd(); case VOLTS -> volts(); case TEMP -> temp();
            case SUN -> sun(); case HUMID -> humid(); case PLACE -> place(); case SPEED -> speed(); case COMPASS -> compass();
            case POWER -> power(); case DISKS -> disks(); case RAMS -> rams(); case WHERE -> where(); case WEATHER -> weather(); case TIME -> time(); default -> note();
        }
    }

    /** Label over value in the foot of a card. */
    private void stat(String label, String value, float x, int align, int color) {
        g.text(label, x, H - 31, .95f, DIM, align);
        g.text(value, x, H - 21, 1.35f, color, align);
    }

    private void light(int color) { g.dot(W - PAD - 2, PAD + 3.8f, 2.4f, color); }

    static String dur(long ms) {
        long m = Math.max(1, (ms + 59999) / 60000);
        return m < 60 ? m + "M" : m < 1440 ? m / 60 + "H" + (m % 60 > 0 ? " " + m % 60 + "M" : "") : m / 1440 + "D";
    }

    private String time(long ms) {
        return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern(d.h24 ? "HH:mm" : "h:mm", Locale.US));
    }

    private String pct() { return d.pct < 0 ? "--" : d.pct + "%"; }

    private boolean low() { return d.pct >= 0 && d.pct <= 20 && !d.charging; }

    private void battery() {
        float r = Math.min(mid, W - 2 * PAD) / 2 - 1;
        g.ring(cx, cy, r, 60, Math.max(0, d.pct) / 100f, low() ? HOT : FG);
        float p = r / 21f;
        g.text(pct(), cx, cy - 3.5f * p, d.pct == 100 ? p * .86f : p, low() ? HOT : FG, 0);
        if (d.charging || d.full) { g.text(d.full ? "FULL" : "CHARGING", cx, cy + r * .36f, .9f, HOT, 0); light(HOT); }
        else if (low()) g.text("LOW", cx, cy + r * .36f, .9f, HOT, 0);
        stat("TEMP", String.format(Locale.US, "%.1f°C", d.tempC10 / 10f), PAD, -1, FG);
        if (d.charging && d.toFullMs > 0) stat("FULL IN", dur(d.toFullMs), W - PAD, 1, HOT);
        else stat("VOLTS", String.format(Locale.US, "%.2fV", d.mv / 1000f), W - PAD, 1, FG);
    }

    private void trend() {
        g.text(pct(), PAD, TOP, 2.7f, low() ? HOT : FG, -1);
        float top = TOP + 26, base = H - FOOT - 3;
        float step = 5f; int cols = (int) ((W - 2 * PAD) / step), rows = Math.max(4, (int) ((base - top) / 4.4f));
        step = (W - 2 * PAD) / cols;
        int end = (int) (d.now / 60000);
        for (int i = 0; i < cols; i++) {
            int t = end - (int) ((cols - 1 - i) * 1440L / (cols - 1)), v = -1;
            for (int[] e : d.log) { if (e[0] <= t) v = e[1]; else break; }
            if (i == cols - 1) v = d.pct;
            int k = v < 0 ? 0 : Math.max(1, Math.round(v / 100f * rows));
            for (int j = 0; j < rows; j++)
                if (j == 0 || j < k) g.dot(PAD + (i + .5f) * step, base - j * 4.4f, 1.55f, j >= k ? FAINT : i == cols - 1 ? HOT : j >= k - 1 ? FG : 0xFF77787A);
        }
        float r = d.rate();
        stat("LAST", "24H", PAD, -1, FG);
        String s = Math.abs(r) < .05f ? (d.log.size() < 4 ? "LEARNING" : "STEADY") : String.format(Locale.US, "%+.1f%%/H", r);
        g.pill(s, W - PAD, H - 21, r < 0 || Math.abs(r) < .05f ? FG : HOT);
    }

    static String gb(long b) { float v = b / 1e9f; return v < 10 ? String.format(Locale.US, "%.1fG", v) : Math.round(v) + "G"; }

    private void device() {
        float share = d.diskAll > 0 ? (float) d.diskUsed / d.diskAll : 0, ram = d.ramAll > 0 ? (float) d.ramUsed / d.ramAll : 0;
        float r = Math.min(mid, W - 2 * PAD) / 2 - 1;
        g.ring(cx, cy, r, 60, share, FG);
        g.text(Math.round(share * 100) + "%", cx, cy - r * .3f, r / 24f, FG, 0);
        g.text("STORAGE", cx, cy + r * .2f, .9f, DIM, 0);
        stat("FREE", gb(d.diskAll - d.diskUsed), PAD, -1, share > .9f ? HOT : FG);
        stat("MEMORY", Math.round(ram * 100) + "%", W - PAD, 1, ram > .9f ? HOT : FG);
    }

    private void focus() {
        boolean on = d.focusing();
        if (!on || still) {
            long left = on ? (d.focusEnd - d.now) / 1000 : d.focusMin * 60L;
            g.text(String.format(Locale.US, "%02d:%02d", left / 60, left % 60), PAD, TOP, 2.7f, FG, -1);
        }
        float top = TOP + 24, h = H - FOOT - top, r = Math.min(h / 2, 40) - 1, y = top + h / 2;
        for (int i = 0; i < 36; i++) { double a = i * Math.PI / 18; g.dot(cx + r * (float) Math.cos(a), y + r * (float) Math.sin(a), 1.1f, FG); }
        float e = r * .36f, u = r * .09f;
        for (int k = -1; k <= 1; k += 2) for (int i = -1; i <= 1; i++) g.dot(cx + k * e + i * u * 1.3f, y - r * .1f, u * .6f, on ? HOT : DIM);
        for (int i = -2; i <= 2; i++) g.dot(cx + i * u * 1.6f, y + r * .42f - (on ? 0 : Math.abs(i) * u * .7f), u * .5f, on ? FG : DIM);
        for (float x = PAD; x <= W - PAD; x += 3.6f) {
            if (Math.abs(x - cx) < r + 5) continue;
            int n = on ? 1 + Math.abs((int) (Math.sin(x * 1.7) * 3 + Math.sin(x * .53) * 3)) : 1;
            for (int j = 0; j < n; j++) g.dot(x, y + (j - (n - 1) / 2f) * 3.4f, 1f, on && x < cx ? HOT : on ? FG : FAINT);
        }
        stat("LENGTH", d.focusMin + "M", PAD, -1, on ? DIM : FG);
        stat("TODAY", "" + d.sessions, (W - 17) / 2, 0, FG);
        g.pill(on ? "STOP" : "START", W - PAD, H - 21, HOT);
        if (on) light(HOT);
    }

    private void tasks() {
        int n = d.tasks.size(), done = 0;
        for (Store.Task t : d.tasks) if (t.done) done++;
        if (n == 0) {
            g.text("NO TASKS", cx, cy - 12, 1.6f, FG, 0); g.text("TAP TO ADD", cx, cy + 8, 1.1f, HOT, 0);
        }
        List<Store.Task> rows = Store.rows(d.tasks);
        float rh = mid / 4;
        for (int i = 0; i < rows.size(); i++) {
            Store.Task t = rows.get(i);
            float y = TOP + rh * (i + .5f), x = PAD + 6;
            if (i > 0) g.line(x, y - rh + 6.5f, x, y - 6.5f, .7f, rows.get(i - 1).done ? DIM : FAINT);
            if (t.done) { g.dot(x, y, 6, HOT); g.line(x - 2.6f, y + .2f, x - .7f, y + 2.1f, 1.3f, 0xFFFFFFFF); g.line(x - .7f, y + 2.1f, x + 2.8f, y - 1.9f, 1.3f, 0xFFFFFFFF); }
            else g.circle(x, y, 5.6f, .9f, DIM);
            g.own(t.text, x + 13, y - 4.2f, 1.2f, t.done ? DIM : FG, W - PAD - x - 13);
        }
        stat("DONE", done + "/" + n, PAD, -1, FG);
        if (n > 0) g.text(Math.round(100f * done / n) + "%", W - PAD, H - 25.5f, 1.9f, HOT, 1);
    }

    private static final String[] DROP = {"     #     ", "     #     ", "    ###    ", "    ###    ", "   #####   ", "  #######  ", " ######### ", " ######### ", "###########", "###########", "###########", " ######### ", "  #######  ", "    ###    "};

    private void water() {
        float r = Math.min(mid, W - 2 * PAD) / 2 - 1;
        int k = Math.min(d.water, d.goal), per = Math.max(3, 60 / d.goal);
        for (int i = 0; i < d.goal; i++) for (int j = 0; j < per - 1; j++) {
            double a = 2 * Math.PI * (i + (j + .5) / per) / d.goal;
            for (int q = 0; q < 2; q++) { float rr = r - q * r * .09f; g.dot(cx + rr * (float) Math.sin(a), cy - rr * (float) Math.cos(a), r * .028f, i >= k ? FAINT : i == k - 1 ? HOT : FG); }
        }
        // the drop fills with the day
        String[] a = new String[DROP.length];
        int empty = Math.round(DROP.length * (1 - (float) k / d.goal));
        for (int i = 0; i < a.length; i++) a[i] = i < empty ? DROP[i].replace('#', '.') : DROP[i];
        g.art(a, cx, cy, r * .074f, FG);
        g.circle(PAD + 10, H - 21, 10, .8f, 0xFF5A5B5C); g.text("-", PAD + 10, H - 26.2f, 1.5f, d.water > 0 ? FG : FAINT, 0);
        g.text(d.water + "/" + d.goal, cx, H - 32, 1.7f, FG, 0);
        g.text(k >= d.goal ? "GOAL MET" : "GLASSES", cx, H - 16, .95f, k >= d.goal ? HOT : DIM, 0);
        g.circle(W - PAD - 10, H - 21, 10, 1f, HOT); g.text("+", W - PAD - 10, H - 26.2f, 1.5f, HOT, 0);
    }

    private void next() {
        if (!d.calendarOk || d.events.isEmpty()) {
            g.text(d.calendarOk ? "ALL CLEAR" : "CALENDAR", cx, cy - 12, 1.6f, FG, 0);
            g.text(d.calendarOk ? "NEXT 7 DAYS" : "TAP TO ALLOW", cx, cy + 8, 1.1f, d.calendarOk ? DIM : HOT, 0);
            return;
        }
        Data.Event e = d.events.get(0);
        boolean live = e.begin <= d.now;
        g.text(time(e.begin), PAD, TOP, 2.7f, FG, -1);
        if (live) light(HOT);
        lines(e.title, PAD, W - 2 * PAD, TOP + 27, 1.3f, 12, Math.max(1, (int) ((mid - 45) / 12)), FG);
        String when = live ? "NOW, " + dur(e.end - d.now) + " LEFT" : "IN " + dur(e.begin - d.now);
        g.text(when, PAD, H - FOOT - 11, 1.1f, HOT, -1);
        if (d.events.size() > 1) {
            Data.Event n = d.events.get(1);
            LocalDate day = Instant.ofEpochMilli(n.begin).atZone(ZoneId.systemDefault()).toLocalDate();
            String t = (day.equals(now.toLocalDate()) ? "" : day.format(DateTimeFormatter.ofPattern("EEE ", Locale.US)).toUpperCase(Locale.US)) + time(n.begin);
            g.text("THEN " + t, PAD, H - 31, .95f, DIM, -1);
            g.own(n.title, PAD, H - 20.5f, 1.15f, 0xFFC8C8C5, W - 2 * PAD);
        } else g.text("NOTHING AFTER", PAD, H - 24, .95f, DIM, -1);
    }

    private void month() {
        LocalDate t = now.toLocalDate(), first = t.withDayOfMonth(1);
        int start = java.time.temporal.WeekFields.of(Locale.getDefault()).getFirstDayOfWeek().getValue();
        int lead = (first.getDayOfWeek().getValue() - start + 7) % 7, len = t.lengthOfMonth(), weeks = (lead + len + 6) / 7;
        g.text(t.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)).toUpperCase(Locale.US), W - PAD, PAD, 1.1f, HOT, 1);
        float cw = (W - 2 * PAD) / 7, top = TOP + 3, rh = (H - PAD - top) / (weeks + 1);
        for (int i = 0; i < 7; i++) g.text("" + "MTWTFSS".charAt((start - 1 + i) % 7), PAD + cw * (i + .5f), top + rh / 2 - 3.5f, 1f, DIM, 0);
        for (int k = 1; k <= len; k++) {
            int at = lead + k - 1; float x = PAD + cw * (at % 7 + .5f), y = top + rh * (at / 7 + 1.5f);
            boolean today = k == t.getDayOfMonth();
            if (today) g.dot(x, y, Math.min(cw, rh) * .52f, HOT);
            g.text("" + k, x, y - 4, 1.14f, today ? 0xFFFFFFFF : k < t.getDayOfMonth() ? 0xFF6F7072 : FG, 0);
        }
    }

    private void year() {
        int len = now.toLocalDate().lengthOfYear(), day = now.getDayOfYear();
        float w = W - 2 * PAD, h = mid - 2, step = (float) Math.sqrt(w * h / len);
        int cols = Math.max(1, (int) (w / step));
        while ((len + cols - 1) / cols * (w / cols) > h) cols++;
        step = w / cols;
        float y0 = TOP + (mid - (len + cols - 1) / cols * step) / 2;
        for (int i = 0; i < len; i++) g.dot(PAD + (i % cols + .5f) * step, y0 + (i / cols + .5f) * step, step * (i == day - 1 ? .46f : .32f), i == day - 1 ? HOT : i < day ? FG : FAINT);
        stat("" + now.getYear(), Math.round(100f * day / len) + "%", PAD, -1, FG);
        stat("DAYS LEFT", "" + (len - day), W - PAD, 1, HOT);
    }

    private void media() {
        float r = Math.min(mid, W - 2 * PAD) / 2;
        for (int k = 2; k <= 9; k++) {
            float q = r * k / 9.4f; int n = 10 + k * 5;
            for (int i = 0; i < n; i++) {
                double a = 2 * Math.PI * i / n;
                boolean lit = !d.music || Math.sin(a * 3 + k * 1.1) + Math.sin(a * 5 - k) > -.5;
                g.dot(cx + q * (float) Math.sin(a), cy - q * (float) Math.cos(a), r * (.032f - k * .0012f), !d.music ? 0xFF6A6B6D : lit ? FG : FAINT);
            }
        }
        g.dot(cx, cy, r * .07f, HOT);
        if (d.music) light(HOT);
        float y = H - 21, a = PAD + 14, b = W - PAD - 14;
        g.tri(a + 1, y, 9, -1, FG); g.line(a - 6, y - 4.5f, a - 6, y + 4.5f, 1.6f, FG);
        g.tri(b - 1, y, 9, 1, FG); g.line(b + 6, y - 4.5f, b + 6, y + 4.5f, 1.6f, FG);
        g.circle(cx, y, 13, 1.1f, HOT);
        if (d.music) { g.line(cx - 3, y - 4.5f, cx - 3, y + 4.5f, 2, HOT); g.line(cx + 3, y - 4.5f, cx + 3, y + 4.5f, 2, HOT); }
        else g.tri(cx + .5f, y, 10, 1, HOT);
    }

    private void clock() {
        if (still) {
            float r = mid / 2;
            for (int i = 0; i < 60; i++) { double a = i * Math.PI / 30; g.dot(cx + r * .92f * (float) Math.sin(a), cy - r * .92f * (float) Math.cos(a), r * (i % 5 == 0 ? .028f : .018f), i % 5 == 0 ? FG : 0xFF666666); }
            double m = now.getMinute() / 60.0, h = (now.getHour() % 12 + m) / 12;
            for (int i = 0; i < 7; i++) g.dot(cx + i * r * .07f * (float) Math.sin(h * 2 * Math.PI), cy - i * r * .07f * (float) Math.cos(h * 2 * Math.PI), r * .034f, FG);
            for (int i = 0; i < 11; i++) g.dot(cx + i * r * .07f * (float) Math.sin(m * 2 * Math.PI), cy - i * r * .07f * (float) Math.cos(m * 2 * Math.PI), r * .028f, HOT);
        }
        stat(now.format(DateTimeFormatter.ofPattern("EEEE", Locale.US)).toUpperCase(Locale.US), now.format(DateTimeFormatter.ofPattern("d MMM", Locale.US)).toUpperCase(Locale.US), PAD, -1, FG);
        stat("BATTERY", pct(), W - PAD, 1, low() ? HOT : FG);
    }

    private void note() {
        if (d.note.trim().isEmpty()) { g.text("EMPTY", cx, cy - 6, 1.6f, FG, 0); g.text("TAP TO WRITE", cx, cy + 14, 1.1f, HOT, 0); return; }
        lines(d.note.trim(), PAD, W - 2 * PAD, TOP + 2, 1.35f, 14, Math.max(1, (int) ((H - PAD - TOP) / 14)), FG);
    }

    // ---- device and sensors

    private void hint(String a, String b) { g.text(a, cx, cy - 12, 1.6f, FG, 0); g.text(b, cx, cy + 8, 1.1f, HOT, 0); }

    /** At the top right: a light while live, else how old the reading is. */
    private void age(long at) { age(at, d.live); }
    private void age(long at, boolean live) {
        if (live) { light(HOT); return; }
        if (at > 0 && d.now - at > 90000) { String t = dur(d.now - at - 59999); g.text(t + (Dot.width(TITLE[kind], 1.1f) + Dot.width(t + " AGO", 1f) + 54 < W ? " AGO" : ""), W - PAD, PAD, 1f, DIM, 1); }
    }

    private static String size(long b) { return b >= 1e12 ? String.format(Locale.US, "%.1fT", b / 1e12) : gb(b); }

    private void ram() {
        float share = d.ramAll > 0 ? (float) d.ramUsed / d.ramAll : 0;
        g.text(Math.round(share * 100) + "%", PAD, TOP, 2.7f, share > .9f ? HOT : FG, -1);
        float top = TOP + 27, h = H - FOOT - 3 - top, w = W - 2 * PAD; int cols = Math.max(8, Math.round(w / 6.6f)); float st = w / cols; int rows = Math.max(3, (int) (h / st)), n = cols * rows, k = Math.round(share * n);
        float y0 = top + (h - rows * st) / 2;
        for (int i = 0; i < n; i++) { int x = i / rows, y = rows - 1 - i % rows; g.dot(PAD + (x + .5f) * st, y0 + (y + .5f) * st, st * .34f, i >= k ? FAINT : i >= k - rows ? HOT : FG); }
        stat("USED", gb(d.ramUsed), PAD, -1, FG); stat("FREE", gb(d.ramAll - d.ramUsed), W - PAD, 1, FG);
    }

    private void internal() {
        float share = d.diskAll > 0 ? (float) d.diskUsed / d.diskAll : 0, r = Math.min(mid, W - 2 * PAD) / 2 - 1;
        g.ring(cx, cy, r, 60, share, FG);
        g.text(Math.round(share * 100) + "%", cx, cy - r * .3f, r / 24f, share > .9f ? HOT : FG, 0); g.text("USED", cx, cy + r * .2f, .9f, DIM, 0);
        stat("FREE", size(d.diskAll - d.diskUsed), PAD, -1, share > .9f ? HOT : FG); stat("TOTAL", size(d.diskAll), W - PAD, 1, FG);
    }

    private void sd() {
        float share = d.sdOk && d.sdAll > 0 ? (float) d.sdUsed / d.sdAll : 0, st = Math.min(mid / 20, (W - 2 * PAD) / 30); int cols = 14, rows = 18, full = d.sdOk ? Math.max(1, Math.round(share * rows)) : 0;
        float x0 = W - PAD - cols * st, y0 = cy - rows * st / 2;
        for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
            if (i + j < 4 || j >= 2 && j <= 4 && i >= 4 && i % 3 == 1) continue; // the cut corner and the contacts
            int up = rows - 1 - j;
            g.dot(x0 + (i + .5f) * st, y0 + (j + .5f) * st, st * .36f, up >= full ? FAINT : up == full - 1 ? HOT : FG);
        }
        if (!d.sdOk) { g.text("NO", PAD, cy - 13, 1.8f, FG, -1); g.text("CARD", PAD, cy + 4, 1.8f, FG, -1); g.text("INSERT AN SD CARD", PAD, H - 24, .95f, DIM, -1); return; }
        g.text(Math.round(share * 100) + "%", PAD, cy - 12, 2.3f, share > .9f ? HOT : FG, -1); g.text("USED", PAD, cy + 9, .95f, DIM, -1);
        stat("FREE", size(d.sdAll - d.sdUsed), PAD, -1, share > .9f ? HOT : FG); stat("TOTAL", size(d.sdAll), W - PAD, 1, FG);
    }

    /** An arc over the top, 0 at the lower left. */
    private void gauge(float x, float y, float r, float share) {
        int n = 41, k = Math.round(Math.max(0, Math.min(1, share)) * (n - 1));
        for (int i = 0; i < n; i++) { double a = Math.toRadians(-120 + 240.0 * i / (n - 1)); for (int j = 0; j < 3; j++) { float q = r - j * r * .08f; g.dot(x + q * (float) Math.sin(a), y - q * (float) Math.cos(a), r * .027f, i > k ? FAINT : i >= k - 1 ? HOT : FG); } }
    }

    private void volts() {
        float r = Math.min(mid * .62f, (W - 2 * PAD) / 2 - 1), y = TOP + r + (mid - r * 1.55f) / 2;
        gauge(cx, y, r, (d.mv - 3000) / 1500f);
        g.text(String.format(Locale.US, "%.2f", d.mv / 1000f), cx, y - r * .24f, r / 21f, FG, 0); g.text("VOLTS", cx, y + r * .27f, .95f, DIM, 0);
        String h = switch (d.health) { case 2 -> "GOOD"; case 3 -> "HOT"; case 4 -> "DEAD"; case 5 -> "OVER V"; case 6 -> "FAILED"; case 7 -> "COLD"; default -> "--"; };
        stat("CELL TEMP", String.format(Locale.US, "%.1f°C", d.tempC10 / 10f), PAD, -1, FG); stat("HEALTH", h, W - PAD, 1, d.health > 2 ? HOT : FG);
    }

    private boolean outside() { return d.weatherOn && d.s.weatherAt > 0; }

    private void temp() {
        boolean own = d.hasT && d.s.tempAt > 0, out = !own && outside();
        float t = own ? d.s.temp : out ? d.s.outTemp : d.tempC10 / 10f;
        age(own ? d.s.tempAt : out ? d.s.weatherAt : 0, d.live && own);
        String v = t <= -10 || t >= 100 ? "" + Math.round(t) : String.format(Locale.US, "%.1f", t);
        g.text(v + "°", PAD, cy - 15, 2.7f, FG, -1); g.text(own ? "AIR" : out ? "OUTSIDE" : "BATTERY", PAD, cy + 10, 1.1f, HOT, -1);
        // a thermometer, -10 to 50
        float st = Math.min(mid / 21, 5), x = W - PAD - 4 * st; int rows = 14, k = Math.round(Math.max(0, Math.min(1, (t + 10) / 60)) * rows); float y0 = cy - 10 * st;
        for (int i = 0; i < rows; i++) for (int j = -1; j <= 1; j++) g.dot(x + j * st, y0 + (rows - 1 - i + .5f) * st, st * .37f, i < k ? HOT : FAINT);
        for (int j = 0; j < 6; j++) for (int i = -3; i <= 3; i++) if (Math.abs(i) + Math.abs(j - 2.5f) * 1.2f <= 4.2f) g.dot(x + i * st, y0 + (rows + j + .5f) * st, st * .37f, HOT);
        for (int i = 1; i < rows; i += 3) g.dot(x - 3 * st, y0 + (i + .5f) * st, st * .25f, DIM);
        stat("BATTERY", String.format(Locale.US, "%.1f°C", d.tempC10 / 10f), PAD, -1, FG);
        if (out) stat("FEELS", Math.round(d.s.feels) + "°C", W - PAD, 1, FG); else if (!own) stat("OUTSIDE", d.weatherOn ? "WAITING" : "TAP", W - PAD, 1, HOT);
    }

    static String lux(float v) { return v >= 10000 ? Math.round(v / 1000) + "K" : v >= 1000 ? String.format(Locale.US, "%.1fK", v / 1000) : "" + Math.round(v); }

    private void sun() {
        age(d.s.luxAt);
        float r = Math.min(mid, W - 2 * PAD) / 2 - 1; boolean has = d.hasLux && d.s.luxAt > 0;
        // each ray is lit outwards; full sun is about 100,000 lux, a room 100 to 500
        double share = has ? Math.min(1, Math.log10(1 + d.s.lux) / 5) : 0; int k = (int) Math.round(share * 7);
        for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12; for (int j = 0; j < (i % 2 == 0 ? 7 : 5); j++) { float q = r * (.55f + j * .073f); g.dot(cx + q * (float) Math.sin(a), cy - q * (float) Math.cos(a), r * .03f, j >= k ? FAINT : j == k - 1 ? HOT : FG); } }
        for (int i = 0; i < 40; i++) { double a = i * Math.PI / 20; g.dot(cx + r * .47f * (float) Math.sin(a), cy - r * .47f * (float) Math.cos(a), r * .02f, DIM); }
        String v = !d.hasLux ? "--" : has ? lux(d.s.lux) : "TAP";
        g.text(v, cx, cy - r * .16f, r / 34f, has ? FG : HOT, 0); g.text("LUX", cx, cy + r * .13f, r / 58f, DIM, 0);
        long[] t = d.s.fixAt > 0 ? Sense.sun(d.s.lat, d.s.lon, now) : null;
        stat("SUNRISE", t == null ? "--:--" : time(t[0]), PAD, -1, FG); stat("SUNSET", t == null ? "--:--" : time(t[1]), W - PAD, 1, FG);
        if (outside() && W > 200) { g.text("UV", W - PAD, cy - 11, .95f, DIM, 1); g.text("" + Math.round(d.s.uv), W - PAD, cy, 2f, d.s.uv >= 6 ? HOT : FG, 1); }
    }

    private void humid() {
        boolean own = d.hasH && d.s.humidAt > 0;
        if (!own && !outside()) { hint(d.weatherOn ? "WAITING" : "NO READING", d.weatherOn ? "FOR WEATHER" : "TAP TO SET UP"); return; }
        float h = own ? d.s.humid : d.s.outHumid, t = own && d.hasT && d.s.tempAt > 0 ? d.s.temp : outside() ? d.s.outTemp : Float.NaN;
        age(own ? d.s.humidAt : d.s.weatherAt, d.live && own);
        g.text(Math.round(h) + "%", PAD, TOP, 2.7f, FG, -1); g.text(own ? "AIR" : "OUTSIDE", W - PAD, TOP + 6, 1f, DIM, 1);
        float top = TOP + 25, base = H - FOOT - 3, st = 5; int cols = (int) ((W - 2 * PAD) / st), rows = Math.max(3, (int) ((base - top) / st)); st = (W - 2 * PAD) / cols;
        for (int i = 0; i < cols; i++) { double y = h / 100 * (rows - 1.5) + Math.sin(i * .55) * .9 + .5; int k = (int) Math.max(1, Math.min(rows, Math.round(y))); for (int j = 0; j < rows; j++) g.dot(PAD + (i + .5f) * st, base - j * st, 1.6f, j >= k ? 0xFF26282A : j == k - 1 ? HOT : j == k - 2 ? FG : 0xFF85868A); }
        stat("DEW POINT", Float.isNaN(t) ? "--" : Math.round(dew(t, h)) + "°C", PAD, -1, FG); stat("AIR IS", h < 30 ? "DRY" : h <= 60 ? "COMFY" : "HUMID", W - PAD, 1, h < 30 || h > 60 ? HOT : FG);
    }

    static double dew(double t, double h) { double a = Math.log(Math.max(1, h) / 100) + 17.625 * t / (243.04 + t); return 243.04 * a / (17.625 - a); }

    private boolean noPlace() {
        if (!d.mayLocate) hint("LOCATION", "TAP TO ALLOW"); else if (d.s.fixAt == 0) hint(d.live ? "SEARCHING" : "NO FIX YET", d.live ? "BEST OUTDOORS" : "TAP TO START"); else return false;
        if (d.live) light(HOT);
        return true;
    }

    private String alt() { return Double.isNaN(d.s.alt) ? "--" : Math.round(d.s.alt) + "M"; }

    private void place() {
        if (noPlace()) return;
        age(d.s.fixAt);
        float p = Math.min(1.95f, (W - 2 * PAD) / 66f), step = mid / 2, y = TOP + (step - 25) / 2;
        g.text("LATITUDE", PAD, y, .95f, DIM, -1); g.text(String.format(Locale.US, "%.5f°%s", Math.abs(d.s.lat), d.s.lat < 0 ? "S" : "N"), PAD, y + 10, p, FG, -1);
        g.text("LONGITUDE", PAD, y + step, .95f, DIM, -1); g.text(String.format(Locale.US, "%.5f°%s", Math.abs(d.s.lon), d.s.lon < 0 ? "W" : "E"), PAD, y + step + 10, p, FG, -1);
        stat(d.s.msl || Double.isNaN(d.s.alt) ? "ALTITUDE" : "ALT (GPS)", alt(), PAD, -1, HOT); stat("WITHIN", d.s.acc < 0 ? "--" : Math.round(d.s.acc) + "M", W - PAD, 1, FG);
    }

    static String point(float deg) { return new String[]{"N", "NE", "E", "SE", "S", "SW", "W", "NW"}[Math.round(deg / 45) % 8]; }
    static String deg(float v) { return Math.round(v) % 360 + "°"; }

    private void speed() {
        if (noPlace()) return;
        age(d.s.fixAt);
        // an old speed is no speed
        boolean fresh = d.now - d.s.fixAt < 15000; int v = Math.round(d.s.speed * 3.6f), top = v <= 60 ? 60 : v <= 120 ? 120 : v <= 240 ? 240 : 1000;
        float r = Math.min(mid * .62f, (W - 2 * PAD) / 2 - 1), y = TOP + r + (mid - r * 1.55f) / 2;
        gauge(cx, y, r, fresh ? v / (float) top : 0);
        g.text(fresh ? "" + v : "--", cx, y - r * .28f, r / 16f, FG, 0); g.text("KM/H", cx, y + r * .32f, .95f, DIM, 0);
        boolean move = fresh && d.s.bearing >= 0, turn = !move && d.now - d.s.headingAt < 15000; float b = move ? d.s.bearing : d.s.heading;
        stat("HEADING", move || turn ? point(b) + " " + deg(b) : "--", PAD, -1, move ? HOT : FG); stat("ALTITUDE", alt(), W - PAD, 1, FG);
    }

    private void compass() {
        if (!d.hasCompass) { hint("NO COMPASS", "IN THIS PHONE"); return; }
        if (d.s.headingAt == 0) { hint(d.live ? "READING" : "COMPASS", d.live ? "HOLD STILL" : "TAP TO START"); if (d.live) light(HOT); return; }
        age(d.s.headingAt);
        float r = Math.min(mid, W - 2 * PAD) / 2 - 4, h = d.s.heading;
        for (int i = 0; i < 72; i++) { double a = Math.toRadians(i * 5 - h); boolean big = i % 18 == 0; if (big) continue; int n = i % 6 == 0 ? 2 : 1; for (int j = 0; j < n; j++) { float q = r - j * r * .09f; g.dot(cx + q * (float) Math.sin(a), cy - q * (float) Math.cos(a), r * .02f, n == 2 ? FG : 0xFF6A6B6D); } }
        for (int i = 0; i < 4; i++) { double a = Math.toRadians(i * 90 - h); float q = r * .93f, p = r / 44; g.text("NESW".substring(i, i + 1), cx + q * (float) Math.sin(a), cy - q * (float) Math.cos(a) - 3.5f * p * 1.05f, p * 1.05f, i == 0 ? HOT : FG, 0); }
        // the needle: a hot half to the north, a pale one to the south
        double a = Math.toRadians(-h);
        for (int i = -8; i <= 8; i++) { if (Math.abs(i) < 5) continue; float q = r * .085f * i; for (int j = -1; j <= 1; j++) { if (j != 0 && Math.abs(i) > 6) continue; float x = j * r * .07f; g.dot(cx + (float) (q * Math.sin(a) + x * Math.cos(a)), cy + (float) (-q * Math.cos(a) + x * Math.sin(a)), r * .032f, i > 0 ? HOT : 0xFF9A9B9C); } }
        g.text(deg(h), cx + r * .04f, cy - r * .24f, r / 27f, FG, 0); g.text(point(h), cx, cy + r * .1f, r / 42f, DIM, 0);
        g.tri2(cx, cy - r - 6.5f, HOT);
        stat("NORTH", d.s.trueNorth ? "TRUE" : "MAG", PAD, -1, FG); stat("SIGNAL", d.s.trust >= 2 ? "GOOD" : "WAVE IN 8", W - PAD, 1, d.s.trust >= 2 ? FG : HOT);
    }

    // ---- the six main widgets: a picture with the hero, and a grid of values under it or, in a wide cell, beside it

    private boolean wide() { return W >= 230; }
    private float ax1() { return left(W); }
    /** Where the picture side ends. */
    static float left(float W) { return W >= 230 ? W * .47f : W - PAD; }
    private float gridTop(int rows) { return wide() ? TOP : H - PAD - rows * Math.min(27, (H - PAD - TOP - (rows == 4 ? 39 : 56)) / rows); }

    /** Label and value in turn, two cells to a row. A value that starts with '!' is hot. */
    private void grid(String... v) {
        int rows = v.length / 4; float x0 = wide() ? W * .53f : PAD, y0 = gridTop(rows), rh = (H - PAD - y0) / rows, w = (W - PAD - x0 - 7) / 2, k = Math.min(1, rh / 22);
        for (int i = 0; i < v.length / 2; i++) {
            String s = v[2 * i + 1]; boolean hot = s.startsWith("!"); if (hot) s = s.substring(1);
            float x = x0 + i % 2 * (w + 7), y = y0 + i / 2 * rh + rh - 18.6f * k, p = Math.min(1.3f * k, w / (s.length() * 6 - 1));
            g.text(v[2 * i], x, y, Math.min(.95f * k, w / (v[2 * i].length() * 6 - 1)), DIM, -1); g.text(s, x, y + 9.3f * k + (1.3f * k - p) * 3.5f, p, hot ? HOT : FG, -1);
        }
    }

    /** Rows of dots from x0 to x1, lit up to share. */
    private void bar(float x0, float x1, float y0, float y1, float share, boolean hot) {
        int cols = Math.round((x1 - x0) / 4.6f), rows = Math.max(1, (int) ((y1 - y0) / 4.6f)), k = share <= 0 ? 0 : Math.max(1, Math.round(Math.min(1, share) * cols)); float st = (x1 - x0) / cols;
        for (int i = 0; i < cols; i++) for (int j = 0; j < rows; j++) g.dot(x0 + (i + .5f) * st, y0 + (j + .5f) * st, st * .36f, i >= k ? FAINT : hot || i == k - 1 ? HOT : FG);
    }

    static String volt(int mv) { return String.format(Locale.US, "%.2fV", mv / 1000f); }

    private void power() {
        float x1 = ax1(), y1 = wide() ? H - PAD : gridTop(4) - 5;
        String st = d.full ? "FULL" : d.charging ? "CHARGING" : d.plugged ? "NOT CHARGING" : "DISCHARGING";
        float big = Math.min(2.6f, (x1 - PAD - 55) / (pct().length() * 6 - 1)), room = x1 - PAD - Dot.width(pct(), big) - 5; // the status keeps a size that can be read
        g.text(pct(), PAD, TOP + (2.6f - big) * 3.5f, big, low() ? HOT : FG, -1);
        g.text(st, x1, TOP + 1, Math.min(1.05f, room / (st.length() * 6 - 1)), d.plugged ? HOT : DIM, 1);
        if (d.charging && d.toFullMs > 0) { String f = "FULL IN " + dur(d.toFullMs); if (Dot.width(f, .75f) > room) f = dur(d.toFullMs); g.text(f, x1, TOP + 12, Math.min(.9f, room / (f.length() * 6 - 1)), DIM, 1); } else if (low()) g.text("LOW", x1, TOP + 12, .9f, HOT, 1);
        bar(PAD, x1 - 5, TOP + 24, y1, Math.max(0, d.pct) / 100f, low()); // the cell, with its tip
        float m = (TOP + 24 + y1) / 2; for (int j = -1; j <= 1; j++) if (Math.abs(j) * 4.6f < (y1 - TOP - 26) / 2) g.dot(x1 - 1.5f, m + j * 4.4f, 1.6f, DIM);
        String h = switch (d.health) { case 2 -> "GOOD"; case 3 -> "!HOT"; case 4 -> "!DEAD"; case 5 -> "!OVER V"; case 6 -> "!FAILED"; case 7 -> "!COLD"; default -> "--"; };
        if (d.healthPct > 0) h = h.equals("--") ? d.healthPct + "%" : h + " " + d.healthPct + "%";
        grid("VOLTAGE", volt(d.mv), "TEMP", (d.tempC10 >= 420 ? "!" : "") + String.format(Locale.US, "%.1f°C", d.tempC10 / 10f),
            "INPUT", !d.plugged ? "NONE" : d.inMv > 0 ? "!" + volt(d.inMv) : "!ON", "OUTPUT", d.plugged ? "NONE" : volt(d.mv),
            "CURRENT", d.ma == 0 ? "--" : (d.ma > 0 ? "+" : "") + d.ma + "MA", "HEALTH", h,
            "CAPACITY", d.design > 0 ? d.design + "MAH" : "--", "CHARGE NOW", d.nowMah > 0 ? d.nowMah + "MAH" : "--");
    }

    /** Three full-width rows: a label with its share, the value, and a bar. */
    private void rows(String[] label, String[] value, float[] share, boolean[] hot) {
        float rh = Math.min(60, (H - PAD - TOP + 5) / 3), p = 1.35f;
        for (int i = 0; i < 3; i++) p = Math.min(p, (W - 2 * PAD - Dot.width(label[i], 1.05f) - 6) / (value[i].length() * 6 - 1)); // one size for all three
        for (int i = 0; i < 3; i++) {
            float y = TOP + 1 + i * rh;
            g.text(label[i], PAD, y + 1, 1.05f, i == 0 ? FG : 0xFFB4B4B2, -1); g.text(value[i], W - PAD, y + 4.7f - p * 3.5f, p, hot[i] ? HOT : FG, 1);
            bar(PAD, W - PAD, y + 12, y + rh - 7, share[i], hot[i]);
        }
    }

    private static String of(long used, long all) { return size(used) + "/" + size(all); }
    private static float share(long a, long b) { return b > 0 ? (float) a / b : 0; }
    private static String pc(float v) { return " " + Math.round(v * 100) + "%"; }

    private void disks() {
        long used = d.diskUsed + (d.sdOk ? d.sdUsed : 0), all = d.diskAll + (d.sdOk ? d.sdAll : 0);
        float a = share(used, all), b = share(d.diskUsed, d.diskAll), c = d.sdOk ? share(d.sdUsed, d.sdAll) : 0;
        rows(new String[]{"TOTAL" + pc(a), "INTERNAL" + pc(b), "EXTERNAL" + (d.sdOk ? pc(c) : "")}, new String[]{of(used, all), of(d.diskUsed, d.diskAll), d.sdOk ? of(d.sdUsed, d.sdAll) : "NO SD CARD"}, new float[]{a, b, c}, new boolean[]{a > .9f, b > .9f, c > .9f});
    }

    private void rams() {
        float a = share(d.ramUsed, d.ramAll), b = share(d.swapUsed, d.swapAll), t = d.tempC10 / 10f; boolean warm = d.thermal > 0 || t >= 42;
        rows(new String[]{"RAM" + pc(a), "EXTENDED" + (d.swapAll > 0 ? pc(b) : ""), "DEVICE TEMP"}, new String[]{of(d.ramUsed, d.ramAll), d.swapAll > 0 ? of(d.swapUsed, d.swapAll) : "NONE", String.format(Locale.US, "%.1f°C", t) + (d.thermal >= 3 ? " HOT" : warm ? " WARM" : " OK")},
            new float[]{a, b, (t - 15) / 35}, new boolean[]{a > .9f, false, warm});
    }

    private void where() {
        if (noPlace()) return;
        age(d.s.fixAt);
        float x1 = ax1(), w = x1 - PAD, y = TOP, y1 = wide() ? H - PAD : gridTop(3) - 3;
        boolean named = d.placesOn && d.s.placeAt > 0 && Online.metres(d.s.lat, d.s.lon, d.s.placeLat, d.s.placeLon) < 2000;
        String name = !d.placesOn ? "NAMES ARE OFF" : !named ? "FINDING NAME" : d.s.place.isEmpty() ? "NO NAME HERE" : d.s.place;
        float np = g.ownWidth(name, 1.5f) <= w ? 1.5f : 1.3f;
        y += 13 * lines(name, PAD, w, y, np, 13, 2, named ? FG : DIM);
        boolean near = named && !d.s.near.isEmpty();
        if (named && !d.s.area.isEmpty() && !(near && y1 - y > 17 && y1 - y <= 28)) { g.own(d.s.area, PAD, y, .95f, DIM, w); y += 11; }
        if (near && y1 - y > 17) { g.text("NEAR " + (d.s.nearM < 1000 ? d.s.nearM + "M" : String.format(Locale.US, "%.1fKM", d.s.nearM / 1000f)), PAD, y, .95f, HOT, -1); g.own(d.s.near, PAD, y + 9, 1.05f, 0xFFC8C8C5, w); y += 21; }
        boolean faces = d.hasCompass && d.s.headingAt > 0 && d.now - d.s.headingAt < 120000; float h = d.s.heading;
        if (y1 - y > 34) { // a small dial where there is room
            float r = Math.min(44, Math.min(w / 2, (y1 - y) / 2) - 1), x = PAD + w / 2, c = y1 - r;
            g.text("N", x, c - r - 1, 1f, HOT, 0);
            for (int i = 1; i < 36; i++) if (i > 1 && i < 35) g.dot(x + r * (float) Math.sin(i * Math.PI / 18), c - r * (float) Math.cos(i * Math.PI / 18), i % 9 == 0 ? 1.5f : .9f, i % 9 == 0 ? FG : DIM);
            if (faces) { double a = Math.toRadians(h); for (int i = -4; i <= 6; i++) g.dot(x + r * i * .11f * (float) Math.sin(a), c - r * i * .11f * (float) Math.cos(a), i == 6 ? 2.1f : 1.4f, i > 0 ? HOT : 0xFF85868A); }
        }
        String f = wide() ? "%.5f°%s" : "%.4f°%s";
        grid("PIN CODE", named && !d.s.pin.isEmpty() ? "!" + d.s.pin : "--", d.s.msl || Double.isNaN(d.s.alt) ? "ALTITUDE" : "ALT (GPS)", alt(),
            "LATITUDE", String.format(Locale.US, f, Math.abs(d.s.lat), d.s.lat < 0 ? "S" : "N"), "LONGITUDE", String.format(Locale.US, f, Math.abs(d.s.lon), d.s.lon < 0 ? "W" : "E"),
            "FACING", !d.hasCompass ? "--" : faces ? "!" + point(h) + " " + deg(h) : "TAP", "WITHIN", d.s.acc < 0 ? "--" : Math.round(d.s.acc) + "M");
    }

    private static final String[] CLOUD = {"      ####      ", "     ######     ", "  ###########   ", " ############## ", "################", " ############## "};
    private static final String[] SUNNY = {"      o      ", "  o       o  ", "     ###     ", "   #######   ", "   #######   ", "o ######### o", "   #######   ", "   #######   ", "     ###     ", "  o       o  ", "      o      "};
    private static final String[] MOONY = {"    #####  ", "  #####    ", " ####      ", " ####      ", " ####      ", " ####      ", " #####     ", "  #######  ", "    #####  "};
    private static final String[] PARTLY = {"          o     ", "      o     o   ", "        ooo     ", "    ### oooo o  ", "   ##### ooo    ", " #########   o  ", "########### o   ", "############    ", " ##########     "};

    private static String[] art(int code, boolean day) {
        if (code <= 1) return day ? SUNNY : MOONY;
        if (code == 2) return day ? PARTLY : CLOUD;
        if (code == 3) return CLOUD;
        if (code <= 48) return new String[]{"  ############  ", "                ", "############### ", "                ", " ###############", "                ", "  ############  "};
        String[] fall = code >= 95 ? new String[]{"        oo      ", "       oo       ", "      oooo      ", "        oo      ", "       o        "}
            : code >= 71 && code <= 77 || code == 85 || code == 86 ? new String[]{"                ", "  #    #    #   ", "                ", "    #    #    # ", "                "}
            : new String[]{"                ", "   o   o   o   o", "  o   o   o   o ", "                ", "    o   o   o   "};
        String[] a = java.util.Arrays.copyOf(CLOUD, 11); System.arraycopy(fall, 0, a, 6, 5); return a;
    }

    private void weather() {
        if (!outside()) { if (!d.weatherOn) hint("WEATHER", "TAP TO SET UP"); else if (!d.mayLocate) hint("LOCATION", "TAP TO ALLOW"); else hint(d.s.fixAt == 0 ? "NO FIX YET" : "LOADING", d.s.fixAt == 0 ? "TAP TO START" : "TAP TO RETRY"); return; }
        age(d.s.weatherAt, false);
        Sense.Last s = d.s; float x1 = ax1(), y1 = wide() ? H - PAD : gridTop(3) - 4, ah = y1 - TOP;
        String t = (s.outTemp <= -10 ? "" + Math.round(s.outTemp) : String.format(Locale.US, "%.1f", s.outTemp)) + "°C", sky = Online.sky(s.code, s.day);
        g.text(t, PAD, TOP, 2.2f, FG, -1);
        boolean up = s.trend >= .2f, down = s.trend <= -.2f; float ty = TOP + 21;
        // dots that point the way the temperature goes
        for (int j = 0; j < 3; j++) for (int i = -j; i <= j; i++) if (up || down) g.dot(PAD + 5 + i * 2.2f, ty + (up ? j : 2 - j) * 2.4f + 1, 1, HOT); else if (j == 2) g.dot(PAD + 5 + i * 2.2f, ty + 3.4f, 1, DIM);
        g.text(up ? "RISING" : down ? "FALLING" : "STEADY", PAD + 14, ty, 1f, up || down ? HOT : DIM, -1);
        g.text(sky, PAD, y1 - 9.5f, Math.min(1.35f, (x1 - PAD) / (sky.length() * 6)), FG, -1);
        String[] a = art(s.code, s.day); boolean roomy = ah > 90; float aw = roomy ? x1 - PAD : 46, h = roomy ? ah - 48 : ah - 13, p = Math.min(aw / 16, h / a.length); if (roomy) p = Math.min(p, 5);
        g.art(a, roomy ? (PAD + x1) / 2 : x1 - a[0].length() * p / 2, roomy ? TOP + 33 + h / 2 : TOP + h / 2, p, s.code == 0 || s.code == 1 ? s.day ? HOT : FG : FG);
        boolean lux = d.hasLux && s.luxAt > 0 && d.now - s.luxAt < 600000;
        grid("HUMIDITY", Math.round(s.outHumid) + "%", "WIND FROM", s.wind < 0 ? "--" : point(s.windDir) + " " + Math.round(s.wind) + "KM/H",
            "CLOUDS", s.cloud < 0 ? "--" : s.cloud + "%", "LIGHT", !d.hasLux ? "--" : lux ? "!" + lux(s.lux) + " LUX" : "TAP", "FEELS", Math.round(s.feels) + "°C", "UV INDEX", (s.uv >= 6 ? "!" : "") + Math.round(s.uv));
    }

    /** Where the two ticking clocks stand: x, top and type size, in units. 0 is IST, 1 GMT. A digit is 0.6 of the size wide and, as in the dot font, 7 rows of a tenth high. */
    static float[] clock(int i, float W, float H, boolean h24) {
        boolean wide = W >= 230; float w = (wide ? W * .47f : W - PAD) - PAD, n = (h24 ? 8 : 11) * .6f, s = Math.min(30, w / n);
        if (wide) return new float[]{PAD, TOP + 11 + i * (s * .72f + 21), s};
        return i == 0 ? new float[]{PAD, TOP + 10, s} : new float[]{PAD, TOP + 10 + s * .72f + 15, s * .72f};
    }

    private void time() {
        ZonedDateTime t = Instant.ofEpochMilli(d.now).atZone(IST);
        float yb = 0, x1 = ax1();
        if (!still && d.look.clear == 0) for (int i = 0; i < 2; i++) { float[] c = clock(i, W, H, d.h24); float p = c[2] / 10; g.mesh(c[0] - p, c[1] - 3 * p, x1 + 3, c[1] + 10 * p, c[0], c[1], p); }
        for (int i = 0; i < 2; i++) {
            float[] c = clock(i, W, H, d.h24); float p = c[2] / 10;
            g.text(i == 0 ? "IST INDIA" : "GMT", c[0], c[1] - 10.5f, .95f, i == 0 ? HOT : DIM, -1);
            String now = t.withZoneSameInstant(ZoneId.of(i == 0 ? "Asia/Kolkata" : "GMT")).format(DateTimeFormatter.ofPattern(d.h24 ? "HH:mm:ss" : "hh:mm:ss a", Locale.US));
            if (still && d.look.clear > 0) g.digits(now, c[0], c[1], c[2], i == 0 ? FG : 0xFFB4B4B2, -1);
            else if (still) g.text(now, c[0], c[1], p, i == 0 ? FG : 0xFFB4B4B2, -1);
            yb = c[1] + 7 * p;
        }
        Panchang k = Panchang.at(d.now);
        float x = wide() ? W * .53f : PAD, w = W - PAD - x, y = wide() ? TOP : yb + 9, room = H - PAD - y;
        String day = t.format(DateTimeFormatter.ofPattern("EEEE", Locale.US)).toUpperCase(Locale.US), date = t.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)).toUpperCase(Locale.US);
        if (wide()) { g.text(day, x, y, 1.9f, FG, -1); g.text(date, x, y + 19, 1.35f, FG, -1); y += 41; }
        else { g.text(day, x, y, 1.15f, FG, -1); g.text(date, x + w, y, Math.min(1.15f, (w - Dot.width(day, 1.15f) - 5) / (date.length() * 6)), FG, 1); y += 13 + Math.max(0, Math.min(10, (room - 62) * .3f)); }
        ZonedDateTime e = Instant.ofEpochMilli(k.ends).atZone(IST);
        String till = "TITHI TILL " + (e.toLocalDate().equals(t.toLocalDate()) ? "" : e.format(DateTimeFormatter.ofPattern("EEE ", Locale.US)).toUpperCase(Locale.US)) + e.format(DateTimeFormatter.ofPattern(d.h24 ? "HH:mm" : "h:mm a", Locale.US));
        g.text(till, x, y, Math.min(.95f, w / (till.length() * 6)), DIM, -1); y += 9.5f;
        float p = Math.min(1.7f, w / (k.tithi(false).length() * 6)); g.text(k.tithi(false), x, y, p, HOT, -1); y += 7 * p + 4;
        String m = k.month(false) + " " + k.half(false); g.text(m, x, y, Math.min(1.05f, w / (m.length() * 6)), FG, -1); y += 11;
        if (H - PAD - y > 9) { g.own(k.month(true) + " " + k.half(true) + " " + k.tithi(true), x, y + 1, 1.1f, DIM, w); y += 14; }
        // the moon as it is tonight
        float top = wide() ? yb + 7 : y + 2, r = Math.min(26, (H - PAD - top) / 2);
        if (r > 9) { float mx = wide() ? (PAD + x1) / 2 : cx, my = H - PAD - r, st = r / 7; double ph = Math.toRadians(k.phase);
            for (int i = -7; i <= 7; i++) for (int j = -7; j <= 7; j++) { if (i * i + j * j > 50) continue; double edge = Math.cos(ph) * Math.sqrt(50 - j * j); g.dot(mx + i * st, my + j * st, st * .37f, (k.phase < 180 ? i > edge : i < -edge) ? FG : FAINT); } }
    }

    /** Wraps at words; the last line that fits ends in dots if there is more. */
    private int lines(String s, float x, float w, float y, float p, float lh, int max, int color) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (String para : s.split("\n", -1)) {
            String cur = "";
            for (String word : para.trim().split(" +")) {
                while (g.ownWidth(word, p) > w && word.length() > 1) {
                    if (!cur.isEmpty()) { out.add(cur); cur = ""; }
                    int n = word.length();
                    while (n > 1 && g.ownWidth(word.substring(0, n), p) > w) n = word.offsetByCodePoints(n, -1);
                    if (n < 1) break;
                    out.add(word.substring(0, n)); word = word.substring(n);
                }
                String t = cur.isEmpty() ? word : cur + " " + word;
                if (g.ownWidth(t, p) <= w) cur = t; else { out.add(cur); cur = word; }
            }
            out.add(cur);
        }
        for (int i = 0; i < Math.min(max, out.size()); i++) {
            String t = out.get(i);
            if (i == max - 1 && out.size() > max) { while (!t.isEmpty() && g.ownWidth(t + "..", p) > w) t = t.substring(0, t.length() - 1); t += ".."; }
            g.own(t, x, y + i * lh, p, color, w + p);
        }
        return Math.min(max, out.size());
    }
}
