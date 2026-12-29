package app.glasshome.tv;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.*;
/** The apps on this TV, and their artwork. */
final class Apps {
    static final class App { String pkg, name; ResolveInfo info; Bitmap wide, square, wideInk, squareInk; }
    private static final String[] FIRST = {"com.google.android.youtube.tv", "com.netflix.ninja", "com.amazon.amazonvideo.livingroom", "com.apple.atve.androidtv.appletv", "com.spotify.tv.android", "tv.twitch.android.app", "com.google.android.youtube.tvmusic", "com.android.vending"};
    static List<App> load(Context c) {
        PackageManager pm = c.getPackageManager(); Map<String, App> m = new LinkedHashMap<String, App>();
        for (String cat : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER})
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                String p = r.activityInfo.packageName; if (m.containsKey(p) || p.equals(c.getPackageName()) || p.equals("com.android.tv.settings")) continue;
                App a = new App(); a.pkg = p; a.info = r; a.name = String.valueOf(r.loadLabel(pm)); m.put(p, a);
            }
        return new ArrayList<App>(m.values());
    }
    /** The person's own order first, then the usual favourites, then the rest by name. */
    static List<App> order(List<App> in, Look k, boolean hiddenToo) {
        final List<String> mine = k.list("order"), usual = Arrays.asList(FIRST), hidden = k.list("hidden"); List<App> out = new ArrayList<App>();
        for (App a : in) if (hiddenToo || !hidden.contains(a.pkg)) out.add(a);
        Collections.sort(out, new Comparator<App>() {
            int rank(App a) { int i = mine.indexOf(a.pkg); if (i >= 0) return i; i = usual.indexOf(a.pkg); return i >= 0 ? 1000 + i : 5000; }
            public int compare(App a, App b) { int x = rank(a), y = rank(b); return x != y ? (x < y ? -1 : 1) : a.name.compareToIgnoreCase(b.name); }
        });
        return out;
    }
    static void art(Context c, App a) {
        PackageManager pm = c.getPackageManager();
        try { Drawable d = a.info.activityInfo.loadBanner(pm); if (d == null) d = pm.getApplicationBanner(a.info.activityInfo.applicationInfo); if (d != null) a.wide = cover(d, U.p(250), U.p(141)); } catch (Exception e) { a.wide = null; }
        try { a.square = icon(a.info.loadIcon(pm), U.p(140)); } catch (Exception e) { a.square = null; }
        a.squareInk = ink(a.square); a.wideInk = ink(a.wide);
    }
    /** The drawing on an icon without its background colour, so it can be shown in one tint. */
    private static Bitmap ink(Bitmap b) {
        if (b == null) return null; int w = b.getWidth(), h = b.getHeight(); int[] p = new int[w * h]; b.getPixels(p, 0, w, 0, 0, w, h); int m = Math.max(2, w / 12), bg = p[m * w + w / 2]; int[] v = new int[w * h]; int[] count = new int[442];
        for (int i = 0; i < p.length; i++) { int c = p[i]; float r = Color.red(c) - Color.red(bg), g = Color.green(c) - Color.green(bg), l = Color.blue(c) - Color.blue(bg); v[i] = (int) Math.sqrt(r * r + g * g + l * l); count[Math.min(441, v[i])]++; }
        int left = p.length / 100, top = 441; while (top > 60 && (left -= count[top]) > 0) top--; float low = top * 0.12f; for (int i = 0; i < p.length; i++) { float k = (v[i] - low) / (top - low); p[i] = (int) (255 * Math.max(0, Math.min(1, k))) << 24 | 0xFFFFFF; }
        Bitmap o = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); o.setPixels(p, 0, w, 0, 0, w, h); Bitmap a = o.extractAlpha(); o.recycle(); return a;
    }
    private static Bitmap cover(Drawable d, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); int iw = Math.max(1, d.getIntrinsicWidth()), ih = Math.max(1, d.getIntrinsicHeight()); float k = Math.max(w / (float) iw, h / (float) ih);
        int x = Math.round((w - iw * k) / 2), y = Math.round((h - ih * k) / 2); d.setBounds(x, y, w - x, h - y); d.draw(new Canvas(b)); return b;
    }
    /** New-style icons have a separate background and picture, so they can fill our own square shape. */
    private static Bitmap icon(Drawable d, int s) throws Exception {
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b);
        if (d.getClass().getName().equals("android.graphics.drawable.AdaptiveIconDrawable")) {
            int o = s / 4; for (String part : new String[]{"getBackground", "getForeground"}) { Drawable q = (Drawable) d.getClass().getMethod(part).invoke(d); if (q != null) { q.setBounds(-o, -o, s + o, s + o); q.draw(c); } }
        } else {
            // Older icons: one that is already a full square fills the shape, one with see-through corners sits on a dark tile.
            d.setBounds(0, 0, s, s); d.draw(c); int e = Math.max(1, s / 40), z = s - 1 - e; boolean full = true; for (int[] q : new int[][]{{e, e}, {z, e}, {e, z}, {z, z}}) if (Color.alpha(b.getPixel(q[0], q[1])) < 250) full = false;
            if (!full) { int o = Math.round(s * 0.12f); b.eraseColor(0xFF26282C); d.setBounds(o, o, s - o, s - o); d.draw(c); }
        }
        return b;
    }
    static Intent open(Context c, String pkg) { PackageManager pm = c.getPackageManager(); Intent i = pm.getLeanbackLaunchIntentForPackage(pkg); return i != null ? i : pm.getLaunchIntentForPackage(pkg); }
}
