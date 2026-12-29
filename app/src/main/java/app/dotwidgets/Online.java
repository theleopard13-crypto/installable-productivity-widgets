package app.dotwidgets;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The two look-ups that need the internet. Each runs only once the person has turned it on. Not for the main thread. */
final class Online {
    private static long placeTry;

    static boolean weatherOn(Context c) { return Sense.p(c).getBoolean("weather", false); }
    static boolean placesOn(Context c) { return Sense.p(c).getBoolean("places", false); }
    static void set(Context c, String what, boolean on) { Sense.p(c).edit().putBoolean(what, on).apply(); }

    static boolean due(Context c) { return weatherDue(c) || placeDue(c); }

    private static boolean weatherDue(Context c) { Sense.Last l = Sense.load(c); return weatherOn(c) && l.fixAt > 0 && System.currentTimeMillis() - l.weatherAt > 30 * 60000; }

    private static boolean placeDue(Context c) {
        Sense.Last l = Sense.load(c); long now = System.currentTimeMillis();
        return placesOn(c) && l.fixAt > 0 && now - placeTry > 90000 && (l.placeAt == 0 || now - l.placeAt > 7 * 86400000L || metres(l.lat, l.lon, l.placeLat, l.placeLon) > 250);
    }

    /** Gets what is due. True if something new came. */
    static synchronized boolean run(Context c, boolean force) {
        boolean got = false;
        if (force ? weatherOn(c) && Sense.load(c).fixAt > 0 : weatherDue(c)) got = weather(c);
        if (placeDue(c)) got |= place(c);
        if (got) Sense.save(c);
        return got;
    }

    static float metres(double a, double b, double c, double d) { float[] r = new float[1]; Location.distanceBetween(a, b, c, d, r); return r[0]; }

