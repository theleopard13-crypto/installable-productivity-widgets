package app.dotwidgets;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** The name and picture of the phone's owner, for the list of all details. Both stay in the app's own storage and out of cloud backups. */
final class Owner {
    private static final int SIDE = 512;
    private static Bitmap face; private static long faceAt;

    private static File file(Context c) { return new File(c.getFilesDir(), "owner.png"); }
    static android.content.SharedPreferences p(Context c) { return c.getSharedPreferences("owner", 0); }
    static boolean shown(Context c) { return p(c).getBoolean("on", true); }
    static String name(Context c) { return p(c).getString("name", "").trim(); }

    static synchronized Bitmap face(Context c) {
        File f = file(c); if (!f.exists()) { face = null; faceAt = 0; return null; }
        if (face == null || faceAt != f.lastModified()) { face = BitmapFactory.decodeFile(f.getPath()); faceAt = f.lastModified(); }
        return face;
    }

    static synchronized void remove(Context c) { file(c).delete(); face = null; faceAt = 0; }

    /** Keeps a small square copy of a picture that the person chose. */
    static void save(Context c, Uri from) throws IOException {
        Bitmap b = square(read(c.getContentResolver(), from));
        synchronized (Owner.class) {
            File t = new File(c.getFilesDir(), "owner.tmp");
            try (OutputStream o = new FileOutputStream(t)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
            if (!t.renameTo(file(c))) throw new IOException("rename");
            face = b; faceAt = file(c).lastModified();
        }
    }

    private static Bitmap read(ContentResolver r, Uri from) throws IOException {
        if (Build.VERSION.SDK_INT >= 28) return ImageDecoder.decodeBitmap(ImageDecoder.createSource(r, from), (d, info, s) -> { // turns the picture upright by itself
            float k = Math.min(1, SIDE / (float) Math.min(info.getSize().getWidth(), info.getSize().getHeight()));
            d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE); d.setTargetSize(Math.max(1, Math.round(info.getSize().getWidth() * k)), Math.max(1, Math.round(info.getSize().getHeight() * k)));
        });
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
        try (InputStream i = r.openInputStream(from)) { BitmapFactory.decodeStream(i, null, o); }
        o.inJustDecodeBounds = false; o.inSampleSize = Math.max(1, Integer.highestOneBit(Math.max(1, Math.min(o.outWidth, o.outHeight) / SIDE)));
        Bitmap b; try (InputStream i = r.openInputStream(from)) { b = BitmapFactory.decodeStream(i, null, o); }
        if (b == null) throw new IOException("not a picture");
        int turn; try (InputStream i = r.openInputStream(from)) { turn = switch (new ExifInterface(i).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) { case 3 -> 180; case 6 -> 90; case 8 -> 270; default -> 0; }; } catch (IOException e) { turn = 0; }
        if (turn == 0) return b;
        Matrix m = new Matrix(); m.setRotate(turn); return Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
    }

    /** The middle of a wide picture; of a tall one a part nearer the top, where the face is. */
    private static Bitmap square(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight(), n = Math.min(w, h);
        Bitmap s = Bitmap.createBitmap(b, (w - n) / 2, Math.round((h - n) * .3f), n, n);
        return n > SIDE ? Bitmap.createScaledBitmap(s, SIDE, SIDE, true) : s;
    }
}
