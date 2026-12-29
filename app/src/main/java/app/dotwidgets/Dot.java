package app.dotwidgets;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;

/** Dot-matrix drawing on a canvas measured in card units: W x H, the shorter side is 160. */
final class Dot {
    static final int FG = 0xFFF2F2EE, DIM = 0xFF8E8E8C, FAINT = 0xFF3A3B3C, HOT = 0xFFFF4A1C;
    /** 5x7 glyphs for ' '..'~', 5 columns each, top bit lowest. */
    private static final String F =
        "000000000000005F00000007000700147F147F14242A7F2A12231308646236495620500005030000001C2241000041221C00"
      + "14083E081408083E080800503000000808080808006060000020100804023E5149453E00427F40004261514946214145" + "4B31"
      + "1814127F1027454545393C4A49493001710905033649494936064949291E003636000000563600000814224100141414" + "1414"
      + "0041221408020151090632497941" + "3E7E1111117E7F494949363E414141227F4141221C7F494949417F090909013E4149497A"
      + "7F0808087F00417F41002040413F017F081422417F404040407F020C027F7F0408107F3E4141413E7F090909063E4151215E"
      + "7F09192946464949493101017F01013F4040403F1F2040201F3F4038403F631408146307087008076151494543007F414100"
      + "02040810200041417F0004020102044040404040000102040020545454787F48444438384444442038444448" + "7F3854545418"
      + "087E0901020C5252523E7F0804047800447D40002040443D007F1028440000417F40007C041804787C0804047838444444" + "38"
      + "7C14141408081414187C7C080404084854545420043F4440203C4040207C1C2040201C3C4030403C44281028440C5050503C"
      + "4464544C440008364100000" + "07F000000413608001008081008";
    private static final int[] DEG = {0, 7, 5, 7, 0};

    final Canvas c;
    final float W, H;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    private final Look look;

    Dot(Canvas c, float w, float h, Look look) {
        this.c = c; W = w; H = h; this.look = look;
        tp.setTypeface(Typeface.MONOSPACE);
    }

    private static int col(char ch, int i) {
        if (ch == '°') return DEG[i];
        int at = ((ch - 32) * 5 + i) * 2;
        return Integer.parseInt(F.substring(at, at + 2), 16);
    }

    static boolean plain(String s) {
        for (int i = 0; i < s.length(); i++) { char ch = s.charAt(i); if ((ch < 32 || ch > 126) && ch != '°') return false; }
        return true;
    }

    static float width(String s, float d) { return s.isEmpty() ? 0 : (s.length() * 6 - 1) * d; }

    void dot(float x, float y, float r, int color) {
        p.setStyle(Paint.Style.FILL); p.setColor(look.map(color)); c.drawCircle(x, y, r, p);
    }

    /** align: -1 x is the left edge, 0 the centre, 1 the right edge. y is the top. d is the pitch of the dots. */
    void text(String s, float x, float y, float d, int color, int align) {
        float w = width(s, d);
        x -= align < 0 ? 0 : align == 0 ? w / 2 : w;
        p.setStyle(Paint.Style.FILL); p.setColor(look.map(color));
        boolean small = d < 1.7f;
        float r = d * (small ? .5f : .43f);
        for (int i = 0; i < s.length(); i++)
            for (int k = 0; k < 5; k++) {
                int bits = col(s.charAt(i), k);
                for (int row = 0; row < 7; row++) if ((bits >> row & 1) != 0) {
                    float cx = x + (i * 6 + k + .5f) * d, cy = y + (row + .5f) * d;
                    if (small) c.drawRect(cx - r, cy - r, cx + r, cy + r, p); else c.drawCircle(cx, cy, r, p);
                }
            }
    }

    /** Text of the person's own: dots where the font has the letters, the phone's font for other scripts. */
    void own(String s, float x, float y, float d, int color, float max) {
        if (plain(s)) {
            int n = (int) ((max / d + 1) / 6);
            text(s.length() > n ? s.substring(0, Math.max(0, n - 2)) + ".." : s, x, y, d, color, -1);
        } else {
            tp.setColor(look.map(color)); tp.setTextSize(9.6f * d);
            c.drawText(TextUtils.ellipsize(s, tp, max, TextUtils.TruncateAt.END).toString(), x, y + 7 * d, tp);
        }
    }

    float ownWidth(String s, float d) {
        if (plain(s)) return width(s, d);
        tp.setTextSize(9.6f * d); return tp.measureText(s);
    }

