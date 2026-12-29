package app.glasshome.tv;
import android.content.Context;
import android.graphics.*;
import android.text.TextPaint;
import android.text.TextUtils;
/** Sizes and text. The design is drawn on a 1280 x 720 grid. */
final class U {
    static float S = 1f;
    static Typeface medium, semi, bold;
    static void init(Context c) {
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        ((android.view.WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(m);
        S = Math.max(m.widthPixels, m.heightPixels) / 1280f;
        if (medium == null) {
            medium = face(c, "inter500.ttf", Typeface.NORMAL); semi = face(c, "inter600.ttf", Typeface.BOLD); bold = face(c, "inter700.ttf", Typeface.BOLD);
        }
    }
    private static Typeface face(Context c, String f, int style) {
        try { return Typeface.createFromAsset(c.getAssets(), f); } catch (RuntimeException e) { return Typeface.create("sans-serif", style); }
    }
    static int p(float v) { return Math.round(v * S); }
    static TextPaint text(float size, int color, Typeface t) {
        TextPaint q = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        q.setTextSize(size * S); q.setColor(color); q.setTypeface(t); if (size >= 20) q.setLetterSpacing(size >= 40 ? -0.03f : -0.018f); return q;
    }
    static String fit(String s, TextPaint q, float width) { return s == null ? "" : TextUtils.ellipsize(s, q, Math.max(0, width), TextUtils.TruncateAt.END).toString(); }
    static float base(Paint q, float middle) { Paint.FontMetrics f = q.getFontMetrics(); return middle - (f.ascent + f.descent) / 2f; }
    static int alpha(int color, float a) { return (color & 0xFFFFFF) | (Math.round(255 * a) << 24); }
    static int mix(int a, int b, float t) {
        return Color.rgb(Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t), Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t), Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }
}
