package app.dotwidgets;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.function.IntConsumer;

/** Colours, transparency and the owner, for all widgets. The top of the list widget shows each change at once, on the phone's own wallpaper. */
public class LookActivity extends Activity {
    private static final int[] BACKS = {Look.BACK, 0xFF000000, 0xFF37474F, 0xFF0D2A57, 0xFF004D4D, 0xFF123D22, 0xFF5A1020, 0xFF35185E, 0xFF4A2D1B, 0xFF9E9E9E, 0xFFF5EBD7, 0xFFFFFFFF},
        FONTS = {Dot.FG, 0xFF111111, 0xFFFFE9C4, 0xFFFFD93B, 0xFFB6FF5C, 0xFF3DDC84, 0xFF4DE8F4, 0xFF8AB8FF, 0xFFFF9EC4, 0xFFFF5A52, 0xFFFF8A3C, 0xFFC9A2FF},
        HOTS = {Dot.HOT, 0xFFFFD93B, 0xFF3DDC84, 0xFF4DE8F4, 0xFF3D8BFF, 0xFFA56BFF, 0xFFFF4FA0, 0xFFE0202A, 0xFFFFFFFF, 0xFF111111};
    private static final String[] BACK_NAMES = {"Charcoal", "Black", "Slate", "Navy", "Teal", "Forest", "Maroon", "Purple", "Brown", "Grey", "Cream", "White"},
        FONT_NAMES = {"White", "Black", "Cream", "Yellow", "Lime", "Green", "Cyan", "Sky", "Pink", "Red", "Orange", "Lilac"},
        HOT_NAMES = {"Orange", "Yellow", "Green", "Cyan", "Blue", "Purple", "Pink", "Red", "White", "Black"};
    private static final int PICK = 7;

    private ImageView preview, face; private LinearLayout backs, fonts, hots, owner; private TextView percent, hint; private SeekBar clear; private Button drop; private ScrollView scroll;
    private Data data; private int wide;
    private final Runnable draw = this::draw;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        wide = Math.min(getResources().getDisplayMetrics().widthPixels - dp(24), dp(460));
        LinearLayout page = column(); page.setFocusableInTouchMode(true); // or the name would take the focus, and the keyboard the screen
        preview = new ImageView(this); preview.setScaleType(ImageView.ScaleType.MATRIX);
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(wide, Math.min(dp(236), getResources().getDisplayMetrics().heightPixels / 3)); at.gravity = Gravity.CENTER_HORIZONTAL; at.topMargin = at.bottomMargin = dp(12); page.addView(preview, at);
        LinearLayout list = column(); list.setPadding(dp(18), dp(6), dp(18), dp(28));

