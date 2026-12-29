package app.glasshome.tv;
import android.content.Context;
import android.graphics.*;
import android.media.ExifInterface;
import java.io.*;
import java.util.*;
/** Opens pictures safely: large ones are read small, and phone photos are turned the right way up. */
final class Photos {
    private static final Map<String, Bitmap> faces = new HashMap<String, Bitmap>();
    static void forget() { faces.clear(); Scene.shown = ""; }
    static String slug(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{Nd}]+", ""); }
    /** The person's picture: a file with their name, or the only file there for the first person. */
    static Bitmap face(Context c, String name, boolean first) {
        String k = slug(name) + first; if (faces.containsKey(k)) return faces.get(k); Bitmap b = null; File d = c.getExternalFilesDir("people"); File[] f = d == null ? null : d.listFiles(); File hit = null;
        if (f != null) { for (File x : f) { String n = x.getName(); int dot = n.lastIndexOf('.'); if (slug(dot > 0 ? n.substring(0, dot) : n).equals(slug(name))) hit = x; } if (hit == null && first && f.length == 1) hit = f[0]; }
        if (hit != null) { int s = U.p(180); Bitmap src = load(c, hit, null, s, s); if (src != null) { b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); cover(new Canvas(b), src, s, s); src.recycle(); } } faces.put(k, b); return b;
    }
    static void cover(Canvas c, Bitmap b, int w, int h) { float k = Math.max(w / (float) b.getWidth(), h / (float) b.getHeight()), x = (w - b.getWidth() * k) / 2, y = (h - b.getHeight() * k) / 2; c.drawBitmap(b, null, new RectF(x, y, w - x, h - y), new Paint(Paint.FILTER_BITMAP_FLAG)); }
    static Bitmap load(Context c, File f, String asset, int w, int h) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; read(c, f, asset, o); int s = 1; int small = Math.min(o.outWidth, o.outHeight), need = Math.max(1, Math.min(w, h)); while (small / (s * 2) >= need && s < 64) s *= 2;
            o = new BitmapFactory.Options(); o.inSampleSize = s; Bitmap b = read(c, f, asset, o); if (b == null || f == null) return b; int t = new ExifInterface(f.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1), a = t == 6 ? 90 : t == 3 ? 180 : t == 8 ? 270 : 0; if (a == 0) return b;
            Matrix m = new Matrix(); m.setRotate(a); Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true); if (r != b) b.recycle(); return r;
        } catch (IOException e) { return null; } catch (RuntimeException e) { return null; } catch (OutOfMemoryError e) { return null; }
    }
    private static Bitmap read(Context c, File f, String asset, BitmapFactory.Options o) throws IOException { InputStream i = f != null ? new FileInputStream(f) : c.getAssets().open(asset); try { return BitmapFactory.decodeStream(i, null, o); } finally { i.close(); } }
}
