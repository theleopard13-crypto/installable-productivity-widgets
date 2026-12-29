package app.dotwidgets;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** What the widgets remember, all on the phone. */
final class Store {
    static final class Task {
        final int id; final String text; boolean done;
        Task(int id, String text, boolean done) { this.id = id; this.text = text; this.done = done; }
    }

    static SharedPreferences p(Context c) { return c.getSharedPreferences("dots", Context.MODE_PRIVATE); }

    static List<Task> tasks(Context c) {
        List<Task> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p(c).getString("tasks", "[]"));
            for (int i = 0; i < a.length(); i++) { JSONObject o = a.getJSONObject(i); out.add(new Task(o.getInt("id"), o.getString("t"), o.getBoolean("d"))); }
        } catch (JSONException ignored) { }
        return out;
    }

    static void saveTasks(Context c, List<Task> list) {
        JSONArray a = new JSONArray();
        try { for (Task t : list) a.put(new JSONObject().put("id", t.id).put("t", t.text).put("d", t.done)); } catch (JSONException e) { throw new IllegalStateException(e); }
        p(c).edit().putString("tasks", a.toString()).apply();
    }

    /** One task a line. A line that was there before keeps its tick. */
    static void setTaskLines(Context c, String text) {
        List<Task> old = tasks(c), now = new ArrayList<>();
        int next = p(c).getInt("nextId", 1);
        for (String raw : text.split("\n")) {
            String s = raw.trim();
            if (s.isEmpty()) continue;
            Task hit = null;
            for (Task t : old) if (t.text.equals(s)) { hit = t; break; }
            if (hit != null) { old.remove(hit); now.add(hit); } else now.add(new Task(next++, s, false));
        }
        p(c).edit().putInt("nextId", next).apply();
        saveTasks(c, now);
    }

    static void toggle(Context c, int id) {
        List<Task> l = tasks(c);
        for (Task t : l) if (t.id == id) t.done = !t.done;
        saveTasks(c, l);
    }

    /** The 4 rows of the widget, in order. With more than 4 tasks, done ones make room first. */
    static List<Task> rows(List<Task> all) {
        List<Task> l = new ArrayList<>(all);
        for (int i = 0; i < l.size() && l.size() > 4; ) if (l.get(i).done) l.remove(i); else i++;
        return l.size() > 4 ? l.subList(0, 4) : l;
    }

    /** A counter that starts at 0 each day. */
    static int today(Context c, String key) {
        String[] v = p(c).getString(key, "").split("=");
        return v.length == 2 && v[0].equals(LocalDate.now().toString()) ? Integer.parseInt(v[1]) : 0;
    }

    static void add(Context c, String key, int by) {
        p(c).edit().putString(key, LocalDate.now() + "=" + Math.max(0, today(c, key) + by)).apply();
    }

    static int goal(Context c) { return p(c).getInt("goal", 8); }

    static int focusMin(Context c) { return p(c).getInt("focusMin", 25); }

    static long focusEnd(Context c) { return p(c).getLong("focusEnd", 0); }

    /** Adds a battery reading to the log of the last 24 hours: pairs of epoch minute and percent. */
    static List<int[]> log(Context c, int pct) {
        int now = (int) (System.currentTimeMillis() / 60000);
        List<int[]> l = new ArrayList<>();
        for (String s : p(c).getString("log", "").split(",")) {
            String[] v = s.split(":");
            if (v.length == 2) { int t = Integer.parseInt(v[0]); if (t > now - 1440 && t <= now) l.add(new int[]{t, Integer.parseInt(v[1])}); }
        }
        if (pct >= 0 && (l.isEmpty() || now - l.get(l.size() - 1)[0] >= 5 || l.get(l.size() - 1)[1] != pct)) {
            l.add(new int[]{now, pct});
            StringBuilder b = new StringBuilder();
            for (int[] e : l) b.append(b.length() > 0 ? "," : "").append(e[0]).append(':').append(e[1]);
            p(c).edit().putString("log", b.toString()).apply();
        }
        return l;
    }
}