        LinearLayout row = row(); row.addView(title("Background transparency"), new LinearLayout.LayoutParams(0, -2, 1)); percent = title(""); row.addView(percent); list.addView(row);
        clear = new SeekBar(this); clear.setMax(100); clear.setMinimumHeight(dp(48)); clear.setContentDescription("Background transparency, per cent"); list.addView(clear, new LinearLayout.LayoutParams(-1, dp(48)));
        clear.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean byHand) { percent.setText(v + "%"); if (byHand) put("clear", v); }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        backs = colours(list, "Background colour"); fonts = colours(list, "Font colour"); hots = colours(list, "Highlight colour");
        hint = text("", 14); hint.setTextColor(0xFFFFB199); hint.setPadding(0, dp(10), 0, 0); list.addView(hint);
        list.addView(button("Reset colours", () -> { Store.p(this).edit().remove("clear").remove("back").remove("font").remove("hot").apply(); show(); }), wrap(14));

        owner = column(); list.addView(owner);
        TextView head = title("Owner, on the All in one widget"); head.setPadding(0, dp(26), 0, dp(4)); owner.addView(head);
        Switch on = new Switch(this); on.setText("Show name and picture"); on.setTextSize(16); on.setTextColor(Dot.FG); on.setMinHeight(dp(48)); on.setChecked(Owner.shown(this));
        on.setOnCheckedChangeListener((CompoundButton x, boolean v) -> { Owner.p(this).edit().putBoolean("on", v).apply(); redraw(); }); owner.addView(on, new LinearLayout.LayoutParams(-1, -2));
        EditText name = new EditText(this); name.setId(android.R.id.edit); name.setText(Owner.name(this)); name.setHint("Owner's name"); name.setTextSize(17); name.setTextColor(Dot.FG); name.setHintTextColor(Dot.DIM); name.setSingleLine(true);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS); name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        name.setBackgroundResource(R.drawable.field); name.setPadding(dp(18), dp(14), dp(18), dp(14)); owner.addView(name, new LinearLayout.LayoutParams(-1, -2));
        name.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int n, int m) { }
            @Override public void onTextChanged(CharSequence s, int a, int n, int m) { }
            @Override public void afterTextChanged(Editable e) { Owner.p(LookActivity.this).edit().putString("name", e.toString()).apply(); redraw(); }
        });
        LinearLayout pic = row(); pic.setPadding(0, dp(12), 0, 0);
        face = new ImageView(this); face.setScaleType(ImageView.ScaleType.CENTER_CROP); face.setClipToOutline(true); GradientDrawable round = new GradientDrawable(); round.setShape(GradientDrawable.OVAL); round.setColor(0xFF2A2B2D); face.setBackground(round);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(dp(56), dp(56)); fp.rightMargin = dp(12); pic.addView(face, fp);
        pic.addView(button("Choose picture", this::pick)); drop = button("Remove", () -> { Owner.remove(this); redraw(); }); pic.addView(drop); owner.addView(pic);
        TextView note = text("The name and picture stay on this phone. Anyone who sees your Home screen can see them.", 14); note.setTextColor(0xFFA8A8A6); note.setPadding(0, dp(10), 0, 0); owner.addView(note);
        list.addView(button("Done", this::finish), wrap(22));

        scroll = new ScrollView(this); scroll.setBackgroundColor(0xFF17181A); scroll.addView(list); page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);
        if (b == null && "owner".equals(getIntent().getAction())) scroll.post(() -> scroll.scrollTo(0, owner.getTop()));
    }

    @Override protected void onResume() { super.onResume(); data = Data.read(this); show(); }
    @Override protected void onPause() { super.onPause(); W.refresh(this); }

    private void put(String what, int v) { Store.p(this).edit().putInt(what, v).apply(); if (what.equals("clear")) redraw(); else show(); }

    /** Marks what is chosen and draws the preview. */
    private void show() {
        Look l = Look.of(this); clear.setProgress(l.clear); percent.setText(l.clear + "%");
        swatches(backs, "back", l.back, BACKS, BACK_NAMES); swatches(fonts, "font", l.font, FONTS, FONT_NAMES); swatches(hots, "hot", l.hot, HOTS, HOT_NAMES);
        redraw();
    }

    private void redraw() { preview.removeCallbacks(draw); preview.post(draw); }

    private void draw() {
        data.style(this); Look l = data.look;
        // the top of the real thing, as large as it is on a full screen
        Bitmap b = Cards.paint(Cards.ALL, data, wide, Math.round(wide * 1.9f), true, true); preview.setImageBitmap(b); preview.setContentDescription("Preview of the All in one widget");
        Bitmap f = Owner.face(this); face.setImageBitmap(f); face.setContentDescription(f == null ? "No picture yet" : "Owner's picture"); drop.setVisibility(f == null ? View.GONE : View.VISIBLE);
        boolean font = l.clear < 60 && Look.contrast(l.font, l.back) < 2.5f, hot = l.clear < 60 && Look.contrast(l.hot, l.back) < 1.7f;
        hint.setText(font ? "The font colour is hard to read on this background. Pick a lighter or darker one." : "The highlight colour is hard to see on this background."); hint.setVisibility(font || hot ? View.VISIBLE : View.GONE);
    }

    // ---- colours

    private LinearLayout colours(LinearLayout list, String name) {
        TextView t = title(name); t.setPadding(0, dp(16), 0, dp(6)); list.addView(t);
        HorizontalScrollView s = new HorizontalScrollView(this); s.setHorizontalScrollBarEnabled(false); LinearLayout r = row(); s.addView(r); list.addView(s); return r;
    }

    private void swatches(LinearLayout r, String what, int now, int[] colours, String[] names) {
        r.removeAllViews(); boolean known = false;
        for (int i = 0; i < colours.length; i++) { int c = colours[i]; known |= c == now; r.addView(swatch(new int[]{c, c}, c == now, names[i], () -> put(what, c))); }
        r.addView(swatch(RAINBOW, !known, "Your own colour", () -> mix(what, now)), 0);
    }

    private static final int[] RAINBOW = {0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};

    private View swatch(int[] c, boolean on, String says, Runnable r) {
        GradientDrawable ring = new GradientDrawable(); ring.setShape(GradientDrawable.OVAL); ring.setColor(0); ring.setStroke(dp(on ? 3 : 1), on ? 0xFFFFFFFF : 0xFF55565A);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, c); d.setShape(GradientDrawable.OVAL); if (c == RAINBOW) d.setGradientType(GradientDrawable.SWEEP_GRADIENT);
        android.graphics.drawable.LayerDrawable both = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{ring, d}); int in = dp(on ? 6 : 4); both.setLayerInset(1, in, in, in, in);
        View v = new View(this); v.setBackground(both); v.setContentDescription(says); v.setSelected(on); v.setOnClickListener(x -> r.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(48), dp(48)); p.rightMargin = dp(6); v.setLayoutParams(p); return v;
    }

    /** Any colour, by hue, strength and brightness. */
    private void mix(String what, int now) {
        float[] hsv = new float[3]; Color.colorToHSV(now, hsv);
        LinearLayout l = column(); l.setPadding(dp(22), dp(16), dp(22), 0); TextView show = text("", 16); show.setGravity(Gravity.CENTER); l.addView(show, new LinearLayout.LayoutParams(-1, dp(64)));
        Runnable paint = () -> { int c = Color.HSVToColor(hsv); GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(dp(14)); g.setStroke(dp(1), 0xFF55565A); show.setBackground(g); show.setTextColor(Look.on(c)); show.setText(String.format(java.util.Locale.US, "#%06X", c & 0xFFFFFF)); };
        slider(l, "Colour", 360, Math.round(hsv[0]), v -> { hsv[0] = v % 360; if (hsv[1] < .05f) hsv[1] = 1; if (hsv[2] < .1f) hsv[2] = 1; paint.run(); });
        slider(l, "Strength", 100, Math.round(hsv[1] * 100), v -> { hsv[1] = v / 100f; paint.run(); });
        slider(l, "Brightness", 100, Math.round(hsv[2] * 100), v -> { hsv[2] = v / 100f; paint.run(); });
        paint.run();
        new AlertDialog.Builder(this).setTitle("Your own colour").setView(l).setNegativeButton("Cancel", null).setPositiveButton("Use it", (x, y) -> put(what, Color.HSVToColor(hsv))).show();
    }

    private void slider(LinearLayout to, String name, int max, int at, IntConsumer r) {
        TextView t = text(name, 14); t.setPadding(0, dp(12), 0, 0); to.addView(t);
        SeekBar s = new SeekBar(this); s.setMax(max); s.setProgress(at); s.setContentDescription(name);
        if (max == 360) { GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, RAINBOW); g.setCornerRadius(dp(4)); g.setSize(-1, dp(8)); s.setProgressDrawable(new android.graphics.drawable.InsetDrawable(g, 0, dp(14), 0, dp(14))); }
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar x, int v, boolean byHand) { if (byHand) r.accept(v); }
            @Override public void onStartTrackingTouch(SeekBar x) { }
            @Override public void onStopTrackingTouch(SeekBar x) { }
        });
        to.addView(s, new LinearLayout.LayoutParams(-1, dp(44)));
    }

    // ---- the picture

    /** The phone's own picker gives the app this one picture, so no permission is needed. */
    private void pick() {
        try { startActivityForResult(Build.VERSION.SDK_INT >= 33 ? new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*") : new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK); }
        catch (ActivityNotFoundException e) { try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK); } catch (ActivityNotFoundException none) { Toast.makeText(this, "This phone has no app to choose pictures with", Toast.LENGTH_LONG).show(); } }
    }

    @Override protected void onActivityResult(int code, int result, Intent i) {
        if (code != PICK || result != RESULT_OK || i == null || i.getData() == null) return;
        Uri u = i.getData(); android.content.Context c = getApplicationContext();
        new Thread(() -> {
            boolean ok; try { Owner.save(c, u); ok = true; } catch (java.io.IOException | RuntimeException e) { ok = false; }
            boolean done = ok; new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> { if (done) { if (!isDestroyed()) redraw(); W.refresh(c); } else Toast.makeText(c, "That picture could not be opened. Try another one", Toast.LENGTH_LONG).show(); });
        }).start();
    }

    // ---- small parts

    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private TextView text(String s, float size) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(Dot.FG); return t; }
    private TextView title(String s) { TextView t = text(s, 16); t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD); t.setPadding(0, dp(12), 0, 0); return t; }
    private Button button(String s, Runnable r) { Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setOnClickListener(v -> r.run()); return b; }
    private LinearLayout.LayoutParams wrap(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.topMargin = dp(top); return p; }
}
