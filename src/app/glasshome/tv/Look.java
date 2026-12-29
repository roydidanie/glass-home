package app.glasshome.tv;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;
/** Everything the person can change. Looks and app order belong to a profile; the rest is shared. */
final class Look {
    static Look now;
    static final int[] TINTS = {0xFFB5533C, 0xFF3F6F9C, 0xFF3D7D5A, 0xFF7A5AA6, 0xFF9A6A1F, 0xFF2F7F86};
    final SharedPreferences all; private SharedPreferences mine; private final Context ctx; int who;
    private static final Map<String, String> DEFAULTS = new HashMap<String, String>();
    static {
        String[] d = {"wallpaper", "By time", "glass", "Frosted", "accent", "White", "corners", "Soft", "size", "Square", "menu", "Icons", "Weather", "1", "News", "1", "Scores", "1", "Music", "1", "random", "0", "order", "", "every", "1 hour", "dock", "", "hidden", "com.mediatek.MtkDemo,com.tcl.messagebox,com.tcl.suspension,com.tcl.guard"};
        for (int i = 0; i < d.length; i += 2) DEFAULTS.put(d[i], d[i + 1]);
    }
    Look(Context c) { ctx = c.getApplicationContext(); all = ctx.getSharedPreferences("shared", 0); use(all.getInt("who", 0)); now = this; }
    void use(int i) { who = i < names().size() ? i : 0; mine = ctx.getSharedPreferences("profile" + who, 0); all.edit().putInt("who", who).apply(); }
    String get(String k) { return mine.getString(k, DEFAULTS.get(k)); }
    void set(String k, String v) { mine.edit().putString(k, v).apply(); }
    boolean on(String k) { return get(k).equals("1"); }
    List<String> names() { return new ArrayList<String>(Arrays.asList(all.getString("names", "Me\nGuest\nKids").split("\n"))); }
    void names(List<String> n) { StringBuilder b = new StringBuilder(); for (String s : n) { if (b.length() > 0) b.append('\n'); b.append(s.replace('\n', ' ')); } all.edit().putString("names", b.toString()).apply(); }
    String name() { return names().get(who); }
    int tint(int i) { return TINTS[i % TINTS.length]; }
    int accent() { String a = get("accent"); return a.equals("Sky") ? 0xFF8FD3FF : a.equals("Mint") ? 0xFFA8E6B0 : a.equals("White") ? 0xFFFFFFFF : 0xFFFFC56B; }
    boolean square() { return get("size").equals("Square"); }
    float corner(float crisp, float soft, float round) { String c = get("corners"); return (c.equals("Crisp") ? crisp : c.equals("Round") ? round : soft) * U.S; }
    float tileCorner(float height) { return Math.min(corner(square() ? 12 : 8, square() ? 22 : 18, square() ? 42 : 34), height / 2); }
    /** Icons follow the highlight colour when the glass is tinted. */
    boolean tinted() { return get("glass").equals("Tinted"); }
    int minutes() { String e = get("every"); return e.equals("15 min") ? 15 : e.equals("1 day") ? 1440 : 60; }
    List<String> list(String k) { List<String> l = new ArrayList<String>(); for (String s : get(k).split(",")) if (s.length() > 0) l.add(s); return l; }
    void list(String k, List<String> l) { StringBuilder b = new StringBuilder(); for (String s : l) { if (b.length() > 0) b.append(','); b.append(s); } set(k, b.toString()); }
}
