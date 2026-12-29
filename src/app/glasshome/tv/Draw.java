package app.glasshome.tv;
import android.graphics.*;
import android.view.View;
/** Glass surfaces, icons and the profile figure. */
final class Draw {
    static final String HOME = "M3 11 12 4l9 7M5.5 9.5V20h13V9.5M10 20v-6h4v6",
        WIFI = "M2.5 9a14 14 0 0 1 19 0M6 12.5a9 9 0 0 1 12 0M9.3 16a4.2 4.2 0 0 1 5.4 0M12 19.5h.01",
        NOWIFI = WIFI + "M4 3l16 18", SEARCH = "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14ZM16 16l5 5",
        CONTROLS = "M4 8h8M18 8h2M4 16h2M12 16h8M15 5a3 3 0 1 0 0 6 3 3 0 0 0 0-6ZM9 13a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z",
        LOOK = "M12 3a9 9 0 1 0 0 18c1.6 0 2-1 1.6-2-.6-1.6.4-3 2-3H18a3 3 0 0 0 3-3c0-5.5-4-10-9-10ZM7.5 12h.01M10 7.5h.01M15 8h.01",
        GEAR = "M12 9.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5ZM12 5.5a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13ZM12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1";
    static final String BLUETOOTH = "M7 7l10 10-5 5V2l5 5L7 17", TV = "M3 5h18v11H3ZM8 20h8M12 16v4", SUN = "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8ZM12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4",
        SPEAKER = "M4 9v6h4l5 4V5L8 9ZM16 9a4.2 4.2 0 0 1 0 6M18.5 6.5a7.8 7.8 0 0 1 0 11", MOON = "M20 14.5A8.5 8.5 0 1 1 9.5 4a7.5 7.5 0 0 0 10.5 10.5Z", BARS = "M5 20v-6M5 10V4M12 20v-9M12 7V4M19 20v-4M19 12V4M3 14h4M10 7h4M17 16h4",
        GRID = "M4 4h6v6H4ZM14 4h6v6h-6ZM4 14h6v6H4ZM14 14h6v6h-6Z", PIN = "M12 21c5-5.5 7-8.6 7-11.5a7 7 0 0 0-14 0C5 12.4 7 15.5 12 21ZM12 7.5a2 2 0 1 0 0 4 2 2 0 0 0 0-4Z", PAPER = "M4 5h13v14H5.5a1.5 1.5 0 0 1-1.5-1.5ZM17 9h3v8.5a1.5 1.5 0 0 1-3 0M7.5 9h6M7.5 12.5h6M7.5 16h4",
        BALL = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18ZM12 8l3.8 2.8-1.4 4.4H9.6L8.2 10.8ZM12 3v5M20.5 9.5l-4.7 1.3M17.2 19.2l-2.8-4M6.8 19.2l2.8-4M3.5 9.5l4.7 1.3", PERSON = "M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8ZM4.5 20.5c.6-4 3.6-6 7.5-6c3.9 0 6.9 2 7.5 6",
        EYE = "M2.5 12C5 7.5 8.3 5.5 12 5.5C15.7 5.5 19 7.5 21.5 12C19 16.5 15.7 18.5 12 18.5C8.3 18.5 5 16.5 2.5 12ZM12 9.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5Z", INFO = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18ZM12 11v5M12 8h.01", DOCK = "M3 5h18v14H3ZM6.5 15.5h11",
        GLOBE = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18ZM3 12h18M12 3c3 2.7 4 5.7 4 9c0 3.3-1 6.3-4 9M12 3c-3 2.7-4 5.7-4 9c0 3.3 1 6.3 4 9", CHIP = "M7 7h10v10H7ZM10 3v4M14 3v4M10 17v4M14 17v4M3 10h4M3 14h4M17 10h4M17 14h4", CHART = "M5 20V11M11 20V4M17 20v-6M3 20h18",
        CUP = "M8 4h8v6a4 4 0 0 1-8 0ZM8 6H4.5v1.5a3.5 3.5 0 0 0 3.5 3.5M16 6h3.5v1.5a3.5 3.5 0 0 1-3.5 3.5M12 14v5M8.5 20h7", HOOP = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18ZM3 12h18M12 3v18M5.6 5.6c2.6 3.6 2.6 9.200 0 12.8M18.4 5.6c-2.6 3.6-2.6 9.200 0 12.8", HDMI = "M3 8h18v5l-3 3H6l-3-3ZM7 11.500h10",
        LEFT = "M19 12H5M11 6l-6 6 6 6", RIGHT = "M5 12h14M13 6l6 6-6 6", FRONT = "M5 5v14M19 12H9M14 7l-5 5 5 5", CLOSE = "M6 6l12 12M18 6L6 18";
    static Path path(String d, final float k) {
        final Path p = new Path();
        PathData.read(d, new PathData.Pen() {
            public void move(float x, float y) { p.moveTo(x * k, y * k); }
            public void line(float x, float y) { p.lineTo(x * k, y * k); }
            public void curve(float a, float b, float c, float e, float x, float y) { p.cubicTo(a * k, b * k, c * k, e * k, x * k, y * k); }
            public void close() { p.close(); }
        });
        return p;
    }
    static void icon(Canvas c, Path p, float x, float y, int color) {
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG); q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(2 * U.S); q.setStrokeCap(Paint.Cap.ROUND); q.setStrokeJoin(Paint.Join.ROUND); q.setColor(color);
        c.save(); c.translate(x, y); c.drawPath(p, q); c.restore();
    }
    private static final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), pic = new Paint(Paint.FILTER_BITMAP_FLAG);
    private static final int[] at = new int[2];
    static { line.setStyle(Paint.Style.STROKE); }
    /** Rounded shape whose corners ease into the sides, rather than a plain quarter circle. */
    static Path smooth(RectF r, float rad) {
        Path p = new Path(); float m = Math.min(r.width(), r.height()) / 2; if (rad * 1.5287f > m) { p.addRoundRect(r, Math.min(rad, m), Math.min(rad, m), Path.Direction.CW); return p; }
        corner(p, r.right, r.top, -1, 1, rad, true, true); corner(p, r.right, r.bottom, -1, -1, rad, false, false); corner(p, r.left, r.bottom, 1, -1, rad, true, false); corner(p, r.left, r.top, 1, 1, rad, false, false); p.close(); return p;
    }
    private static final float[] K = {1.52866f, 0f, 1.08849f, 0f, 0.86841f, 0f, 0.66993f, 0.06550f, 0.63149f, 0.07491f, 0.37282f, 0.16906f, 0.16906f, 0.37282f, 0.07491f, 0.63149f, 0f, 0.86841f, 0f, 1.08849f, 0f, 1.52866f};
    private static void corner(Path p, float x, float y, int sx, int sy, float rad, boolean flat, boolean first) {
        float[] q = new float[22]; for (int i = 0; i < 11; i++) { float a = K[i * 2] * rad, b = K[i * 2 + 1] * rad; q[i * 2] = x + sx * (flat ? a : b); q[i * 2 + 1] = y + sy * (flat ? b : a); }
        if (first) p.moveTo(q[0], q[1]); else p.lineTo(q[0], q[1]); p.cubicTo(q[2], q[3], q[4], q[5], q[6], q[7]); p.lineTo(q[8], q[9]); p.cubicTo(q[10], q[11], q[12], q[13], q[14], q[15]); p.cubicTo(q[16], q[17], q[18], q[19], q[20], q[21]);
    }
    /** One glass surface. The blur behind it was made once with the wallpaper, so nothing is blurred live. */
    static void glass(Canvas c, View v, RectF r, float rad, boolean focus) {
        String g = Look.now.get("glass"); Path p = smooth(r, rad);
        if (!g.equals("Solid") && Scene.soft != null) { v.getLocationInWindow(at); pic.setAlpha(g.equals("Clear") ? 110 : 255); c.save(); c.clipPath(p); c.drawBitmap(Scene.soft, null, new RectF(-at[0], -at[1], 1280 * U.S - at[0], 720 * U.S - at[1]), pic); c.restore(); }
        fill.setShader(null); fill.setColor(g.equals("Solid") ? 0xF01C1C1E : g.equals("Tinted") ? U.alpha(U.mix(0x101418, Look.now.accent(), 0.22f), 0.55f) : g.equals("Clear") ? 0x30101418 : 0x52101418); c.drawPath(p, fill);
        if (Scene.bright > 0 && !g.equals("Solid")) { fill.setColor(Math.round(105 * Scene.bright) << 24); c.drawPath(p, fill); } fill.setColor(focus ? 0x40FFFFFF : 0x14FFFFFF); c.drawPath(p, fill); edge(c, r, rad, focus ? 0xCCFFFFFF : 0x59FFFFFF, focus ? 0x4DFFFFFF : 0x12FFFFFF, 1f);
    }
    /** Darker glass for panels that cover other things. */
    static void sheet(Canvas c, View v, RectF r, float rad) {
        Path p = smooth(r, rad); if (Scene.soft != null) { v.getLocationInWindow(at); pic.setAlpha(255); c.save(); c.clipPath(p); c.drawBitmap(Scene.soft, null, new RectF(-at[0], -at[1], 1280 * U.S - at[0], 720 * U.S - at[1]), pic); c.restore(); }
        fill.setShader(null); fill.setColor(Scene.soft == null ? 0xFF1C1C1E : (Math.round(255 * (0.62f + 0.16f * Scene.bright)) << 24) | 0x121418); c.drawPath(p, fill); edge(c, r, rad, 0x4DFFFFFF, 0x14FFFFFF, 1f);
    }
    static void edge(Canvas c, RectF r, float rad, int top, int low, float w) {
        float h = w * U.S / 2; line.setStrokeWidth(w * U.S); line.setColor(0xFFFFFFFF); line.setShader(new LinearGradient(0, r.top, 0, r.bottom, top, low, Shader.TileMode.CLAMP)); c.drawPath(smooth(new RectF(r.left + h, r.top + h, r.right - h, r.bottom - h), rad - h), line); line.setShader(null);
    }
    static void ring(Canvas c, RectF r, float rad, float w) { float h = w * U.S / 2; line.setShader(null); line.setStrokeWidth(w * U.S); line.setColor(0xFFFFFFFF); c.drawPath(smooth(new RectF(r.left + h, r.top + h, r.right - h, r.bottom - h), Math.max(0, rad - h)), line); }
    static void solid(Canvas c, RectF r, float rad, int color) { fill.setShader(null); fill.setColor(color); c.drawPath(smooth(r, rad), fill); }
    static void person(Canvas c, float x, float y, float size, int color) {
        float k = size / 64f; Path clip = new Path(); clip.addCircle(x + size / 2, y + size / 2, size / 2, Path.Direction.CW);
        c.save(); c.clipPath(clip); fill.setShader(null); fill.setColor(color); c.drawRect(x, y, x + size, y + size, fill);
        fill.setColor(0xFFFFFFFF); c.drawCircle(x + 32 * k, y + 25 * k, 11 * k, fill); c.drawOval(new RectF(x + 10 * k, y + 41 * k, x + 54 * k, y + 87 * k), fill); c.restore();
    }
}
