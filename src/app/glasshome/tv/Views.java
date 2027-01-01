package app.glasshome.tv;
import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.view.*;
import java.util.*;
/** Every visible piece of the design. */
final class Views {
    interface Watch { void focused(Base v); }
    static abstract class Base extends View {
        String name = "", hint = ""; float grow = 1f; boolean lift; final RectF r = new RectF();
        Base(Context c, String tag, final Watch w) {
            super(c); setTag(tag); name = tag; setFocusable(true); setClickable(true); setDefaultFocusHighlight();
            setOnFocusChangeListener(new OnFocusChangeListener() { public void onFocusChange(View v, boolean on) { if (grow != 1f) { animate().scaleX(on ? grow : 1f).scaleY(on ? grow : 1f).setDuration(130).start(); } if (lift) animate().translationZ(on ? U.p(14) : 0).setDuration(130).start(); else setZ(on ? 1 : 0); changed(on); invalidate(); if (on && w != null) w.focused(Base.this); } });
        }
        private void setDefaultFocusHighlight() { setBackground(null); try { View.class.getMethod("setDefaultFocusHighlightEnabled", boolean.class).invoke(this, false); } catch (Exception ignored) { } }
        /** Raised with a soft shadow when chosen. Only for solid shapes. */
        void lifts(final float share) { lift = true; setOutlineProvider(new ViewOutlineProvider() { @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), v.getHeight() * share); } }); }
        void changed(boolean on) { }
        Base does(final Runnable a) { setOnClickListener(new OnClickListener() { public void onClick(View v) { a.run(); } }); return this; }
        Base says(String n, String h) { name = n; hint = h; setContentDescription(n); return this; }
        RectF box() { r.set(0, 0, getWidth(), getHeight()); return r; }
    }
    /** Menu icon or word. The chosen one turns white. */
    static final class Pill extends Base {
        final Path icon; final String word; final boolean always, alone;
        Pill(Context c, String word, String icon, boolean always, boolean alone, Watch w) { super(c, word, w); this.word = word; this.icon = icon == null ? null : Draw.path(icon, U.S); this.always = always; this.alone = alone; grow = alone ? 1.08f : 1f; says(word, ""); }
        @Override protected void onMeasure(int a, int b) { float w = always ? U.text(17, -1, U.semi).measureText(word) + U.p(icon == null ? 34 : 62) : U.p(44); setMeasuredDimension(Math.round(w), U.p(44)); }
        @Override protected void onDraw(Canvas c) {
            RectF q = box(); float rad = q.height() / 2; int color = isFocused() ? 0xFF111315 : 0xFFFFFFFF; if (isFocused()) Draw.solid(c, q, rad, 0xFFFFFFFF); else if (alone) Draw.glass(c, this, q, rad, false);
            float x = always ? U.p(icon == null ? 17 : 14) : U.p(10); if (icon != null) { Draw.icon(c, icon, x, U.p(10), color); x += U.p(32); } if (always) { TextPaint t = U.text(17, color, U.semi); c.drawText(word, x, U.base(t, q.centerY()), t); }
        }
    }
    /** One glass capsule that holds the menu icons and the clock. */
    static final class Capsule extends android.widget.LinearLayout { Capsule(Context c) { super(c); setWillNotDraw(false); setGravity(Gravity.CENTER_VERTICAL); setClipChildren(false); setClipToPadding(false); setPadding(U.p(4), 0, U.p(4), 0); } @Override protected void onDraw(Canvas c) { Draw.glass(c, this, new RectF(0, 0, getWidth(), getHeight()), getHeight() / 2f, false); } }
    /** Button with one or two lines: choices, controls, settings and lists. */
    static final class Opt extends Base {
        String top, low; boolean lit; int fill; final boolean left; float size = 18, corner = 14; Path icon; int badge;
        Opt(Context c, String tag, String top, String low, boolean lit, boolean left, Watch w) { super(c, tag, w); this.top = top; this.low = low; this.lit = lit; this.left = left; grow = left ? 1.03f : 1.06f; says(top, ""); }
        @Override protected void onDraw(Canvas c) {
            RectF q = box(); float g = U.p(6); boolean f = isFocused(); int bg = fill != 0 ? fill : f ? 0xFFFFFFFF : lit ? Look.now.accent() : 0x29FFFFFF, fg = fill != 0 || f || lit ? 0xFF111315 : 0xFFFFFFFF; if (fill == 0 && !f && lit) bg = U.alpha(bg, 0.82f);
            RectF in = new RectF(q.left + g, q.top + g, q.right - g, q.bottom - g); float k = Math.min(U.p(corner), in.height() / 2); Draw.solid(c, in, k, bg); if (f && fill != 0) Draw.ring(c, new RectF(in.left - g / 2, in.top - g / 2, in.right + g / 2, in.bottom + g / 2), k + g / 2, 3);
            TextPaint t = U.text(size, fg, U.semi), s = U.text(18, U.alpha(fg, 0.72f), U.medium); float w = in.width() - U.p(left ? 32 : 8), x = left ? in.left + U.p(16) : 0;
            if (icon != null) { float b = U.p(44); RectF z = new RectF(x, q.centerY() - b / 2, x + b, q.centerY() + b / 2); Draw.solid(c, z, U.p(11), badge); Draw.icon(c, icon, z.left + U.p(10), z.top + U.p(10), 0xFFFFFFFF); x += b + U.p(14); w -= b + U.p(14); }
            String a = U.fit(lit && fill != 0 ? "\u2713 " + top : top, t, w); if (!left) x = (getWidth() - t.measureText(a)) / 2;
            if (low == null || low.length() == 0) c.drawText(a, x, U.base(t, q.centerY()), t); else { c.drawText(a, x, U.base(t, q.centerY() - U.p(14)), t); c.drawText(U.fit(low, s, w), x, U.base(s, q.centerY() + U.p(14)), s); }
        }
    }
    static final class Tile extends Base {
        int mark; final Apps.App app; private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG); final boolean square;
        Tile(Context c, String tag, Apps.App a, boolean square, Watch w) { super(c, tag, w); app = a; this.square = square; grow = square ? 1.17f : 1.12f; lifts(square ? 0.24f : 0.17f); says(a.name, "Hold OK for options"); }
        @Override protected void onDraw(Canvas c) {
            RectF q = box(); float k = Look.now.tileCorner(q.height()); Bitmap b = square ? app.square : app.wide;
            Bitmap ink = square ? app.squareInk : app.wideInk;
            if (Look.now.tinted() && ink != null) {
                int ac = Look.now.accent(); Path p = Draw.smooth(q, k); Paint f = new Paint(Paint.ANTI_ALIAS_FLAG); f.setShader(new LinearGradient(0, 0, 0, q.height(), U.mix(0x2A2D31, ac, 0.20f), U.mix(0x121417, ac, 0.12f), Shader.TileMode.CLAMP)); c.drawPath(p, f);
                Paint t = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG); t.setColor(ac); float z = Math.max(q.width() / ink.getWidth(), q.height() / ink.getHeight()), w = ink.getWidth() * z, h = ink.getHeight() * z; c.save(); c.clipPath(p); c.drawBitmap(ink, null, new RectF((q.width() - w) / 2, (q.height() - h) / 2, (q.width() + w) / 2, (q.height() + h) / 2), t); c.restore();
            }
            else if (b != null) { BitmapShader s = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); Matrix m = new Matrix(); float z = Math.max(q.width() / b.getWidth(), q.height() / b.getHeight()); m.setScale(z, z); m.postTranslate((q.width() - b.getWidth() * z) / 2, (q.height() - b.getHeight() * z) / 2); s.setLocalMatrix(m); pic.setShader(s); c.drawPath(Draw.smooth(q, k), pic); }
            else { Draw.solid(c, q, k, 0xFF34424F); TextPaint t = U.text(square ? 32 : 21, 0xFFFFFFFF, U.bold); String n = square ? app.name.substring(0, Math.min(2, app.name.length())) : U.fit(app.name, t, q.width() - U.p(16)); c.drawText(n, (q.width() - t.measureText(n)) / 2, U.base(t, q.centerY()), t); }
            Draw.edge(c, q, k, 0x40FFFFFF, 0x0DFFFFFF, 1f);
            if (mark > 0) { float s = U.p(15), x = q.right - s - U.p(5), y = s + U.p(5); Paint f = new Paint(Paint.ANTI_ALIAS_FLAG); f.setColor(0xFF0A84FF); c.drawCircle(x, y, s, f); f.setStyle(Paint.Style.STROKE); f.setStrokeWidth(U.p(2)); f.setColor(-1); c.drawCircle(x, y, s, f); TextPaint t = U.text(16, -1, U.bold); String n = String.valueOf(mark); c.drawText(n, x - t.measureText(n) / 2, U.base(t, y), t); }
        }
    }
    static final class Face extends Base {
        final int color; final boolean plus; Bitmap photo; private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        Face(Context c, String tag, int color, boolean plus, Watch w) { super(c, tag, w); this.color = color; this.plus = plus; }
        @Override protected void onDraw(Canvas c) {
            float g = U.p(4), s = Math.min(getWidth(), getHeight()) - g * 2;
            if (plus) { Draw.solid(c, new RectF(g, g, g + s, g + s), s / 2, 0x33FFFFFF); Paint t = new Paint(Paint.ANTI_ALIAS_FLAG); t.setColor(-1); t.setStrokeWidth(s * 0.05f); t.setStrokeCap(Paint.Cap.ROUND); float m = g + s / 2, d = s * 0.17f; c.drawLine(m - d, m, m + d, m, t); c.drawLine(m, m - d, m, m + d, t); }
            else if (photo != null) { BitmapShader b = new BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); Matrix m = new Matrix(); float z = s / photo.getWidth(); m.setScale(z, z); m.postTranslate(g, g); b.setLocalMatrix(m); pic.setShader(b); c.drawCircle(g + s / 2, g + s / 2, s / 2, pic); }
            else Draw.person(c, g, g, s, color);
            if (isFocused()) Draw.ring(c, box(), getHeight() / 2f, 3.5f);
        }
    }
    static final class Weather extends Base {
        Data d; boolean online; Weather(Context c, Watch w) { super(c, "Weather", w); grow = 1.03f; says("Weather", ""); }
        @Override protected void onDraw(Canvas c) {
            RectF q = box(); Draw.glass(c, this, q, Look.now.corner(12, 26, 38), isFocused()); float x = U.p(23);
            TextPaint a = U.text(58, -1, U.medium), b = U.text(19, -1, U.semi), s = U.text(18, 0xD9FFFFFF, U.medium); 
            if (!d.hasWeather) { c.drawText("Weather", x, U.p(76), b); c.drawText(U.fit(!online ? "Waiting for internet" : d.city().length() == 0 ? "Press OK to add your city" : "Getting the forecast", s, q.width() - 2 * x), x, U.p(104), s); return; }
            c.drawText(U.fit(!d.oldWeather() ? d.city() : "Saved earlier", b, q.width() - U.p(110)), x, U.p(42), b); c.drawText(d.degrees + "\u00B0", x - U.p(2), U.p(105), a); c.drawText(U.fit(Parse.sky(d.code), s, q.width() - 2 * x), x, U.p(140), s);
            c.save(); c.translate(q.right - U.p(91), U.p(22)); c.scale(U.S, U.S); Paint f = new Paint(Paint.ANTI_ALIAS_FLAG); int k = d.code;
            int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY); boolean night = hr >= 19 || hr < 6;
            if (k <= 2 && night) { f.setColor(0xFFF3E3BD); c.drawPath(Draw.path(k == 0 ? "M44 10A20 20 0 1 0 56 40A17 17 0 0 1 44 10Z" : "M46 3A15 15 0 1 0 60 28A13 13 0 0 1 46 3Z", 1), f); }
            else if (k <= 2) { f.setColor(Look.now.accent()); if (k == 0) c.drawCircle(38, 28, 20, f); else c.drawCircle(43, 21, 14, f); }
            if (k > 0) { f.setColor(0xFFE6EBEF); c.drawPath(Draw.path("M17 50a12 12 0 0 1 0-24 17 17 0 0 1 32 4 10 10 0 0 1 1 20Z", 1), f); }
            if (k > 48) { f.setColor(0xFF8FD3FF); f.setStrokeWidth(3); f.setStrokeCap(Paint.Cap.ROUND); for (int i = 0; i < 3; i++) c.drawLine(24 + i * 11, 55, 21 + i * 11, 62, f); }
            c.restore();
        }
    }
    static final class News extends Base {
        Data d; int at, from; float move = 1f; boolean online; News(Context c, Watch w) { super(c, "News", w); grow = 1.03f; says("News", ""); }
        @Override protected void onDraw(Canvas c) {
            RectF q = box(); Draw.glass(c, this, q, Look.now.corner(12, 26, 38), isFocused()); float x = U.p(25), w = q.width() - 2 * x;
            TextPaint a = U.text(18, Look.now.accent(), U.semi), b = U.text(24, -1, U.semi), s = U.text(18, 0xD9FFFFFF, U.medium); c.drawText(d.news.isEmpty() ? "News" : d.oldNews() ? "Saved earlier" : "BBC " + d.topic(), x, U.p(42), a);
            boolean some = !d.news.isEmpty(); if (some) { at %= d.news.size(); from %= d.news.size(); }
            if (some && move < 1f) { c.save(); c.clipRect(U.p(8), 0, q.width() - U.p(8), q.height()); line(c, d.news.get(from), b, x - move * q.width(), w, 1f - move); line(c, d.news.get(at), b, x + (1f - move) * q.width(), w, move); c.restore(); }
            else line(c, some ? d.news.get(at) : online ? "Getting the headlines" : "Waiting for internet", b, x, w, 1f);
            Paint o = new Paint(Paint.ANTI_ALIAS_FLAG); if (some) for (int i = 0; i < d.news.size(); i++) { o.setColor(i == at ? 0xFFFFFFFF : 0x59FFFFFF); c.drawCircle(x + U.p(4 + i * 14), U.p(140), U.p(i == at ? 4 : 3), o); }
        }
        /** Slides to the next headline. */
        void next() {
            int n = d.news.size(); if (n < 2) return; from = at % n; at = (from + 1) % n; move = 0f; android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f); a.setDuration(450); a.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
            a.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() { public void onAnimationUpdate(android.animation.ValueAnimator v) { move = (Float) v.getAnimatedValue(); invalidate(); } }); a.start();
        }
        private static void line(Canvas c, String t, TextPaint b, float x, float w, float see) {
            b.setAlpha(Math.round(255 * see));
            StaticLayout l = new StaticLayout(t, b, (int) w, Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false);
            if (l.getLineCount() > 2) { String one = t.substring(0, l.getLineEnd(0)), two = U.fit(t.substring(l.getLineEnd(0)).trim(), b, w); l = new StaticLayout(one.trim() + "\n" + two, b, (int) w + 2, Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false); }
            c.save(); c.translate(x, U.p(84) - l.getHeight() / 2f); l.draw(c); c.restore(); b.setAlpha(255);
        }
    }
    static final class Playing extends Base {
        Music m; private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG); Playing(Context c, Watch w) { super(c, "Now playing", w); grow = 1.03f; }
        @Override protected void onDraw(Canvas c) {
            RectF q = box(); Draw.glass(c, this, q, Look.now.corner(12, 26, 38), isFocused()); float g = U.p(21), s = U.p(122); RectF a = new RectF(g, g, g + s, g + s); int ac = Look.now.accent();
            if (m.art != null) { BitmapShader b = new BitmapShader(m.art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); Matrix k = new Matrix(); float z = Math.max(s / m.art.getWidth(), s / m.art.getHeight()); k.setScale(z, z); k.postTranslate(g + (s - m.art.getWidth() * z) / 2, g + (s - m.art.getHeight() * z) / 2); b.setLocalMatrix(k); pic.setShader(b); c.drawPath(Draw.smooth(a, U.p(16)), pic); }
            else { Path clip = Draw.smooth(a, U.p(16)); c.save(); c.clipPath(clip); c.translate(g, g); c.scale(U.S, U.S); Paint f = new Paint(Paint.ANTI_ALIAS_FLAG); f.setColor(0xFF23475A); c.drawRect(0, 0, 122, 122, f); f.setColor(ac); c.drawCircle(82, 42, 22, f); f.setColor(0xFF0C1F2C); c.drawPath(Draw.path("M0 84C34 58 62 98 122 66V122H0Z", 1), f); c.restore(); }
            float x = g + s + U.p(18), w = q.width() - x - g; TextPaint l = U.text(18, ac, U.semi), t = U.text(23, -1, U.semi), p = U.text(18, 0xD9FFFFFF, U.medium);
            if (!m.any()) { c.drawText("Now playing", x, U.p(42), l); c.drawText(m.allowed ? "Nothing yet" : "Not set up", x, U.p(74), t); StaticLayout y = new StaticLayout(m.allowed ? "Start something in Spotify or another app" : "Press OK to allow access", p, (int) w, Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false); c.save(); c.translate(x, U.p(86)); y.draw(c); c.restore(); return; }
            c.drawText(U.fit(m.title.length() > 0 ? m.title : "Unknown title", t, w), x, U.p(52), t); c.drawText(U.fit(m.artist, p, w), x, U.p(78), p); float by = U.p(118);
            if (m.part >= 0) { Draw.solid(c, new RectF(x, by, x + w - U.p(62), by + U.p(5)), U.p(3), 0x40FFFFFF); if (m.part > 0.01f) Draw.solid(c, new RectF(x, by, x + (w - U.p(62)) * m.part, by + U.p(5)), U.p(3), 0xFFFFFFFF); }
            RectF b = new RectF(q.width() - g - U.p(48), U.p(99), q.width() - g, U.p(143)); Draw.solid(c, b, U.p(22), isFocused() ? 0xFFFFFFFF : 0x33FFFFFF);
            Paint f = new Paint(Paint.ANTI_ALIAS_FLAG); f.setColor(isFocused() ? 0xFF111315 : -1); c.save(); c.translate(b.centerX() - U.p(10), b.centerY() - U.p(10)); c.drawPath(Draw.path(m.playing ? "M4 3h4v14H4ZM12 3h4v14h-4Z" : "M5 2.5L17 10L5 17.5Z", U.S), f); c.restore();
        }
    }
    static final class Score extends Base {
        List<Parse.Match> all = new ArrayList<Parse.Match>(); int at; private final TextPaint t = U.text(17, -1, U.semi), n = U.text(20, -1, U.bold);
        Score(Context c, Watch w) { super(c, "Scores", w); grow = 1.06f; says("Scores", ""); }
        Parse.Match now() { if (all.isEmpty()) return null; at %= all.size(); return all.get(at); }
        private float run(Canvas c) {
            Parse.Match m = now(); if (m == null) return 0; float x = U.p(20), y = U.p(22), gap = U.p(12); int ink = isFocused() ? 0xFF111315 : -1;
            if (c != null) { Paint d = new Paint(Paint.ANTI_ALIAS_FLAG); d.setColor(m.live ? 0xFFFF453A : 0xFF32D74B); c.drawCircle(x + U.p(5), y, U.p(5), d); } x += U.p(10) + gap;
            String[] s = {m.tag, U.fit(m.home, t, U.p(98)), m.score, U.fit(m.away, t, U.p(98)), m.clock};
            for (int i = 0; i < 5; i++) { if (s[i].length() == 0) continue; TextPaint p = i == 2 ? n : t; p.setColor(i == 4 ? U.alpha(ink, 0.72f) : ink); if (c != null) c.drawText(s[i], x, U.base(p, y), p); x += p.measureText(s[i]) + gap; } return x - gap + U.p(20);
        }
        @Override protected void onMeasure(int a, int b) { setMeasuredDimension(Math.max(1, Math.round(run(null))), U.p(44)); }
        @Override protected void onDraw(Canvas c) { if (now() == null) return; Draw.solid(c, box(), getHeight() / 2f, isFocused() ? 0xFFFFFFFF : 0xE6000000); run(c); }
    }
    /** One bento card: icon on top, words at the bottom, and optionally something live. */
    static final class Card extends Base {
        final Path icon; final int badge; final String top, low; String large; Bitmap photo, face; boolean lit; List<Bitmap> row; private final boolean big; private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        Card(Context c, String tag, String icon, int badge, String top, String low, boolean big, Watch w) { super(c, tag, w); this.icon = Draw.path(icon, U.S * (big ? 1.4f : 1f)); this.badge = badge; this.top = top; this.low = low; this.big = big; grow = 1.03f; says(top + (low.length() > 0 ? ", " + low : ""), ""); }
        private void image(Canvas c, Bitmap b, RectF t, float k) { BitmapShader s = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); Matrix m = new Matrix(); float z = Math.max(t.width() / b.getWidth(), t.height() / b.getHeight()); m.setScale(z, z); m.postTranslate(t.left + (t.width() - b.getWidth() * z) / 2, t.top + (t.height() - b.getHeight() * z) / 2); s.setLocalMatrix(m); pic.setShader(s); c.drawPath(Draw.smooth(t, k), pic); }
        @Override protected void onDraw(Canvas c) {
            RectF q = box(); boolean f = isFocused(), dark = f && photo == null; int ink = dark ? 0xFF111315 : -1; float k = U.p(24), g = U.p(big ? 20 : 16);
            if (photo != null) { image(c, photo, q, k); Paint v = new Paint(Paint.ANTI_ALIAS_FLAG); v.setShader(new LinearGradient(0, q.height() * 0.35f, 0, q.height(), 0, 0xB3000000, Shader.TileMode.CLAMP)); c.drawPath(Draw.smooth(q, k), v); } else Draw.solid(c, q, k, f ? 0xFFFFFFFF : 0x29FFFFFF);
            if (f && photo != null) Draw.ring(c, q, k, 4); else if (!f) Draw.edge(c, q, k, 0x40FFFFFF, 0x0DFFFFFF, 1f);
            float b = U.p(big ? 58 : 40); RectF z = new RectF(g, g, g + b, g + b); if (face != null) { pic.setShader(null); image(c, face, z, b / 2); } else { Draw.solid(c, z, b * 0.26f, badge); float i = U.p(big ? 33.6f : 24); Draw.icon(c, icon, g + (b - i) / 2, g + (b - i) / 2, -1); }
            if (lit) { float d = U.p(13), x = q.width() - g - d, y = g + d; Paint o = new Paint(Paint.ANTI_ALIAS_FLAG); o.setColor(0xFF0A84FF); c.drawCircle(x, y, d, o); o.setColor(-1); o.setStyle(Paint.Style.STROKE); o.setStrokeWidth(U.p(2.5f)); o.setStrokeCap(Paint.Cap.ROUND); c.drawLine(x - U.p(5), y, x - U.p(1), y + U.p(4), o); c.drawLine(x - U.p(1), y + U.p(4), x + U.p(5), y - U.p(4), o); }
            if (large != null) { TextPaint l = U.text(36, ink, U.medium); c.drawText(large, q.width() - g - l.measureText(large), U.base(l, g + b / 2), l); }
            if (row != null) { float s = U.p(38), x = q.width() - g - s; for (int i = row.size() - 1; i >= 0; i--, x -= s + U.p(7)) image(c, row.get(i), new RectF(x, g + U.p(1), x + s, g + U.p(1) + s), s * 0.24f); }
            TextPaint t = U.text(big ? 24 : 18, ink, U.semi), n = U.text(big ? 17 : 15, U.alpha(ink, 0.72f), U.medium); float w = q.width() - 2 * g, y = q.height() - g; if (low.length() > 0) { c.drawText(U.fit(low, n, w), g, y - U.p(2), n); y -= U.p(big ? 26 : 21); } c.drawText(U.fit(top, t, w), g, y - U.p(2), t);
        }
    }
    /** One line of the connections block in Quick controls: a round icon that is blue when on. */
    static final class Line extends Base {
        final Path icon; final String top; String low; boolean on;
        Line(Context c, String tag, String icon, String top, String low, boolean on, Watch w) { super(c, tag, w); this.icon = Draw.path(icon, U.S); this.top = top; this.low = low; this.on = on; says(top + ", " + low, ""); }
        @Override protected void onDraw(Canvas c) { RectF q = box(); boolean f = isFocused(); if (f) Draw.solid(c, q, U.p(16), 0xFFFFFFFF); int ink = f ? 0xFF111315 : -1; float d = U.p(42), x = U.p(10), y = (q.height() - d) / 2; Draw.solid(c, new RectF(x, y, x + d, y + d), d / 2, on ? 0xFF0A84FF : f ? 0xFF8E8E93 : 0x40FFFFFF); Draw.icon(c, icon, x + U.p(9), y + U.p(9), -1); TextPaint a = U.text(17, ink, U.semi), b = U.text(15, U.alpha(ink, 0.7f), U.medium); float tx = x + d + U.p(11), w = q.width() - tx - U.p(8); c.drawText(U.fit(top, a, w), tx, U.base(a, q.centerY() - U.p(10)), a); c.drawText(U.fit(low, b, w), tx, U.base(b, q.centerY() + U.p(11)), b); }
    }
    /** Small square button with an icon above its name. */
    static final class Cube extends Base {
        final Path icon; final String top; Cube(Context c, String tag, String icon, String top, Watch w) { super(c, tag, w); this.icon = Draw.path(icon, U.S * 1.15f); this.top = top; grow = 1.07f; says(top, ""); }
        @Override protected void onDraw(Canvas c) { RectF q = box(); int ink = isFocused() ? 0xFF111315 : -1; Draw.solid(c, q, U.p(20), isFocused() ? 0xFFFFFFFF : 0x24FFFFFF); Draw.icon(c, icon, (q.width() - U.p(27.6f)) / 2, U.p(15), ink); TextPaint t = U.text(15, ink, U.semi); String n = U.fit(top, t, q.width() - U.p(6)); c.drawText(n, (q.width() - t.measureText(n)) / 2, U.p(71), t); }
    }
    /** Thick volume slider. Left and right on the remote change it. */
    static final class Slide extends Base {
        interface Move { void by(int d); } float part; final Path icon; private final Move move;
        Slide(Context c, String tag, String icon, Move m, Watch w) { super(c, tag, w); this.icon = Draw.path(icon, U.S); move = m; grow = 1.03f; says("Volume", ""); }
        @Override public boolean onKeyDown(int k, KeyEvent e) { if (k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT) { move.by(k == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1); return true; } return super.onKeyDown(k, e); }
        @Override protected void onDraw(Canvas c) { RectF q = box(); float k = q.height() / 2; Draw.solid(c, q, k, 0x33FFFFFF); float w = q.height() + (q.width() - q.height()) * part; Path p = Draw.smooth(q, k); c.save(); c.clipPath(p); Draw.solid(c, new RectF(0, 0, w, q.height()), k, isFocused() ? 0xFFFFFFFF : 0xD9FFFFFF); c.restore(); Draw.icon(c, icon, k - U.p(12), k - U.p(12), 0xFF3A3A3C); if (isFocused()) Draw.ring(c, q, k, 2.5f); TextPaint t = U.text(15, part > 0.93f ? 0xFF3A3A3C : -1, U.semi); String n = Math.round(part * 100) + "%"; c.drawText(n, q.width() - U.p(18) - t.measureText(n), U.base(t, k), t); }
    }
    /** Small music block for Quick controls. */
    static final class Mini extends Base {
        Music m; private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG); Mini(Context c, String tag, Watch w) { super(c, tag, w); grow = 1.04f; says("Now playing", ""); }
        @Override protected void onDraw(Canvas c) {
            RectF q = box(); boolean f = isFocused(); int ink = f ? 0xFF111315 : -1; Draw.solid(c, q, U.p(24), f ? 0xFFFFFFFF : 0x24FFFFFF); float g = U.p(16), s = U.p(84); RectF a = new RectF(g, g, g + s, g + s);
            if (m.art != null) { BitmapShader b = new BitmapShader(m.art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); Matrix k = new Matrix(); float z = Math.max(s / m.art.getWidth(), s / m.art.getHeight()); k.setScale(z, z); k.postTranslate(g + (s - m.art.getWidth() * z) / 2, g + (s - m.art.getHeight() * z) / 2); b.setLocalMatrix(k); pic.setShader(b); c.drawPath(Draw.smooth(a, U.p(14)), pic); } else { Draw.solid(c, a, U.p(14), f ? 0xFFD1D1D6 : 0x33FFFFFF); Draw.icon(c, Draw.path("M9 18a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0ZM20 16a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0ZM9 18V6l11-2v12", U.S * 1.5f), g + U.p(24), g + U.p(24), ink); }
            if (m.any()) { Paint o = new Paint(Paint.ANTI_ALIAS_FLAG); o.setColor(ink); c.save(); c.translate(q.width() - U.p(52), g + s / 2 - U.p(15)); c.drawPath(Draw.path(m.playing ? "M4 3h4v14H4ZM12 3h4v14h-4Z" : "M5 2.5L17 10L5 17.5Z", U.S * 1.5f), o); c.restore(); }
            TextPaint t = U.text(18, ink, U.semi), p = U.text(15, U.alpha(ink, 0.7f), U.medium); float w = q.width() - 2 * g; c.drawText(U.fit(m.any() ? m.title : "Not playing", t, w), g, U.p(136), t); c.drawText(U.fit(m.any() ? m.artist : m.allowed ? "Start some music" : "Press OK to set up", p, w), g, U.p(160), p); if (m.part >= 0) { Draw.solid(c, new RectF(g, U.p(180), q.width() - g, U.p(185)), U.p(3), U.alpha(ink, 0.25f)); if (m.part > 0.02f) Draw.solid(c, new RectF(g, U.p(180), g + w * m.part, U.p(185)), U.p(3), ink); }
        }
    }
    /** Plain translucent block behind a group. */
    static final class Block extends View { Block(Context c) { super(c); } @Override protected void onDraw(Canvas c) { Draw.solid(c, new RectF(0, 0, getWidth(), getHeight()), U.p(24), 0x24FFFFFF); } }
    /** Dark glass panels. */
    static final class Panel extends View { Panel(Context c) { super(c); } @Override protected void onDraw(Canvas c) { RectF q = new RectF(0, 0, getWidth(), getHeight()); Draw.sheet(c, this, q, U.p(34)); } }
    /** Large clock over the landscape. Moves a little each minute to protect the screen. */
    static final class Clock extends View {
        Data d; final Bitmap wall; Clock(Context c, Bitmap wall) { super(c); this.wall = wall; }
        @Override protected void onDraw(Canvas c) {
            if (wall != null) c.drawBitmap(wall, 0, 0, null); Date n = new Date(); int k = (int) (n.getTime() / 60000 % 8); float x = U.p(64 + k * 6), y = U.p(560 - (k % 4) * 10);
            TextPaint a = U.text(200, -1, U.semi), b = U.text(34, -1, U.semi), s = U.text(26, -1, U.medium); a.setLetterSpacing(-0.05f);
            c.drawText(android.text.format.DateFormat.format("HH:mm", n).toString(), x, y, a); String t = android.text.format.DateFormat.format("EEEE d MMMM", n).toString(); if (d != null && d.hasWeather && !d.oldWeather()) t += ", " + d.degrees + "\u00B0 and " + Parse.sky(d.code).toLowerCase(Locale.UK); c.drawText(t, x + U.p(6), y + U.p(54), b);
            if (d != null) for (Parse.Match m : d.matches) if (m.tag.equals("Next")) { c.drawText("Next match: " + m.home + " v " + m.away + ", " + m.clock, x + U.p(6), y + U.p(96), s); break; }
        }
    }
}
