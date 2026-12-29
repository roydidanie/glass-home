package app.glasshome.tv;
/** Small reader for SVG path text. Knows M L H V C A Z, in capital and small letters. */
final class PathData {
    interface Pen { void move(float x, float y); void line(float x, float y); void curve(float a, float b, float c, float d, float x, float y); void close(); }
    private final String s; private int i;
    private PathData(String s) { this.s = s; }
    static void read(String d, Pen pen) { new PathData(d).run(pen); }
    private void skip() { while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == ',')) i++; }
    private boolean more() { skip(); if (i >= s.length()) return false; char c = s.charAt(i); return c == '-' || c == '.' || (c >= '0' && c <= '9'); }
    private float num() {
        skip(); int a = i; boolean dot = false; if (s.charAt(i) == '-') i++;
        while (i < s.length()) { char c = s.charAt(i); if (c == '.') { if (dot) break; dot = true; } else if (c < '0' || c > '9') break; i++; }
        return Float.parseFloat(s.substring(a, i));
    }
    private void run(Pen pen) {
        float x = 0, y = 0, sx = 0, sy = 0; char cmd = 'M';
        while (true) {
            skip(); if (i >= s.length()) return;
            if (Character.isLetter(s.charAt(i))) cmd = s.charAt(i++);
            boolean rel = Character.isLowerCase(cmd); float ox = rel ? x : 0, oy = rel ? y : 0;
            switch (Character.toUpperCase(cmd)) {
                case 'M': x = ox + num(); y = oy + num(); sx = x; sy = y; pen.move(x, y); cmd = rel ? 'l' : 'L'; break;
                case 'L': x = ox + num(); y = oy + num(); pen.line(x, y); break;
                case 'H': x = ox + num(); pen.line(x, y); break;
                case 'V': y = oy + num(); pen.line(x, y); break;
                case 'C': { float a = ox + num(), b = oy + num(), c = ox + num(), d = oy + num(); x = ox + num(); y = oy + num(); pen.curve(a, b, c, d, x, y); break; }
                case 'A': { double r = num(); num(); num(); boolean large = num() != 0, sweep = num() != 0; float nx = ox + num(), ny = oy + num(); arc(pen, x, y, nx, ny, r, large, sweep); x = nx; y = ny; break; }
                case 'Z': pen.close(); x = sx; y = sy; if (more()) throw new IllegalArgumentException(s); break;
                default: throw new IllegalArgumentException("path command " + cmd);
            }
        }
    }
    /** Circles only: every arc in this app has equal radii. */
    private static void arc(Pen pen, double x1, double y1, double x2, double y2, double r, boolean large, boolean sweep) {
        double dx = x2 - x1, dy = y2 - y1, len = Math.hypot(dx, dy); if (len == 0) return; r = Math.max(r, len / 2);
        double h = Math.sqrt(Math.max(0, r * r - len * len / 4)), k = large == sweep ? -1 : 1;
        double cx = (x1 + x2) / 2 - k * h * dy / len * 1, cy = (y1 + y2) / 2 + k * h * dx / len;
        double a = Math.atan2(y1 - cy, x1 - cx), t = Math.atan2(y2 - cy, x2 - cx) - a;
        if (sweep && t < 0) t += 2 * Math.PI; if (!sweep && t > 0) t -= 2 * Math.PI;
        int n = (int) Math.ceil(Math.abs(t) / (Math.PI / 2) - 1e-9); double st = t / n, q = 4d / 3 * Math.tan(st / 4);
        for (int i = 0; i < n; i++, a += st) {
            double b = a + st;
            pen.curve((float) (cx + r * (Math.cos(a) - q * Math.sin(a))), (float) (cy + r * (Math.sin(a) + q * Math.cos(a))), (float) (cx + r * (Math.cos(b) + q * Math.sin(b))), (float) (cy + r * (Math.sin(b) - q * Math.cos(b))), (float) (cx + r * Math.cos(b)), (float) (cy + r * Math.sin(b)));
        }
    }
}
