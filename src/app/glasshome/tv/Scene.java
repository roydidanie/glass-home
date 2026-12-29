package app.glasshome.tv;
import android.content.Context;
import android.graphics.*;
import java.io.*;
import java.util.*;
/** Photo backgrounds. One picture is prepared at a time, together with a small blurred copy that all the glass uses. */
final class Scene {
    /** How bright the photo is, 0 to 1. Bright photos get darker glass so white text stays readable. */
    static float bright;
    static Bitmap soft; static String shown = "";
    static final String[] MORNING = {"m1", "m2", "m3", "m4"}, DAY = {"d1", "d2", "d3", "d4", "d5"}, EVENING = {"e1", "e2", "e3", "e4"}, NIGHT = {"n1", "n2", "n3"};
    static File[] mine(Context c) {
        File d = c.getExternalFilesDir("wallpapers"); File[] f = d == null ? null : d.listFiles(); if (f == null) return new File[0];
        List<File> l = new ArrayList<File>(); for (File x : f) if (x.isFile() && x.length() > 0) l.add(x); Collections.sort(l); return l.toArray(new File[0]);
    }
    static String pick(Context x, Look k) {
        String w = k.get("wallpaper"); Calendar c = Calendar.getInstance(); int h = c.get(Calendar.HOUR_OF_DAY), extra = Integer.parseInt(k.get("random")); long now = c.getTimeInMillis(); int turn = (int) ((now + c.getTimeZone().getOffset(now)) / 60000 / k.minutes()) + extra;
        if (w.equals("My photos")) { File[] f = mine(x); if (f.length > 0) return f[turn % f.length].getPath(); }
        if (w.equals("Random")) { List<String> l = new ArrayList<String>(); for (String[] s : new String[][]{MORNING, DAY, EVENING, NIGHT}) l.addAll(Arrays.asList(s)); return l.get((int) (turn * 7L % l.size())); }
        String[] s = h < 5 || h >= 19 ? NIGHT : h < 12 ? MORNING : h < 17 ? DAY : EVENING; return s[turn % s.length];
    }
    static Bitmap make(Context x, String n) {
        int w = Math.round(1280 * U.S), h = Math.round(720 * U.S); Bitmap src = Photos.load(x, n.startsWith("/") ? new File(n) : null, "wall/" + n + ".jpg", w, h); Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b); c.drawColor(0xFF10202C);
        if (src != null) { Photos.cover(c, src, w, h); src.recycle(); } soft = blur(b); int top = Math.round(255 * (0.42f + 0.2f * bright)) << 24, low = Math.round(255 * (0.5f + 0.1f * bright)) << 24; Paint q = new Paint(Paint.DITHER_FLAG);
        q.setShader(new LinearGradient(0, 0, 0, h * 0.24f, top, 0, Shader.TileMode.CLAMP)); c.drawRect(0, 0, w, h * 0.24f, q); q.setShader(new LinearGradient(0, h * 0.4f, 0, h, 0, low, Shader.TileMode.CLAMP)); c.drawRect(0, h * 0.4f, w, h, q); shown = n; return b;
    }
    private static Bitmap blur(Bitmap b) {
        int w = 256, h = 144; Bitmap s = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(b, w * 2, h * 2, true), w, h, true).copy(Bitmap.Config.ARGB_8888, true); int[] a = new int[w * h], t = new int[w * h]; s.getPixels(a, 0, w, 0, 0, w, h);
        for (int n = 0; n < 3; n++) { pass(a, t, w, h, 1, w, 6); pass(t, a, h, w, w, 1, 6); } long sum = 0; for (int v : a) sum += (v >> 16 & 255) * 3 + (v >> 8 & 255) * 6 + (v & 255); bright = Math.max(0, Math.min(1, (sum / (a.length * 2550f) - 0.2f) / 0.5f)); s.setPixels(a, 0, w, 0, 0, w, h); return s;
    }
    static void pass(int[] in, int[] out, int len, int rows, int step, int stride, int rad) {
        int n = 2 * rad + 1;
        for (int y = 0; y < rows; y++) { int r = 0, g = 0, b = 0, o = y * stride;
            for (int k = -rad; k <= rad; k++) { int v = in[o + Math.max(0, Math.min(len - 1, k)) * step]; r += v >> 16 & 255; g += v >> 8 & 255; b += v & 255; }
            for (int x = 0; x < len; x++) { out[o + x * step] = 0xFF000000 | r / n << 16 | g / n << 8 | b / n; int p = in[o + Math.min(len - 1, x + rad + 1) * step], m = in[o + Math.max(0, x - rad) * step]; r += (p >> 16 & 255) - (m >> 16 & 255); g += (p >> 8 & 255) - (m >> 8 & 255); b += (p & 255) - (m & 255); } }
    }
}
