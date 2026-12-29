package app.dotwidgets;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.OnNmeaMessageListener;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONException;
import org.json.JSONObject;

/** Listens to the sensors and GPS while it is on, and keeps the last readings for the widgets. */
final class Sense implements SensorEventListener, LocationListener {
    /** The last readings. A time of 0: never read. */
    static final class Last {
        float lux, temp, humid, acc = -1, speed, bearing = -1, heading;
        double lat, lon, alt = Double.NaN;
        boolean msl, trueNorth; int trust = 3;
        long luxAt, tempAt, humidAt, fixAt, headingAt, weatherAt;
        float outTemp, outHumid, feels, uv, wind = -1, windDir, trend; int code = -1, cloud = -1; boolean day = true;
        String place = "", area = "", pin = "", near = ""; int nearM; double placeLat, placeLon; long placeAt;
    }

    static Last last;
    static boolean live;

    private final Context c; private final SensorManager sm; private final LocationManager lm;
    private final float[] grav = new float[3], mag = new float[3], rot = new float[9];
    private boolean rotation, hasGrav, hasMag, on;
    private float sx, sy; private long gpsAt, mslAt; private double mslAlt;
    private final OnNmeaMessageListener nmea = (s, t) -> { double a = gga(s); if (!Double.isNaN(a)) { mslAlt = a; mslAt = System.currentTimeMillis(); if (last.fixAt > mslAt - 5000) { last.alt = a; last.msl = true; } } };

    Sense(Context any) { c = any.getApplicationContext(); sm = c.getSystemService(SensorManager.class); lm = c.getSystemService(LocationManager.class); load(c); }

    static SharedPreferences p(Context c) { return c.getSharedPreferences("sense", Context.MODE_PRIVATE); }