    private static String get(String url, int wait) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        try {
            h.setConnectTimeout(4000); h.setReadTimeout(wait); h.setRequestProperty("User-Agent", "DotWidgets/3.0 (Android)");
            if (h.getResponseCode() != 200) throw new IOException("" + h.getResponseCode());
            ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[8192];
            try (InputStream in = h.getInputStream()) { for (int n; (n = in.read(buf)) > 0; ) { b.write(buf, 0, n); if (b.size() > 2000000) throw new IOException("too long"); } }
            return new String(b.toByteArray(), StandardCharsets.UTF_8);
        } finally { h.disconnect(); }
    }

    /** Sends the place, rounded to about 1 km. */
    private static boolean weather(Context c) {
        Sense.Last l = Sense.load(c);
        try {
            parseWeather(get(String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,relative_humidity_2m,apparent_temperature,uv_index,weather_code,cloud_cover,wind_speed_10m,wind_direction_10m,is_day&hourly=temperature_2m&past_hours=1&forecast_hours=2", l.lat, l.lon), 4000), l);
            l.weatherAt = System.currentTimeMillis();
            return true;
        } catch (IOException | JSONException e) { return false; }
    }

    static void parseWeather(String json, Sense.Last l) throws JSONException {
        JSONObject all = new JSONObject(json), o = all.getJSONObject("current");
        float t = (float) o.getDouble("temperature_2m"), r = (float) o.getDouble("relative_humidity_2m");
        l.outTemp = t; l.outHumid = r; l.feels = (float) o.optDouble("apparent_temperature", t); l.uv = (float) o.optDouble("uv_index", 0);
        l.code = o.optInt("weather_code", -1); l.cloud = o.optInt("cloud_cover", -1); l.day = o.optInt("is_day", 1) == 1;
        l.wind = (float) o.optDouble("wind_speed_10m", -1); l.windDir = (float) o.optDouble("wind_direction_10m", 0);
        JSONObject h = all.optJSONObject("hourly"); JSONArray a = h == null ? null : h.optJSONArray("temperature_2m");
        int n = a == null ? 0 : a.length();
        l.trend = n > 1 && !a.isNull(0) && !a.isNull(n - 1) ? (float) (a.getDouble(n - 1) - a.getDouble(0)) / (n - 1) : 0;
    }

    /** The WMO weather code in words. */
    static String sky(int code, boolean day) {
        return switch (code) {
            case 0 -> day ? "SUNNY" : "CLEAR NIGHT"; case 1 -> day ? "MOSTLY SUNNY" : "MOSTLY CLEAR"; case 2 -> "PARTLY CLOUDY"; case 3 -> "OVERCAST"; case 45, 48 -> "FOG";
            case 51, 53, 55 -> "DRIZZLE"; case 56, 57, 66, 67 -> "FREEZING RAIN"; case 61 -> "LIGHT RAIN"; case 63 -> "RAINING"; case 65 -> "HEAVY RAIN"; case 71 -> "LIGHT SNOW"; case 73, 77 -> "SNOWFALL"; case 75 -> "HEAVY SNOW";
            case 80, 81 -> "RAIN SHOWERS"; case 82 -> "HEAVY SHOWERS"; case 85, 86 -> "SNOW SHOWERS"; case 95 -> "THUNDERSTORM"; case 96, 99 -> "HAILSTORM"; default -> "--";
        };
    }

    private static boolean place(Context c) {
        placeTry = System.currentTimeMillis();
        Sense.Last l = Sense.load(c); double lat = l.lat, lon = l.lon; boolean got = false;
        String near = "", settle = ""; int m = 0;
        try {
            // institutions close by, and villages and towns for where the address service knows none; to about 100 m
            String q = String.format(Locale.US, "[out:json][timeout:9];nwr(around:1500,%1$.3f,%2$.3f)[amenity~\"^(school|college|university|hospital|clinic|bank|police|townhall|library|place_of_worship|post_office|courthouse|bus_station)$\"][name];out center 400;node(around:12000,%1$.3f,%2$.3f)[place~\"^(city|town|village|hamlet)$\"][name];out 200;", lat, lon);
            Object[] r = nearby(get("https://overpass-api.de/api/interpreter?data=" + URLEncoder.encode(q, "UTF-8"), 10000), lat, lon);
            near = (String) r[0]; m = (int) r[1]; settle = (String) r[2]; got = true;
        } catch (IOException | JSONException ignored) { }
        String[] a = {"", "", ""};
        if (Geocoder.isPresent()) try {
            List<Address> list = new Geocoder(c, Locale.ENGLISH).getFromLocation(lat, lon, 5);
            if (list != null && !list.isEmpty()) { a = address(list); got = true; }
        } catch (IOException | IllegalArgumentException ignored) { }
        if (!got) return false;
        l.near = near; l.nearM = m; l.place = a[0].isEmpty() ? settle : a[0]; l.area = a[1]; l.pin = a[2];
        l.placeLat = lat; l.placeLon = lon; l.placeAt = System.currentTimeMillis();
        return true;
    }

    /** Name, wider area and PIN code out of the address service's answers, the closest first. */
    static String[] address(List<Address> list) {
        String part = "", town = "", district = "", state = "", pin = "";
        for (Address a : list) {
            if (part.isEmpty() && a.getSubLocality() != null) part = a.getSubLocality();
            if (town.isEmpty() && a.getLocality() != null) town = a.getLocality();
            if (district.isEmpty() && a.getSubAdminArea() != null) district = a.getSubAdminArea();
            if (state.isEmpty() && a.getAdminArea() != null) state = a.getAdminArea();
            if (pin.isEmpty() && a.getPostalCode() != null) pin = a.getPostalCode();
        }
        String name = town.isEmpty() ? part : part.isEmpty() || part.equals(town) ? town : part + ", " + town;
        if (name.isEmpty()) name = district;
        String area = district.isEmpty() || district.equals(town) || district.equals(name) ? state : state.isEmpty() ? district : district + ", " + state;
        return new String[]{name, area, pin};
    }

    /** The closest institution, its distance in metres, and the closest village or town, out of an Overpass reply. */
    static Object[] nearby(String json, double lat, double lon) throws JSONException {
        JSONArray all = new JSONObject(json).getJSONArray("elements");
        String near = "", settle = ""; float dn = Float.MAX_VALUE, ds = Float.MAX_VALUE;
        for (int i = 0; i < all.length(); i++) {
            JSONObject e = all.getJSONObject(i), at = e.has("center") ? e.getJSONObject("center") : e, t = e.optJSONObject("tags");
            if (t == null || !at.has("lat")) continue;
            String name = t.optString("name:en", t.optString("name", "")).trim(); if (name.isEmpty()) continue;
            float d = metres(lat, lon, at.getDouble("lat"), at.getDouble("lon"));
            if (t.has("amenity")) { if (d < dn) { dn = d; near = name; } } else if (t.has("place") && d < ds) { ds = d; settle = name; }
        }
        return new Object[]{near, near.isEmpty() ? 0 : Math.round(dn), settle};
    }
}
