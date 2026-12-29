package app.dotwidgets;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;

/** The colours that the person picked for all widgets, and how much of the Home screen shows through. */
final class Look {
    static final int BACK = 0xFF1C1C1C;
    /** The look of the first versions: light dots on a solid dark card. */
    static final Look CLASSIC = new Look(0, BACK, Dot.FG, Dot.HOT);

    /** clear: how transparent the card is, in per cent. */
    final int clear, back, font, hot;

    Look(int clear, int back, int font, int hot) { this.clear = Math.max(0, Math.min(100, clear)); this.back = back | 0xFF000000; this.font = font | 0xFF000000; this.hot = hot | 0xFF000000; }

    static Look of(Context c) { SharedPreferences p = Store.p(c); return new Look(p.getInt("clear", 100), p.getInt("back", BACK), p.getInt("font", Dot.FG), p.getInt("hot", Dot.HOT)); }

    static float light(int c) { return Color.luminance(c); }
    /** How well two colours can be told apart, from 1 to 21. */
    static float contrast(int a, int b) { float x = light(a), y = light(b); return (Math.max(x, y) + .05f) / (Math.min(x, y) + .05f); }
    static int on(int c) { return light(c) < .45f ? 0xFFFFFFFF : 0xFF000000; }

    boolean dark() { return light(font) < .3f; }
    float solid() { return 1 - clear / 100f; }
    /** How much darker the foot of the card is than its top. */
    float shade() { float s = solid(); return (light(back) < .1f ? .6f : .1f) * s * s * s; }
    int foot() { float k = 1 - shade(); return Color.rgb(Math.round(Color.red(back) * k), Math.round(Color.green(back) * k), Math.round(Color.blue(back) * k)); }

    /** The faces are written in the classic colours. This gives the person's own: greys become a share of the font colour, so they suit any ground. */
    int map(int c) {
        if (this == CLASSIC) return c;
        if (c == Dot.HOT) return hot;
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        if (c == 0xFFFFFFFF) return on(hot); // only ever stands on the highlight
        if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 10) return c;
        float l = Math.max(0, Math.min(1, (g - 0x15) / (float) (0xF2 - 0x15))), k = clear / 100f;
        l = l > .97f ? 1 : l < .3f ? l + .2f * k : l + (1 - l) * .75f * k; // on a wallpaper dim words need more strength
        return Math.round(255 * l) << 24 | font & 0xFFFFFF;
    }

    /** Puts what belongs under the dots: a soft edge that keeps them readable on a wallpaper and, for pictures in the app, the card itself, with a thin frame where one should see its size. unit, radius: in pixels. */
    void under(Bitmap b, float unit, float radius, boolean ground, boolean frame) {
        Canvas c = new Canvas(b); Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OVER));
        if (clear > 0) {
            Paint blur = new Paint(); blur.setMaskFilter(new BlurMaskFilter(Math.max(1, 2 * unit), BlurMaskFilter.Blur.NORMAL)); int[] at = new int[2];
            Bitmap edge = b.extractAlpha(blur, at); p.setColor((dark() ? 0xFFFFFF : 0) | Math.round(2.3f * clear) << 24);
            for (int i = 0; i < 2; i++) c.drawBitmap(edge, at[0], at[1], p); // twice, as once is too faint on a bright sky
            edge.recycle();
        }
        if (!ground) return;
        p.setColor(0xFF000000); p.setAlpha(Math.round(255 * solid())); p.setShader(new LinearGradient(0, 0, 0, b.getHeight(), back, foot(), Shader.TileMode.CLAMP));
        c.drawRoundRect(0, 0, b.getWidth(), b.getHeight(), radius, radius, p);
        if (frame && clear > 0) { p.setShader(null); p.setXfermode(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(unit); p.setColor(font & 0xFFFFFF | 0x40000000); c.drawRoundRect(unit / 2, unit / 2, b.getWidth() - unit / 2, b.getHeight() - unit / 2, radius, radius, p); }
    }
}
