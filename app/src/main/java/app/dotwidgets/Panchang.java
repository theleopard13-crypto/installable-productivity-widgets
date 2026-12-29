package app.dotwidgets;

/** The Hindu lunar day, worked out from the places of the sun and moon (Meeus, good to about 2 minutes). */
final class Panchang {
    static final String[] TITHI = {"PRATIPADA", "DWITIYA", "TRITIYA", "CHATURTHI", "PANCHAMI", "SHASHTHI", "SAPTAMI", "ASHTAMI", "NAVAMI", "DASHAMI", "EKADASHI", "DWADASHI", "TRAYODASHI", "CHATURDASHI", "PURNIMA", "AMAVASYA"};
    static final String[] TITHI_HI = {"प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पंचमी", "षष्ठी", "सप्तमी", "अष्टमी", "नवमी", "दशमी", "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "पूर्णिमा", "अमावस्या"};
    static final String[] MONTH = {"CHAITRA", "VAISHAKH", "JYESHTHA", "ASHADH", "SHRAVAN", "BHADRAPAD", "ASHWIN", "KARTIK", "MARGASHIRSH", "PAUSH", "MAGH", "PHALGUN"};
    static final String[] MONTH_HI = {"चैत्र", "वैशाख", "ज्येष्ठ", "आषाढ़", "श्रावण", "भाद्रपद", "आश्विन", "कार्तिक", "मार्गशीर्ष", "पौष", "माघ", "फाल्गुन"};
    private static final int[][] MOON = { // D, M, M', F, millionths of a degree
        {0,0,1,0,6288774},{2,0,-1,0,1274027},{2,0,0,0,658314},{0,0,2,0,213618},{0,1,0,0,-185116},{0,0,0,2,-114332},{2,0,-2,0,58793},{2,-1,-1,0,57066},{2,0,1,0,53322},{2,-1,0,0,45758},
        {0,1,-1,0,-40923},{1,0,0,0,-34720},{0,1,1,0,-30383},{2,0,0,-2,15327},{0,0,1,2,-12528},{0,0,1,-2,10980},{4,0,-1,0,10675},{0,0,3,0,10034},{4,0,-2,0,8548},{2,1,-1,0,-7888},
        {2,1,0,0,-6766},{1,0,-1,0,-5163},{1,1,0,0,4987},{2,-1,1,0,4036},{2,0,2,0,3994},{4,0,0,0,3861},{2,0,-3,0,3665},{0,1,-2,0,-2689},{2,0,-1,2,-2602},{2,-1,-2,0,2390},
        {1,0,1,0,-2348},{2,-2,0,0,2236},{0,1,2,0,-2120},{0,2,0,0,-2069},{2,-2,-1,0,2048},{2,0,1,-2,-1773},{2,0,0,2,-1595},{4,-1,-1,0,1215},{0,0,2,2,-1110}};

    int number;      // 1 to 30, from the new moon
    long ends;       // ms
    double phase;    // degrees of the moon from the sun
    int month;       // 0 Chaitra; by the North Indian (purnimanta) count
    boolean extra;   // adhik maas

    private static Panchang last; private static long lastAt;

    static synchronized Panchang at(long ms) {
        if (last == null || Math.abs(ms - lastAt) > 60000 || ms >= last.ends) { last = new Panchang(ms); lastAt = ms; }
        return last;
    }

    private Panchang(long ms) {
        phase = phase(ms); number = (int) (phase / 12) + 1;
        ends = when(ms, number * 12 % 360, ms, ms + 28L * 3600000);
        long day = 86400000, a = ms - (long) (phase / 360 * 29.53 * day), b = ms + (long) ((360 - phase) / 360 * 29.53 * day);
        int s0 = sign(when(ms, 0, a - 2 * day, Math.min(ms, a + 2 * day))), s1 = sign(when(ms, 0, Math.max(ms, b - 2 * day), b + 2 * day));
        extra = s0 == s1;
        month = (s0 + 1) % 12;
        if (number > 15 && !extra) month = (month + 1) % 12;
    }

    String tithi(boolean hindi) { int i = number == 30 ? 15 : (number - 1) % 15; return (hindi ? TITHI_HI : TITHI)[i]; }
    String month(boolean hindi) { return (extra ? hindi ? "अधिक " : "ADHIK " : "") + (hindi ? MONTH_HI : MONTH)[month]; }
    String half(boolean hindi) { return number <= 15 ? hindi ? "शुक्ल" : "SHUKLA" : hindi ? "कृष्ण" : "KRISHNA"; }

    /** When the phase passes `goal`, between lo and hi. */
    private static long when(long ms, double goal, long lo, long hi) {
        while (hi - lo > 1000) { long mid = (lo + hi) / 2; if ((phase(mid) - goal + 540) % 360 - 180 < 0) lo = mid; else hi = mid; }
        return hi;
    }

    private static double t(long ms) { return ((ms + 70000) / 86400000.0 + 2440587.5 - 2451545.0) / 36525; } // 70 s: clock time to dynamical time

    private static double sun(double t) {
        double m = Math.toRadians(357.52911 + 35999.05029 * t - .0001537 * t * t);
        return 280.46646 + 36000.76983 * t + .0003032 * t * t + (1.914602 - .004817 * t) * Math.sin(m) + (.019993 - .000101 * t) * Math.sin(2 * m) + .000289 * Math.sin(3 * m) - .00569;
    }

    /** The sidereal sign of the sun, 0 Mesha to 11 Meena (Lahiri). */
    private static int sign(long ms) { double t = t(ms); return (int) (((sun(t) - 23.853 - 1.3970 * t) % 360 + 360) % 360 / 30); }

    static double phase(long ms) {
        double t = t(ms), l = 218.3164477 + 481267.88123421 * t - .0015786 * t * t, d = 297.8501921 + 445267.1114034 * t - .0018819 * t * t, m = 357.5291092 + 35999.0502909 * t - .0001536 * t * t,
            n = 134.9633964 + 477198.8675055 * t + .0087414 * t * t, f = 93.2720950 + 483202.0175233 * t - .0036539 * t * t, e = 1 - .002516 * t, sum = 0;
        for (int[] k : MOON) sum += k[4] * Math.pow(e, Math.abs(k[1])) * Math.sin(Math.toRadians(k[0] * d + k[1] * m + k[2] * n + k[3] * f));
        sum += 3958 * Math.sin(Math.toRadians(119.75 + 131.849 * t)) + 1962 * Math.sin(Math.toRadians(l - f)) + 318 * Math.sin(Math.toRadians(53.09 + 479264.29 * t));
        return ((l + sum / 1e6 - sun(t)) % 360 + 360) % 360;
    }
}