    /** Covers a box with the card's own ground but for round holes, a pitch of d apart from (x, y): plain type behind it shows as dots. */
    void mesh(float x0, float y0, float x1, float y1, float x, float y, float d) {
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF000000);
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, H, look.back, look.foot(), android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(x0, y0, x1, y1, p); p.setShader(null);
        p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
        for (float a = x + d / 2 - d * (float) Math.floor((x - x0) / d); a < x1 - d / 2; a += d) for (float b = y + d / 2 - d * (float) Math.floor((y - y0) / d); b < y1; b += d) c.drawCircle(a, b, d * .45f, p);
        p.setXfermode(null);
    }

    /** The digits of a ticking clock, as the phone's own font draws them. y: their top. */
    void digits(String s, float x, float y, float size, int color, int side) {
        tp.setTypeface(Typeface.create("monospace", Typeface.BOLD)); tp.setTextSize(size); tp.setColor(look.map(color)); android.graphics.Rect r = new android.graphics.Rect(); tp.getTextBounds("0", 0, 1, r);
        c.drawText(s, side > 0 ? x - tp.measureText(s) : x, y - r.top, tp); tp.setTypeface(Typeface.MONOSPACE);
    }

    /** A picture in a circle, with a ring of dots round it. */
    void photo(android.graphics.Bitmap b, float x, float y, float r) {
        android.graphics.BitmapShader s = new android.graphics.BitmapShader(b, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP);
        float q = r - 3.2f; android.graphics.Matrix m = new android.graphics.Matrix(); m.setScale(2 * q / b.getWidth(), 2 * q / b.getHeight()); m.postTranslate(x - q, y - q); s.setLocalMatrix(m);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF000000); p.setShader(s); p.setFilterBitmap(true); c.drawCircle(x, y, q, p); p.setShader(null);
        int n = Math.round(r * 2 * (float) Math.PI / 3); for (int i = 0; i < n; i++) { double a = 2 * Math.PI * i / n; dot(x + r * (float) Math.sin(a), y - r * (float) Math.cos(a), .95f, HOT); }
    }

    void line(float x1, float y1, float x2, float y2, float w, int color) {
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(w); p.setColor(look.map(color)); c.drawLine(x1, y1, x2, y2, p);
    }

    void circle(float x, float y, float r, float w, int color) {
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setColor(look.map(color)); c.drawCircle(x, y, r, p);
    }

    /** An outlined pill with a label in it, its right edge at x. */
    void pill(String s, float x, float cy, int color) {
        float w = width(s, 1.1f) + 18;
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(.8f); p.setColor(look.map(color == HOT ? HOT : 0xFF5A5B5C));
        c.drawRoundRect(x - w, cy - 9, x, cy + 9, 9, 9, p);
        text(s, x - w / 2, cy - 3.85f, 1.1f, color, 0);
    }

    /** A ring of n marks, 3 dots deep, lit up to share; the last 3 lit marks are hot. */
    void ring(float x, float y, float r, int n, float share, int lit) {
        int k = Math.round(share * n);
        if (share > 0 && k == 0) k = 1;
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            int color = i >= k ? FAINT : i >= k - 3 ? HOT : lit;
            for (int j = 0; j < 3; j++) {
                float q = r - j * r * .075f;
                dot(x + q * (float) Math.sin(a), y - q * (float) Math.cos(a), r * .026f, color);
            }
        }
    }

    /** Pixel art: '#' in color, 'o' hot. */
    void art(String[] rows, float x, float y, float d, int color) {
        float x0 = x - rows[0].length() * d / 2, y0 = y - rows.length * d / 2;
        for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
            char ch = rows[j].charAt(i);
            if (ch != ' ') dot(x0 + (i + .5f) * d, y0 + (j + .5f) * d, d * .4f, ch == 'o' ? HOT : ch == '.' ? FAINT : color);
        }
    }

    /** A small marker that points down. */
    void tri2(float x, float y, int color) { for (int j = 0; j < 3; j++) for (int i = -2 + j; i <= 2 - j; i++) dot(x + i * 1.9f, y + j * 1.9f, .85f, color); }

    void tri(float x, float y, float s, int dir, int color) {
        android.graphics.Path t = new android.graphics.Path();
        t.moveTo(x - dir * s * .5f, y - s * .6f); t.lineTo(x + dir * s * .6f, y); t.lineTo(x - dir * s * .5f, y + s * .6f); t.close();
        p.setStyle(Paint.Style.FILL); p.setColor(look.map(color)); c.drawPath(t, p);
    }
}