    static synchronized Last load(Context c) {
        if (last != null) return last;
        Last l = new Last();
        try {
            JSONObject o = new JSONObject(p(c).getString("last", "{}"));
            for (java.lang.reflect.Field f : Last.class.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || !o.has(f.getName())) continue;
                Class<?> t = f.getType(); String k = f.getName();
                if (t == float.class) f.setFloat(l, (float) o.getDouble(k)); else if (t == double.class) f.setDouble(l, o.getDouble(k));
                else if (t == long.class) f.setLong(l, o.getLong(k)); else if (t == int.class) f.setInt(l, o.getInt(k)); else if (t == boolean.class) f.setBoolean(l, o.getBoolean(k)); else if (t == String.class) f.set(l, o.getString(k));
            }
            if (!o.has("code")) l.weatherAt = 0; // from a version that kept less
        } catch (JSONException | IllegalAccessException ignored) { }
        return last = l;
    }

    static void save(Context c) {
        JSONObject o = new JSONObject();
        try {
            for (java.lang.reflect.Field f : Last.class.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                Object v = f.get(last);
                if (v instanceof Number && !Double.isFinite(((Number) v).doubleValue())) continue;
                o.put(f.getName(), v);
            }
        } catch (JSONException | IllegalAccessException ignored) { }
        p(c).edit().putString("last", o.toString()).apply();
    }

    static boolean has(Context c, int type) { return c.getSystemService(SensorManager.class).getDefaultSensor(type) != null; }
    static boolean hasCompass(Context c) { return has(c, Sensor.TYPE_ROTATION_VECTOR) || has(c, Sensor.TYPE_MAGNETIC_FIELD) && has(c, Sensor.TYPE_ACCELEROMETER); }
    static boolean ok(Context c, String perm) { return c.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED; }
    static boolean mayLocate(Context c) { return ok(c, Manifest.permission.ACCESS_COARSE_LOCATION) || ok(c, Manifest.permission.ACCESS_FINE_LOCATION); }

    void start() {
        if (on) return;
        on = true;
        rotation = has(c, Sensor.TYPE_ROTATION_VECTOR);
        listen(Sensor.TYPE_ROTATION_VECTOR, SensorManager.SENSOR_DELAY_UI); listen(Sensor.TYPE_MAGNETIC_FIELD, SensorManager.SENSOR_DELAY_UI);
        if (!rotation) listen(Sensor.TYPE_ACCELEROMETER, SensorManager.SENSOR_DELAY_UI);
        for (int t : new int[]{Sensor.TYPE_LIGHT, Sensor.TYPE_AMBIENT_TEMPERATURE, Sensor.TYPE_RELATIVE_HUMIDITY}) listen(t, SensorManager.SENSOR_DELAY_NORMAL);
        if (!mayLocate(c) || lm == null) return;
        try {
            boolean fine = ok(c, Manifest.permission.ACCESS_FINE_LOCATION);
            for (String s : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                if (!lm.getAllProviders().contains(s) || !fine && s.equals(LocationManager.GPS_PROVIDER)) continue;
                Location l = lm.getLastKnownLocation(s);
                if (l != null && l.getTime() > last.fixAt) onLocationChanged(l);
                lm.requestLocationUpdates(s, 1000, 0, this, Looper.getMainLooper());
            }
            if (fine) lm.addNmeaListener(nmea, new Handler(Looper.getMainLooper()));
        } catch (SecurityException | IllegalArgumentException ignored) { /* taken away meanwhile */ }
    }

    private void listen(int type, int delay) { Sensor s = sm.getDefaultSensor(type); if (s != null) sm.registerListener(this, s, delay); }

    void stop() {
        if (!on) return;
        on = false;
        sm.unregisterListener(this);
        if (lm != null) { lm.removeUpdates(this); lm.removeNmeaListener(nmea); }
        save(c);
    }

    @Override public void onSensorChanged(SensorEvent e) {
        long now = System.currentTimeMillis();
        switch (e.sensor.getType()) {
            case Sensor.TYPE_LIGHT -> { last.lux = e.values[0]; last.luxAt = now; }
            case Sensor.TYPE_AMBIENT_TEMPERATURE -> { last.temp = e.values[0]; last.tempAt = now; }
            case Sensor.TYPE_RELATIVE_HUMIDITY -> { last.humid = e.values[0]; last.humidAt = now; }
            case Sensor.TYPE_ROTATION_VECTOR -> { SensorManager.getRotationMatrixFromVector(rot, e.values); turn(now); }
            case Sensor.TYPE_ACCELEROMETER -> { for (int i = 0; i < 3; i++) grav[i] = hasGrav ? grav[i] * .8f + e.values[i] * .2f : e.values[i]; hasGrav = true; }
            case Sensor.TYPE_MAGNETIC_FIELD -> {
                last.trust = e.accuracy;
                if (rotation) return;
                for (int i = 0; i < 3; i++) mag[i] = hasMag ? mag[i] * .8f + e.values[i] * .2f : e.values[i];
                hasMag = true;
                if (hasGrav && SensorManager.getRotationMatrix(rot, null, grav, mag)) turn(now);
            }
            default -> { }
        }
    }

    private void turn(long now) {
        float[] v = ahead(rot);
        sx = sx * .7f + v[0] * .3f; sy = sy * .7f + v[1] * .3f;
        float decl = 0;
        last.trueNorth = last.fixAt > 0;
        if (last.trueNorth) decl = new GeomagneticField((float) last.lat, (float) last.lon, Double.isNaN(last.alt) ? 0 : (float) last.alt, now).getDeclination();
        last.heading = (float) ((Math.toDegrees(Math.atan2(sx, sy)) + decl + 720) % 360);
        last.headingAt = now;
    }

    /** East and north parts of where the phone points: its top edge, or its back when it is held upright. */
    static float[] ahead(float[] r) {
        float x = r[1], y = r[4];
        if (Math.abs(r[7]) > .7f) { x = -r[2]; y = -r[5]; }
        float n = (float) Math.max(1e-6, Math.hypot(x, y));
        return new float[]{x / n, y / n};
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { if (s.getType() == Sensor.TYPE_MAGNETIC_FIELD) last.trust = a; }

    @Override public void onLocationChanged(Location l) {
        boolean gps = LocationManager.GPS_PROVIDER.equals(l.getProvider()); long now = System.currentTimeMillis();
        if (gps) gpsAt = now; else if (now - gpsAt < 15000) return; // the network's fix is only for where GPS has none
        last.lat = l.getLatitude(); last.lon = l.getLongitude(); last.acc = l.hasAccuracy() ? l.getAccuracy() : -1; last.fixAt = Math.min(now, l.getTime());
        last.speed = l.hasSpeed() ? l.getSpeed() : 0;
        last.bearing = l.hasBearing() && last.speed > 1 ? l.getBearing() : -1;
        if (now - mslAt < 10000) { last.alt = mslAlt; last.msl = true; }
        else { last.alt = l.hasAltitude() ? l.getAltitude() : Double.NaN; last.msl = false; }
    }
    @Override public void onStatusChanged(String p, int s, Bundle b) { }
    @Override public void onProviderEnabled(String p) { }
    @Override public void onProviderDisabled(String p) { }

    /** Metres above sea level from a GGA sentence of the GPS chip, else NaN. Location itself gives them above an ellipsoid, tens of metres off. */
    static double gga(String s) {
        if (s == null || s.length() < 7 || !s.startsWith("GGA", 3)) return Double.NaN;
        String[] f = s.split(",");
        try { return f.length > 10 && !f[6].equals("0") && !f[9].isEmpty() ? Double.parseDouble(f[9]) : Double.NaN; } catch (NumberFormatException e) { return Double.NaN; }
    }

    /** Sunrise and sunset in ms for the day of `now`, or null where the sun does neither. */
    static long[] sun(double lat, double lon, java.time.ZonedDateTime now) {
        double noonUtc = now.toLocalDate().atTime(12, 0).atZone(now.getZone()).toEpochSecond() / 86400.0 + 2440587.5;
        double n = Math.round(noonUtc - 2451545.0 + lon / 360), j = n - lon / 360 + .0008, m = Math.toRadians((357.5291 + .98560028 * j) % 360);
        double eq = 1.9148 * Math.sin(m) + .02 * Math.sin(2 * m) + .0003 * Math.sin(3 * m), lam = Math.toRadians((Math.toDegrees(m) + eq + 180 + 102.9372) % 360);
        double transit = 2451545.0 + j + .0053 * Math.sin(m) - .0069 * Math.sin(2 * lam), d = Math.asin(Math.sin(lam) * Math.sin(Math.toRadians(23.4397)));
        double f = Math.toRadians(lat), cos = (Math.sin(Math.toRadians(-.833)) - Math.sin(f) * Math.sin(d)) / (Math.cos(f) * Math.cos(d));
        if (cos < -1 || cos > 1) return null;
        double w = Math.toDegrees(Math.acos(cos)) / 360;
        return new long[]{Math.round((transit - w - 2440587.5) * 86400000), Math.round((transit + w - 2440587.5) * 86400000)};
    }
}
