package app.glasshome.tv;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.AudioManager;
import android.media.tv.*;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
/** The home screen and every screen reached from it. */
public final class HomeActivity extends Activity implements Views.Watch {
    private Look look; private Data data; private final Music music = new Music(); private List<Apps.App> apps = new ArrayList<Apps.App>();
    private FrameLayout root, page; private ImageView wall; private Bitmap wallpaper; private ImageView dim; private String screen = "home", minute = ""; private int net = 2; private boolean shown, listening;
    private TextView clock, tip; private Views.Weather weather; private Views.News news; private Views.Playing playing; private Views.Score score; private Views.Slide volume; private Views.Mini mini; private String menuFrom = "home"; private final Map<String, String> last = new HashMap<String, String>(); private String waiting; private int newsAt, scoreAt; private long newsTurn; private String input = ""; private final Handler h = new Handler();
    private final Runnable tick = new Runnable() { public void run() { beat(); if (shown) h.postDelayed(this, 1000 - System.currentTimeMillis() % 1000 + 20); } };
    private final BroadcastReceiver packages = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { loadApps(); } };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); if (stuck()) { safe(); return; } U.init(this); look = new Look(this); data = new Data(look.all, new Runnable() { public void run() { fresh(); } });
        root = new FrameLayout(this); root.setClipChildren(false); wall = new ImageView(this); wall.setScaleType(ImageView.ScaleType.FIT_XY); root.addView(wall, full());
        dim = new ImageView(this); dim.setScaleType(ImageView.ScaleType.FIT_XY); dim.setColorFilter(0x80101418, PorterDuff.Mode.SRC_ATOP); root.addView(dim, full()); page = new FrameLayout(this); page.setClipChildren(false); root.addView(page, full()); setContentView(root);
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        IntentFilter f = new IntentFilter(Intent.ACTION_PACKAGE_ADDED); f.addAction(Intent.ACTION_PACKAGE_REMOVED); f.addAction(Intent.ACTION_PACKAGE_CHANGED); f.addDataScheme("package"); registerReceiver(packages, f); listening = true;
        getExternalFilesDir("wallpapers"); getExternalFilesDir("people"); net = Data.net(this); String[] place = look.all.getString("place", "").split("\n"); boolean back = place.length == 2 && Math.abs(System.currentTimeMillis() - look.all.getLong("placeAt", 0)) < 12 * 3600000L; String at = back && b != null ? place[0] : "home"; waiting = back && place[0].equals(at) ? place[1] : null; show(at, waiting); asked(getIntent()); loadApps();
    }
    /** Lets the installer open one screen at a time to photograph it. Opens our own screens only. */
    private boolean asked(Intent i) { String s = i == null ? null : i.getStringExtra("screen"); if (s == null || !Arrays.asList("home", "apps", "look", "quick", "profiles", "search", "settings", "inputs", "saver", "dock", "buttons", "pick:news", "pick:sport").contains(s)) return false; if (s.equals("home")) Photos.forget(); show(s, null); return true; }
    @Override public void dump(String p, java.io.FileDescriptor f, java.io.PrintWriter w, String[] a) { if (safe) { w.println(p + "SAFE SCREEN"); return; } w.println(p + "screen=" + screen + " net=" + net + " apps=" + apps.size() + " headlines=" + data.news.size() + " matches=" + data.matches.size() + " music=" + music.allowed + " " + data.status); }
    /** True after three starts in a row that each ended within ten seconds. */
    private boolean stuck() {
        final SharedPreferences p = getSharedPreferences("health", 0); int n = p.getInt("starts", 0); if (n >= 3) return true; p.edit().putInt("starts", n + 1).commit();
        h.postDelayed(new Runnable() { public void run() { p.edit().putInt("starts", 0).apply(); } }, 10000); return false;
    }
    /** A very plain screen that uses none of the usual code, so there is always a way to open apps and TV settings. */
    private void safe() {
        safe = true; ScrollView v = new ScrollView(this); LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(60, 40, 60, 40); v.addView(l); TextView t = new TextView(this); t.setText("Glass Home had a problem. You can still use your TV from here."); t.setTextSize(22); l.addView(t);
        plain(l, "Try Glass Home again", new Runnable() { public void run() { getSharedPreferences("health", 0).edit().putInt("starts", 0).commit(); recreate(); } });
        plain(l, "Reset Glass Home's look and try again", new Runnable() { public void run() { for (int i = 0; i < 6; i++) getSharedPreferences("profile" + i, 0).edit().clear().commit(); getSharedPreferences("shared", 0).edit().remove("who").remove("place").commit(); getSharedPreferences("health", 0).edit().putInt("starts", 0).commit(); recreate(); } });
        plain(l, "TV settings", new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_SETTINGS)); } });
        try { for (final Apps.App a : Apps.load(this)) plain(l, a.name, new Runnable() { public void run() { Intent i = Apps.open(HomeActivity.this, a.pkg); if (i != null) startActivity(i); } }); } catch (RuntimeException ignored) { }
        setContentView(v);
    }
    private boolean safe;
    private void plain(LinearLayout l, String s, final Runnable a) { Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { a.run(); } catch (RuntimeException e) { Toast.makeText(HomeActivity.this, "That could not be opened", Toast.LENGTH_SHORT).show(); } } }); l.addView(b); }
    @Override protected void onDestroy() { if (safe) { super.onDestroy(); return; } if (listening) unregisterReceiver(packages); data.stop(); super.onDestroy(); }
    @Override protected void onStart() { super.onStart(); if (safe) return; shown = true; newsTurn = SystemClock.elapsedRealtime(); h.removeCallbacks(tick); tick.run(); }
    @Override protected void onStop() { if (safe) { super.onStop(); return; } shown = false; getSharedPreferences("health", 0).edit().putInt("starts", 0).apply(); remember(); h.removeCallbacks(tick); super.onStop(); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); if (safe || asked(i)) return; if (!screen.equals("home")) show("home", null); }
    /** Back returns to the exact item the person came from. */
    @Override public void onBackPressed() {
        if (safe || screen.equals("home")) return; String to = "home"; if (screen.startsWith("menu:")) { show(menuFrom, "app:" + screen.substring(5)); return; } if (screen.equals("type:person")) to = "profiles"; else if (screen.startsWith("pick:") || screen.equals("buttons") || screen.equals("type:name") || screen.equals("type:city") && "settings".equals(menuFrom)) to = "settings"; else if (screen.equals("dock")) to = menuFrom; else if (screen.equals("inputs")) to = "quick";
        show(to, last.get(to));
    }
    /** The TV may close this app to give a film more memory, so the place is written down before leaving. */
    private void remember() { String t = tag(); look.all.edit().putString("place", (screen.equals("apps") ? "apps" : "home") + "\n" + (screen.equals("home") || screen.equals("apps") ? t : last.get("home"))).putLong("placeAt", System.currentTimeMillis()).apply(); }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (screen.equals("saver")) { int k = e.getKeyCode(); if (k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_VOLUME_MUTE) return super.dispatchKeyEvent(e); if (e.getAction() == KeyEvent.ACTION_UP) show("home", null); return true; }
        int job = safe ? Buttons.NONE : Buttons.job(e.getKeyCode(), -1, -1); if (job != Buttons.NONE) { if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0 && !Buttons.act(this, job)) note("This TV has no page for that"); return true; }
        return super.dispatchKeyEvent(e);
    }

    // ---- keeping things up to date
    private void loadApps() {
        final Context c = getApplicationContext();
        new Thread(new Runnable() { public void run() {
            final List<Apps.App> l = Apps.load(c); for (Apps.App a : l) Apps.art(c, a);
            h.post(new Runnable() { public void run() { if (isDestroyed()) return; boolean fresh = apps.isEmpty(); apps = l; if (screen.equals("home") || screen.equals("apps")) { show(screen, fresh ? waiting : tag()); waiting = null; } } });
        } }).start();
    }
    private void beat() {
        String m = android.text.format.DateFormat.format("HH:mm", new Date()).toString();
        if (!m.equals(minute)) { minute = m; if (clock != null) clock.setText(m); if (!Scene.pick(this, look).equals(Scene.shown)) show(screen, tag()); else if (screen.equals("saver") && page.getChildCount() > 0) page.getChildAt(0).invalidate(); }
        int n = Data.net(this); if (n != net) { boolean back = n == 2; net = n; if (back) data.retry(); if (!screen.startsWith("type:") && !screen.equals("search") && !screen.equals("saver")) show(screen, tag()); }
        if (net == 2) data.tick(look);
        if (news != null && screen.equals("home") && SystemClock.elapsedRealtime() - newsTurn >= 60000) { newsTurn = SystemClock.elapsedRealtime(); news.next(); newsAt = news.at; }
        if ((screen.equals("home") && playing != null || mini != null) && music.read(this)) { if (playing != null) playing.invalidate(); if (mini != null) mini.invalidate(); } if (volume != null) vol(0);
    }
    private void fresh() {
        if (isDestroyed()) return; if (weather != null) weather.invalidate(); if (news != null) news.invalidate();
        if (score != null) { score.all = data.matches; score.setVisibility(net == 2 && score.now() != null ? View.VISIBLE : View.GONE); score.requestLayout(); score.invalidate(); }
    }
    private String tag() { View f = page.findFocus(); return f == null || f.getTag() == null ? null : String.valueOf(f.getTag()); }

    // ---- layout helpers, in 1280 x 720 units
    private static FrameLayout.LayoutParams full() { return new FrameLayout.LayoutParams(-1, -1); }
    private <T extends View> T put(T v, float x, float y, float w, float hh) { return put(page, v, x, y, w, hh); }
    private static <T extends View> T put(ViewGroup g, T v, float x, float y, float w, float hh) { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w < 0 ? (int) w : U.p(w), hh < 0 ? (int) hh : U.p(hh)); p.leftMargin = U.p(x); p.topMargin = U.p(y); g.addView(v, p); return v; }
    private TextView label(String s, float size, Typeface t, int color) { TextView v = new TextView(this); v.setText(s); v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * U.S); v.setTypeface(t); v.setTextColor(color); v.setIncludeFontPadding(false); v.setSingleLine(true); v.setEllipsize(TextUtils.TruncateAt.END); if (size >= 20) v.setLetterSpacing(size >= 40 ? -0.03f : -0.018f); v.setShadowLayer(U.p(6), 0, U.p(1), 0x59000000); return v; }
    private void title(String s) { put(label(s, 40, U.bold, -1), 48, 98, 1100, -2); }
    private Runnable go(final String s) { return new Runnable() { public void run() { show(s, s.equals("home") ? last.get(s) : null); } }; }
    private Runnable open(final String... actions) { return new Runnable() { public void run() { launch(actions); } }; }
    private void launch(String... actions) {
        for (String a : actions) try { startActivity(new Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; } catch (RuntimeException ignored) { }
        try { startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { note("This TV has no page for that"); }
    }
    private void note(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    /** Names the chosen menu icon in small text under it. */
    @Override public void focused(final Views.Base v) {
        if (tip == null) return; final TextView t = tip; if (!(v instanceof Views.Pill) || ((Views.Pill) v).always) { t.setVisibility(View.INVISIBLE); return; } t.setText(v.name);
        t.post(new Runnable() { public void run() { if (t != tip || !v.isFocused()) return; int[] a = new int[2]; v.getLocationInWindow(a); t.measure(0, 0); t.setTranslationX(Math.min(a[0] + v.getWidth() / 2f - t.getMeasuredWidth() / 2f, U.p(1232) - t.getMeasuredWidth())); t.setVisibility(View.VISIBLE); } });
    }

    void show(String s, String focus) {
        if (!s.equals(screen) && page.getChildCount() > 0) { String t = tag(); if (t != null) last.put(screen, t); if (s.startsWith("menu:")) menuFrom = screen.startsWith("menu:") ? menuFrom : screen; else if (!s.startsWith("pick:") && !screen.startsWith("menu:")) menuFrom = screen; }
        if (s.equals("search") && !screen.equals("search")) input = ""; screen = s; clock = tip = null; weather = null; news = null; playing = null; score = null; volume = null; mini = null; page.removeAllViews();
        String w = Scene.pick(this, look); if (wallpaper == null || !w.equals(Scene.shown)) { Bitmap old = wallpaper; wallpaper = Scene.make(this, w); if (old == null || !shown) wall.setImageBitmap(wallpaper); else { TransitionDrawable t = new TransitionDrawable(new Drawable[]{new BitmapDrawable(getResources(), old), new BitmapDrawable(getResources(), wallpaper)}); wall.setImageDrawable(t); t.startTransition(900); final Bitmap now = wallpaper; h.postDelayed(new Runnable() { public void run() { if (wallpaper == now) wall.setImageBitmap(now); } }, 1100); } dim.setImageBitmap(Scene.soft); dim.setColorFilter((Math.round(255 * (0.5f + 0.24f * Scene.bright)) << 24) | 0x101418, PorterDuff.Mode.SRC_ATOP); }
        dim.setVisibility(s.equals("home") || s.equals("quick") || s.equals("look") || s.equals("saver") ? View.GONE : View.VISIBLE);
        if (s.equals("saver")) { Views.Clock c = put(new Views.Clock(this, wallpaper), 0, 0, -1, -1); c.d = data; c.setFocusable(true); c.requestFocus(); return; }
        String first = null;
        if (s.equals("home") || s.equals("quick")) first = home(); else if (s.equals("apps")) first = allApps(); else if (s.equals("look")) first = looks(); else if (s.equals("profiles")) first = profiles(); else if (s.equals("search")) first = search(); else if (s.equals("settings")) first = settings(); else if (s.equals("inputs")) first = inputs(); else if (s.equals("dock")) first = dockChooser(); else if (s.equals("buttons")) first = buttons(); else if (s.startsWith("menu:")) first = menu(s.substring(5)); else if (s.startsWith("pick:")) first = picker(s.substring(5)); else if (s.startsWith("type:")) first = typing(s.substring(5));
        if (!s.startsWith("menu:")) bar(); if (s.equals("quick")) { block(page); first = quick(); }
        View f = focus == null ? null : page.findViewWithTag(focus); if (f == null || !f.isFocusable()) f = page.findViewWithTag(first); if (f != null) f.requestFocus();
    }
    /** Keeps the remote inside a panel that is open on top. */
    private void block(ViewGroup g) { for (int i = 0; i < g.getChildCount(); i++) { View v = g.getChildAt(i); if (v instanceof ViewGroup) block((ViewGroup) v); else if (v.isFocusable()) v.setFocusable(false); } }

    private void bar() {
        minute = android.text.format.DateFormat.format("HH:mm", new Date()).toString(); boolean words = look.get("menu").equals("Words"), at = screen.equals("home") || screen.equals("quick"); Views.Capsule r = new Views.Capsule(this);
        if (!at) pill(r, "Home", Draw.HOME, words, go("home")); String n = net == 2 ? "Connected" : net == 1 ? "No internet" : "Not connected"; Views.Pill p = new Views.Pill(this, n, net == 2 ? Draw.WIFI : Draw.NOWIFI, net != 2, false, this); p.does(open(Settings.ACTION_WIFI_SETTINGS)); r.addView(p);
        pill(r, "Search", Draw.SEARCH, words, go("search")); pill(r, "Controls", Draw.CONTROLS, words, go("quick")); pill(r, "Look", Draw.LOOK, words, go("look")); pill(r, "Settings", Draw.GEAR, words, go("settings"));
        clock = label(minute, 21, U.semi, -1); clock.setPadding(U.p(10), 0, U.p(14), 0); r.addView(clock); FrameLayout.LayoutParams q = new FrameLayout.LayoutParams(-2, U.p(52), Gravity.RIGHT | Gravity.TOP); q.topMargin = U.p(28); q.rightMargin = U.p(48); page.addView(r, q);
        tip = put(label("", 16, U.semi, -1), 0, 88, -2, -2); tip.setVisibility(View.INVISIBLE); if (!at) put(label(date(), 19, U.semi, -1), 48, 44, 500, -2);
    }
    private static String date() { return android.text.format.DateFormat.format("EEEE d MMMM", new Date()).toString(); }
    private void pill(LinearLayout r, String n, String icon, boolean words, Runnable a) { Views.Pill p = new Views.Pill(this, n, words ? null : icon, words, false, this); p.does(a); r.addView(p); }
    private Views.Face face(int i, String tag, boolean plus) { Views.Face f = new Views.Face(this, tag, look.tint(i), plus, this); if (!plus) f.photo = Photos.face(this, look.names().get(i), i == 0); return f; }

    private String home() {
        if (look.who == 0 && look.name().equals("Me") && !look.all.getBoolean("named", false)) { String n = Photos.called(this); if (n != null) { List<String> l = look.names(); l.set(0, n); look.names(l); look.all.edit().putBoolean("named", true).apply(); } }
        Views.Face f = put(face(look.who, "Profile", false), 44, 24, 60, 60); f.says(look.name(), "").does(go("profiles"));
        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY); put(label((hr < 5 ? "Good night" : hr < 12 ? "Good morning" : hr < 17 ? "Good afternoon" : "Good evening") + (look.name().equals("Me") ? "" : ", " + look.name()), 24, U.semi, -1), 116, 30, 400, -2); put(label(date(), 17, U.medium, 0xD9FFFFFF), 116, 60, 400, -2);
        boolean w = look.on("Weather"), n = look.on("News"), m = look.on("Music"), on = net == 2; float x = 48, end = 1232 - (m ? 440 : 0);
        if (w) { float ww = !n && !m ? 420 : 270; weather = put(new Views.Weather(this, this), x, 306, ww, 164); weather.d = data; weather.online = on; weather.does(go("type:city")); x += ww + 20; }
        if (n) { news = put(new Views.News(this, this), x, 306, end - x, 164); news.d = data; news.online = on; news.at = newsAt; final Views.News v = news; v.does(new Runnable() { public void run() { v.next(); newsAt = v.at; newsTurn = SystemClock.elapsedRealtime(); } }); }
        if (m) { playing = put(new Views.Playing(this, this), n ? 812 : x, 306, 420, 164); playing.m = music; music.read(this); playing.does(new Runnable() { public void run() { if (!music.allowed) launch("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"); else music.toggle(); } }); }
        if (look.on("Scores")) { score = new Views.Score(this, this); FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-2, U.p(44), Gravity.CENTER_HORIZONTAL | Gravity.TOP); sp.topMargin = U.p(look.get("menu").equals("Words") ? 104 : 32); page.addView(score, sp); score.all = data.matches; score.at = scoreAt; score.setVisibility(on && score.now() != null ? View.VISIBLE : View.GONE); final Views.Score v = score; v.does(new Runnable() { public void run() { if (!v.all.isEmpty()) scoreAt = v.at = (v.at + 1) % v.all.size(); v.requestLayout(); v.invalidate(); } }); }
        final List<Apps.App> a = dock(); boolean sq = look.square(), large = look.get("size").equals("Large"); int max = Math.min(sq ? 9 : 6, a.size()); float tw = sq ? 96 : large ? 168 : 140, th = sq ? 96 : large ? 95 : 79, total = max * tw + Math.max(0, max - 1) * 20 + 44, left = (1280 - total) / 2;
        if (max > 0) { put(new View(this) { @Override protected void onDraw(Canvas c) { Draw.glass(c, this, new RectF(0, 0, getWidth(), getHeight()), look.corner(22, 38, 60), false); } }, left, 494, total, th + 44); for (int i = 0; i < max; i++) tile(page, a.get(i), sq, left + 22 + i * (tw + 20), 516, tw, th); }
        Views.Pill p = new Views.Pill(this, "All apps", null, true, true, this); p.does(go("apps")); FrameLayout.LayoutParams q = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL | Gravity.TOP); q.topMargin = U.p(656); page.addView(p, q);
        return max > 0 ? "app:" + a.get(0).pkg : "All apps";
    }
    private void tile(ViewGroup g, final Apps.App a, boolean sq, float x, float y, float w, float hh) {
        Views.Tile t = put(g, new Views.Tile(this, "app:" + a.pkg, a, sq, this), x, y, w, hh);
        t.does(new Runnable() { public void run() { try { Intent i = Apps.open(HomeActivity.this, a.pkg); if (i == null) i = new Intent(Intent.ACTION_MAIN).setClassName(a.pkg, a.info.activityInfo.name); startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { note(a.name + " could not be opened"); } } });
        t.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { show("menu:" + a.pkg, null); return true; } });
    }
    private String grid(List<Apps.App> a, float top, float height) {
        boolean sq = look.square(); int cols = sq ? 6 : 5; float cw = sq ? 197 : 237, rh = sq ? 177 : 152; ScrollView s = new ScrollView(this); s.setFocusable(false); s.setVerticalScrollBarEnabled(false); s.setSmoothScrollingEnabled(true); FrameLayout g = new FrameLayout(this); g.setClipChildren(false); g.setFocusable(false); s.addView(g, new FrameLayout.LayoutParams(-1, -2));
        for (int i = 0; i < a.size(); i++) { float x = 16 + i % cols * cw, y = 22 + i / cols * rh; if (sq) { tile(g, a.get(i), true, x + 38, y, 120, 120); TextView t = label(a.get(i).name, 18, U.semi, -1); t.setGravity(Gravity.CENTER); put(g, t, x, y + 136, 196, 30); } else tile(g, a.get(i), false, x, y, 217, 122); }
        g.setPadding(0, 0, 0, U.p(24)); put(s, 32, top, 1216, height); return a.isEmpty() ? "Home" : "app:" + a.get(0).pkg;
    }
    /** The dock: the person's own choice, or the first nine apps until they choose. */
    private List<Apps.App> dock() {
        List<Apps.App> all = Apps.order(apps, look, false), out = new ArrayList<Apps.App>(); if (look.get("dock").length() == 0) return new ArrayList<Apps.App>(all.subList(0, Math.min(9, all.size())));
        for (String p : look.list("dock")) for (Apps.App a : apps) if (a.pkg.equals(p)) out.add(a); return out;
    }
    private void dock(List<Apps.App> l) { List<String> n = new ArrayList<String>(); n.add("-"); for (Apps.App a : l) n.add(a.pkg); look.list("dock", n); }
    private static int find(List<Apps.App> l, String pkg) { for (int i = 0; i < l.size(); i++) if (l.get(i).pkg.equals(pkg)) return i; return -1; }
    private boolean toggleDock(String pkg) { List<Apps.App> d = dock(); int i = find(d, pkg); if (i >= 0) d.remove(i); else { if (d.size() >= 9) { note("The dock is full. Remove one app first."); return false; } int k = find(apps, pkg); if (k < 0) return false; d.add(apps.get(k)); } dock(d); return true; }
    private String dockChooser() {
        title("Choose your dock"); final TextView count = put(label("", 20, U.medium, 0xD9FFFFFF), 700, 112, 532, 30); count.setGravity(Gravity.RIGHT); String f = grid(Apps.order(apps, look, false), 152, 568); marks(count);
        for (final Views.Tile t : tiles(page, new ArrayList<Views.Tile>())) { t.does(new Runnable() { public void run() { toggleDock(t.app.pkg); marks(count); } }); t.setOnLongClickListener(null); t.setLongClickable(false); } return f;
    }
    private void marks(TextView count) { List<Apps.App> d = dock(); for (Views.Tile t : tiles(page, new ArrayList<Views.Tile>())) { t.mark = find(d, t.app.pkg) + 1; t.invalidate(); } count.setText(d.size() + " of 9, in this order"); }
    private static List<Views.Tile> tiles(ViewGroup g, List<Views.Tile> l) { for (int i = 0; i < g.getChildCount(); i++) { View v = g.getChildAt(i); if (v instanceof Views.Tile) l.add((Views.Tile) v); else if (v instanceof ViewGroup) tiles((ViewGroup) v, l); } return l; }
    private String allApps() { title("All apps"); return grid(Apps.order(apps, look, false), 152, 568); }

    private String menu(final String pkg) {
        Apps.App app = null; for (Apps.App a : apps) if (a.pkg.equals(pkg)) app = a; if (app == null) { h.post(go("home")); return null; }
        title(app.name); boolean docked = find(dock(), pkg) >= 0; final String[][] m = {{"Dock", docked ? "Remove from the dock" : "Add to the dock"}, {"First", "Move to the front"}, {"Left", "Move one place left"}, {"Right", "Move one place right"}, {"Hide", "Hide this app"}, {"Info", "App details"}, {"Cancel", "Close"}};
        for (int i = 0; i < m.length; i++) { final String k = m[i][0]; Views.Opt o = put(new Views.Opt(this, "menu " + k, m[i][1], null, false, true, this), 48, 176 + i * 72, 520, 68); o.size = 20; o.corner = 20; o.icon = Draw.path(k.equals("Dock") ? Draw.DOCK : k.equals("First") ? Draw.FRONT : k.equals("Left") ? Draw.LEFT : k.equals("Right") ? Draw.RIGHT : k.equals("Hide") ? Draw.EYE : k.equals("Info") ? Draw.INFO : Draw.CLOSE, U.S); o.badge = k.equals("Dock") ? 0xFF5E5CE6 : k.equals("Hide") ? 0xFFE5352B : 0xFF636366; o.does(new Runnable() { public void run() { arrange(pkg, k); } }); } return "menu Dock";
    }
    private void arrange(String pkg, String k) {
        if (k.equals("Info")) { try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { launch(); } return; }
        if (k.equals("Dock")) { toggleDock(pkg); show(menuFrom, "app:" + pkg); return; }
        if (menuFrom.equals("home") && !k.equals("Hide") && !k.equals("Cancel")) { List<Apps.App> d = dock(); int i = find(d, pkg), j = k.equals("First") ? 0 : k.equals("Left") ? i - 1 : i + 1; if (i >= 0 && j >= 0 && j < d.size()) { d.add(j, d.remove(i)); dock(d); } if (k.equals("First")) show("home", "app:" + pkg); else show("menu:" + pkg, "menu " + k); return; }
        if (k.equals("Hide")) { List<Apps.App> d = dock(); int at = find(d, pkg); if (at >= 0) { d.remove(at); dock(d); } List<String> l = look.list("hidden"); if (!l.contains(pkg)) l.add(pkg); look.list("hidden", l); note("Hidden. Bring it back in Settings."); show(menuFrom, null); return; }
        if (!k.equals("Cancel")) { List<String> l = new ArrayList<String>(); for (Apps.App a : Apps.order(apps, look, true)) l.add(a.pkg); List<String> hidden = look.list("hidden"); int i = l.indexOf(pkg), j = i; if (k.equals("First")) j = 0; else { int d = k.equals("Left") ? -1 : 1; j = i + d; while (j > 0 && j < l.size() - 1 && hidden.contains(l.get(j))) j += d; } if (i >= 0 && j >= 0 && j < l.size()) { l.remove(i); l.add(j, pkg); look.list("order", l); } }
        if (k.equals("Left") || k.equals("Right")) show("menu:" + pkg, "menu " + k); else show(menuFrom, "app:" + pkg);
    }

    private String looks() {
        put(new Views.Panel(this), 48, 92, 720, 604); put(label("Change the look", 34, U.bold, -1), 78, 112, 600, -2);
        String[][] g = {{"Wallpaper", "wallpaper", "By time", "Random", "My photos"}, {"Change every", "every", "15 min", "1 hour", "1 day"}, {"Glass", "glass", "Clear", "Frosted", "Tinted", "Solid"}, {"Highlight", "accent", "Amber", "Sky", "Mint", "White"}, {"Corners", "corners", "Crisp", "Soft", "Round"}, {"App size", "size", "Medium", "Large", "Square"}, {"Menu", "menu", "Icons", "Words"}, {"On Home", "", "Weather", "News", "Scores", "Music"}};
        for (int i = 0; i < g.length; i++) {
            float y = 164 + i * 65; put(label(g[i][0], 17, U.semi, 0xD9FFFFFF), 74, y + 20, 116, -2); int n = g[i].length - 2; float w = 552f / n;
            for (int j = 0; j < n; j++) {
                final String key = g[i][1], v = g[i][j + 2]; boolean lit = key.length() == 0 ? look.on(v) : look.get(key).equals(v); Views.Opt o = put(new Views.Opt(this, "look " + g[i][0] + v, v, null, lit, false, this), 192 + j * w, y, w - 4, 60);
                if (key.equals("accent")) { o.fill = v.equals("Sky") ? 0xFF8FD3FF : v.equals("Mint") ? 0xFFA8E6B0 : v.equals("White") ? 0xFFFFFFFF : 0xFFFFC56B; }
                final String t = "look " + g[i][0] + v; o.does(new Runnable() { public void run() { if (key.length() == 0) look.set(v, look.on(v) ? "0" : "1"); else { if (key.equals("wallpaper") && look.get(key).equals(v)) look.set("random", String.valueOf((Integer.parseInt(look.get("random")) + 1) % 1000)); look.set(key, v); if (v.equals("My photos") && Scene.mine(HomeActivity.this).length == 0) note("No photos yet. Put some in the My wallpapers folder on your PC, then run the installer."); } show("look", t); } });
            }
        }
        List<Apps.App> a = dock(); boolean sq = look.square(), large = look.get("size").equals("Large"); int n = Math.min(sq ? 3 : 2, a.size()); float tw = sq ? 96 : large ? 168 : 140, th = sq ? 96 : large ? 95 : 79, total = n * tw + Math.max(0, n - 1) * 20 + 44, left = 1010 - total / 2;
        if (n > 0) { put(new View(this) { @Override protected void onDraw(Canvas c) { Draw.glass(c, this, new RectF(0, 0, getWidth(), getHeight()), look.corner(22, 38, 60), false); } }, left, 520, total, th + 44); for (int i = 0; i < n; i++) { Views.Tile t = put(new Views.Tile(this, "sample", a.get(i), sq, null), left + 22 + i * (tw + 20), 542, tw, th); t.setFocusable(false); } }
        return "look WallpaperBy time";
    }

    /** Laid out like the Mac's Control Centre: connections, music, small buttons and one thick slider. */
    private String quick() {
        put(new Views.Panel(this), 764, 90, 468, 452); put(new Views.Block(this), 782, 108, 212, 212);
        Views.Line w = put(new Views.Line(this, "quick Wi-Fi", net == 2 ? Draw.WIFI : Draw.NOWIFI, "Wi-Fi", net == 2 ? "Connected" : net == 1 ? "No internet" : "Off", net > 0, this), 790, 116, 196, 62); w.does(open(Settings.ACTION_WIFI_SETTINGS));
        boolean bt = Settings.Global.getInt(getContentResolver(), "bluetooth_on", 0) == 1; Views.Line b = put(new Views.Line(this, "quick Bluetooth", Draw.BLUETOOTH, "Bluetooth", bt ? "On" : "Off", bt, this), 790, 183, 196, 62); b.does(open(Settings.ACTION_BLUETOOTH_SETTINGS, "com.google.android.intent.action.CONNECT_INPUT"));
        Views.Line i = put(new Views.Line(this, "quick Inputs", Draw.TV, "Inputs", "HDMI and TV", false, this), 790, 250, 196, 62); i.does(go("inputs"));
        mini = put(new Views.Mini(this, "quick Music", this), 1002, 108, 212, 212); mini.m = music; music.read(this); mini.does(new Runnable() { public void run() { if (!music.allowed) launch("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"); else { music.toggle(); mini.invalidate(); } } });
        Object[][] q = {{"Picture", Draw.SUN, open(Settings.ACTION_DISPLAY_SETTINGS)}, {"Sound", Draw.BARS, open(Settings.ACTION_SOUND_SETTINGS)}, {"Saver", Draw.MOON, go("saver")}, {"Dock", Draw.DOCK, go("dock")}}; for (int k = 0; k < 4; k++) { Views.Cube o = put(new Views.Cube(this, "quick " + q[k][0], (String) q[k][1], (String) q[k][0], this), 782 + k * 110, 330, 102, 88); o.does((Runnable) q[k][2]); }
        put(new Views.Block(this), 782, 428, 432, 96); put(label("Volume", 15, U.semi, 0xD9FFFFFF), 800, 438, 200, -2); volume = put(new Views.Slide(this, "quick Volume", Draw.SPEAKER, new Views.Slide.Move() { public void by(int d) { vol(d); } }, this), 798, 464, 400, 46); vol(0); return "quick Wi-Fi";
    }
    private void vol(int d) { try { AudioManager a = (AudioManager) getSystemService(AUDIO_SERVICE); if (d != 0) a.adjustStreamVolume(AudioManager.STREAM_MUSIC, d < 0 ? AudioManager.ADJUST_LOWER : AudioManager.ADJUST_RAISE, 0); float p = a.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) Math.max(1, a.getStreamMaxVolume(AudioManager.STREAM_MUSIC)); if (p != volume.part) { volume.part = p; volume.invalidate(); } } catch (RuntimeException e) { if (d != 0) note("The TV did not allow that"); } }

    /** Places a card on a bento grid six columns wide. Rows start under the page title. */
    private Views.Card card(String tag, String icon, int badge, String top, String low, int x, int y, int w, int hh, float row, Runnable a) {
        float g = 14, cw = (1184 - 5 * g) / 6; Views.Card c = put(new Views.Card(this, tag, icon, badge, top, low, hh > 1, this), 48 + x * (cw + g), 160 + y * (row + g), w * cw + (w - 1) * g, hh * row + (hh - 1) * g); c.grow = 1f + 8f / (w * cw + (w - 1) * g); c.does(a); return c;
    }
    private String inputs() {
        title("Inputs"); List<Object[]> l = new ArrayList<Object[]>();
        try { for (final TvInputInfo i : ((TvInputManager) getSystemService(TV_INPUT_SERVICE)).getTvInputList()) if (i.isPassthroughInput()) l.add(new Object[]{String.valueOf(i.loadLabel(this)), new Runnable() { public void run() { try { startActivity(new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(i.getId())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { note("This input could not be opened. Use the remote's input button."); } } }}); } catch (RuntimeException ignored) { }
        Collections.sort(l, new Comparator<Object[]>() { public int compare(Object[] a, Object[] b) { String x = (String) a[0], y = (String) b[0]; boolean p = x.toUpperCase(Locale.ROOT).startsWith("HDMI"), q = y.toUpperCase(Locale.ROOT).startsWith("HDMI"); return p != q ? (p ? -1 : 1) : x.compareToIgnoreCase(y); } });
        final Intent liveTv = Apps.open(this, "com.mediatek.wwtv.tvcenter"); if (liveTv != null) l.add(new Object[]{"Live TV", new Runnable() { public void run() { try { startActivity(liveTv.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { note("Live TV could not be opened"); } } }});
        int n = Math.min(8, l.size()), small = Math.max(0, n - 2);
        for (int i = 0; i < n; i++) { String t = (String) l.get(i)[0]; boolean hd = t.toUpperCase(Locale.ROOT).startsWith("HDMI"), live = t.equals("Live TV"); String icon = hd ? Draw.HDMI : live ? Draw.TV : Draw.RIGHT; int color = hd ? 0xFF0A84FF : live ? 0xFFE5352B : 0xFF636366; String low = hd ? "Consoles, decoders and laptops" : live ? "Channels from the aerial" : "Other devices"; int k = i - 2, across = Math.min(3, small);
            if (i < 2) card("input " + i, icon, color, t, low, n == 1 ? 0 : i * 3, 0, n == 1 ? 6 : 3, 2, 122, (Runnable) l.get(i)[1]); else { int in = Math.min(across, small - k / across * across), w = 6 / in; card("input " + i, icon, color, t, low, k % across * w, 2 + k / across, w, 1, 122, (Runnable) l.get(i)[1]); } }
        if (l.isEmpty()) put(label("The TV did not share its inputs. Use the input button on your remote.", 24, U.medium, -1), 48, 200, 1100, -2); return l.isEmpty() ? "Home" : "input 0";
    }
    private String settings() {
        title("Settings"); final int hidden = look.list("hidden").size();
        final int blue = 0xFF0A84FF, gray = 0xFF636366; float h = 121; String line = net == 2 ? "Connected" : net == 1 ? "No internet" : "Not connected"; boolean bt = Settings.Global.getInt(getContentResolver(), "bluetooth_on", 0) == 1; List<Apps.App> d = dock();
        card("set Network", net == 2 ? Draw.WIFI : Draw.NOWIFI, blue, "Network", line, 0, 0, 2, 1, h, open(Settings.ACTION_WIFI_SETTINGS));
        Views.Card k = card("set Look", Draw.LOOK, 0xFF5E5CE6, "Look", "Photos, glass and icons", 2, 0, 2, 2, h, go("look")); k.photo = wallpaper;
        k = card("set City", Draw.PIN, 0xFFE8730C, data.city().length() > 0 ? data.city() : "City", data.hasWeather ? Parse.sky(data.code) : "Choose for the weather", 4, 0, 2, 1, h, go("type:city")); if (data.hasWeather) k.large = data.degrees + "\u00B0";
        card("set Bluetooth", Draw.BLUETOOTH, blue, "Bluetooth", bt ? "On" : "Off", 0, 1, 1, 1, h, open(Settings.ACTION_BLUETOOTH_SETTINGS, "com.google.android.intent.action.CONNECT_INPUT")); card("set Sound", Draw.SPEAKER, 0xFFFF375F, "Sound", "TV settings", 1, 1, 1, 1, h, open(Settings.ACTION_SOUND_SETTINGS));
        card("set News", Draw.PAPER, 0xFFE5352B, "News: " + data.topic(), data.news.isEmpty() ? "BBC" : data.news.get(0), 4, 1, 2, 1, h, go("pick:news"));
        k = card("set Dock", Draw.DOCK, 0xFF5E5CE6, "Dock", d.size() + (d.size() == 1 ? " app" : " apps"), 0, 2, 2, 1, h, go("dock")); k.row = new ArrayList<Bitmap>(); for (Apps.App a : d) if (a.square != null && k.row.size() < 6) k.row.add(a.square);
        card("set Picture", Draw.SUN, 0xFF32ADE6, "Picture", "TV settings", 2, 2, 1, 1, h, open(Settings.ACTION_DISPLAY_SETTINGS)); k = card("set Your name", Draw.PERSON, 0xFFAF52DE, look.name(), "Your name", 3, 2, 1, 1, h, go("type:name")); k.face = Photos.face(this, look.name(), look.who == 0);
        String next = "Matches and scores"; for (Parse.Match m : data.matches) if (m.live || m.tag.equals("Next")) { next = m.home + (m.live ? " " + m.score + " " : " v ") + m.away + ", " + m.clock; break; } card("set Sport", Draw.BALL, 0xFF248A3D, data.league(), next, 4, 2, 2, 1, h, go("pick:sport"));
        card("set Hidden apps", Draw.EYE, gray, "Hidden apps", hidden == 0 ? "None" : "Show " + hidden, 0, 3, 1, 1, h, new Runnable() { public void run() { if (hidden > 0) { look.set("hidden", ""); show("settings", "set Hidden apps"); } } }); card("set Apps", Draw.GRID, gray, "Apps", "Manage", 1, 3, 1, 1, h, open(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS, Settings.ACTION_APPLICATION_SETTINGS));
        card("set All TV settings", Draw.GEAR, gray, "All settings", "On this TV", 2, 3, 1, 1, h, open(Settings.ACTION_SETTINGS)); card("set Remote", Draw.CONTROLS, 0xFF248A3D, "Remote", "Buttons", 3, 3, 1, 1, h, go("buttons")); card("set Saver", Draw.MOON, 0xFF3A3A8C, "Screensaver", "Start now", 4, 3, 1, 1, h, go("saver")); card("set About", Draw.INFO, gray, "About", "Glass Home 1.2", 5, 3, 1, 1, h, go("pick:about")); return "set Network";
    }
    /** Shows whether the remote's Settings and Live TV buttons work, and can learn them from an unusual remote. */
    private String buttons() {
        title("Remote buttons"); final boolean on = Buttons.on(this); TextView t = label("", 24, U.semi, -1); put(t, 48, 620, 1184, 40);
        t.setText(!on ? "These two buttons work only inside Glass Home until you turn on the helper." : Buttons.google(this) ? "Google's home screen is on, so it looks after these buttons." : "The button helper is on. If a button does nothing, choose it above to teach it.");
        teach("Settings button", "Opens this TV's settings", Buttons.SETTINGS, Draw.GEAR, 0xFF636366, 0, on, t); teach("Live TV button", "Opens the channels", Buttons.TV, Draw.TV, 0xFFE5352B, 3, on, t);
        Views.Card k = card("btn helper", Draw.CONTROLS, 0xFF248A3D, "Button helper", on ? "On" : "Off. Press OK to open Accessibility", 0, 2, 6, 1, 130, open(Settings.ACTION_ACCESSIBILITY_SETTINGS)); k.lit = on; return "btn " + Buttons.SETTINGS;
    }
    private void teach(final String name, String low, final int job, String icon, int color, int x, final boolean on, final TextView t) {
        card("btn " + job, icon, color, name, low, x, 0, 3, 2, 130, new Runnable() { public void run() {
            if (!on) { t.setText("Turn on the button helper first."); return; } t.setText("Now press the " + name + " on your remote.");
            final boolean[] done = {false}; ResultReceiver r = new ResultReceiver(h) { @Override protected void onReceiveResult(int code, Bundle b) { done[0] = true; t.setText("Saved. The " + name + " will work in every app."); } };
            try { startService(new Intent(HomeActivity.this, Buttons.class).putExtra("learn", job).putExtra("reply", r)); } catch (RuntimeException e) { t.setText("The button helper did not answer. Turn it off and on again."); return; }
            h.postDelayed(new Runnable() { public void run() { if (!done[0]) t.setText("Nothing was received. This TV may keep that button to itself."); } }, 15500);
        } });
    }
    private String picker(final String what) {
        if (what.equals("about")) { title("About"); TextView t = label("Glass Home 1.2\n\nWeather by Open-Meteo.com (CC BY 4.0)\nHeadlines from BBC News\nMatches from TheSportsDB.com\nInter typeface, SIL Open Font License\nPhotos (CC0, CC BY-SA 2.0 and 4.0, cropped): T. Consonni, D. Baertschiger, kcpru, gregor,\nW. Beckwith, A. Ridley, the5sheepdev, N. Adnan, M. Niess, U. Nakade, Quangpraha,\nV. Drobinin, T. Lisbin, S. Stefancik, K. Roller, A. Pelletier", 24, U.medium, -1); t.setSingleLine(false); t.setLineSpacing(U.p(8), 1f); put(t, 48, 196, 1100, -2); return "Home"; }
        title(what.equals("news") ? "Choose your news" : "Choose your sport"); String[][] o = what.equals("news") ? Data.TOPICS : Data.LEAGUES; String now = what.equals("news") ? data.topic() : data.league();
        int[][] at = {{0, 0, 3, 2}, {3, 0, 3, 1}, {3, 1, 3, 1}, {0, 2, 2, 1}, {2, 2, 2, 1}, {4, 2, 2, 1}}; boolean ns = what.equals("news"); String[] pics = ns ? new String[]{Draw.GLOBE, Draw.GLOBE, Draw.CUP, Draw.BALL, Draw.CHIP, Draw.CHART} : new String[]{Draw.BALL, Draw.CUP, Draw.BALL, Draw.BALL, Draw.BALL, Draw.HOOP}; int[] tint = {0xFFE8730C, 0xFF0A84FF, 0xFF5E5CE6, 0xFF248A3D, 0xFFAF52DE, 0xFFE5352B}; String[] sub = ns ? new String[]{"Stories from across the continent", "Global headlines", "All sports", "Matches and transfers", "Gadgets and the internet", "Money and markets"} : new String[]{"England", "Europe's top clubs", "Spain", "Italy", "Germany", "Basketball, USA"};
        for (int i = 0; i < Math.min(6, o.length); i++) { final String n = o[i][0]; Views.Card v = card("pick " + n, pics[i], tint[i], n, sub[i], at[i][0], at[i][1], at[i][2], at[i][3], 150, new Runnable() { public void run() { if (what.equals("news")) { data.topic(n); newsAt = 0; } else { data.league(n); scoreAt = 0; } show("settings", what.equals("news") ? "set News" : "set Sport"); } }); v.lit = n.equals(now); } return "pick " + now;
    }
    private EditText box(String tip, String text) {
        final EditText e = new EditText(this); e.setTag("box"); e.setHint(tip); e.setText(text); e.setSelection(e.length()); e.setSingleLine(true); e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); e.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 28 * U.S); e.setTypeface(U.medium); e.setTextColor(-1); e.setHintTextColor(0xB3FFFFFF); e.setPadding(U.p(30), 0, U.p(30), 0);
        final GradientDrawable off = new GradientDrawable(), on = new GradientDrawable(); for (GradientDrawable d : new GradientDrawable[]{off, on}) { d.setColor(0x4D101418); d.setCornerRadius(U.p(38)); } off.setStroke(U.p(1), 0x4DFFFFFF); on.setStroke(U.p(3), 0xFFFFFFFF); StateListDrawable s = new StateListDrawable(); s.addState(new int[]{android.R.attr.state_focused}, on); s.addState(new int[0], off); e.setBackground(s); return e;
    }
    private void keys(EditText e, boolean on) { InputMethodManager m = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE); if (on) m.showSoftInput(e, 0); else m.hideSoftInputFromWindow(e.getWindowToken(), 0); }
    private String typing(final String what) {
        final boolean city = what.equals("city"); title(city ? "Which city?" : what.equals("person") ? "Add a person" : "What should we call you?"); final EditText e = put(box(city ? "Type a city" : "Type a name", what.equals("name") && !look.name().equals("Me") ? look.name() : ""), 48, 190, 1184, 76); final FrameLayout list = put(new FrameLayout(this), 0, 290, 1280, 420);
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int id, KeyEvent k) {
            if (k != null && k.getAction() != KeyEvent.ACTION_DOWN) return true; final String t = e.getText().toString().trim(); if (t.length() == 0) return true; keys(e, false);
            if (!city) { List<String> n = look.names(); String s = t.length() > 20 ? t.substring(0, 20) : t; if (what.equals("person")) { n.add(s); look.names(n); look.use(n.size() - 1); } else { n.set(look.who, s); look.names(n); } show("home", null); return true; }
            list.removeAllViews(); put(list, label("Looking for " + t, 22, U.medium, -1), 48, 10, 1000, -2);
            data.places(t, new Data.Done() { public void done(List<String[]> p, boolean bad) { if (!screen.equals("type:city")) return; list.removeAllViews(); if (p.isEmpty()) { put(list, label(bad ? "Could not search. Check the internet and try again." : "No city found. Check the spelling.", 22, U.medium, -1), 48, 10, 1000, -2); return; }
                for (int i = 0; i < p.size(); i++) { final String[] c = p.get(i); Views.Opt o = put(list, new Views.Opt(HomeActivity.this, "city " + i, c[0], c[3], false, true, HomeActivity.this), 42 + i % 3 * 400, 6 + i / 3 * 104, 390, 96); o.size = 20; o.corner = 20; o.icon = Draw.path(Draw.PIN, U.S); o.badge = 0xFFE8730C; o.does(new Runnable() { public void run() { data.city(c); show("home", "Weather"); } }); if (i == 0) o.requestFocus(); } } }); return true;
        } }); e.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { keys(e, true); } }); return "box";
    }
    private String search() {
        final EditText e = put(box("Search apps, films and shows", input), 48, 104, 1184, 76); e.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI); final FrameLayout under = put(new FrameLayout(this), 0, 200, 1280, 520); under.setClipChildren(false); found(under);
        e.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence s, int a, int b, int c) { } public void onTextChanged(CharSequence s, int a, int b, int c) { } public void afterTextChanged(Editable s) { input = s.toString(); found(under); } });
        e.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { keys(e, true); } }); e.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int id, KeyEvent k) { if (k != null && k.getAction() != KeyEvent.ACTION_DOWN) return true; keys(e, false); View f = under.findViewWithTag("everywhere"); if (f == null) f = under.getFocusables(View.FOCUS_DOWN).isEmpty() ? null : (View) under.getFocusables(View.FOCUS_DOWN).get(0); if (f != null) f.requestFocus(); return true; } }); return "box";
    }
    private void found(FrameLayout g) {
        g.removeAllViews(); final String t = input.trim(); List<Apps.App> l = new ArrayList<Apps.App>(); for (Apps.App a : Apps.order(apps, look, false)) if (a.name.toLowerCase(Locale.ROOT).contains(t.toLowerCase(Locale.ROOT)) && l.size() < 6) l.add(a);
        put(g, label(t.length() == 0 ? "Your apps" : l.isEmpty() ? "No apps match" : "Apps found", 24, U.semi, -1), 48, 16, 700, -2);
        for (int i = 0; i < l.size(); i++) { float x = 48 + i * 197; tile(g, l.get(i), true, x + 42, 66, 112, 112); TextView n = label(l.get(i).name, 19, U.semi, -1); n.setGravity(Gravity.CENTER); put(g, n, x, 190, 196, 30); }
        if (t.length() > 0) { Views.Opt o = put(g, new Views.Opt(this, "everywhere", "Search films and shows for \u201C" + t + "\u201D", null, false, true, this), 42, 250, 800, 76); o.size = 20; o.corner = 20; o.icon = Draw.path(Draw.SEARCH, U.S); o.badge = 0xFF0A84FF; o.does(new Runnable() { public void run() { for (String a : new String[]{Intent.ACTION_ASSIST, Intent.ACTION_WEB_SEARCH}) try { startActivity(new Intent(a).putExtra("query", t).putExtra(android.app.SearchManager.QUERY, t).setPackage("com.google.android.katniss").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; } catch (RuntimeException ignored) { } note("Use the microphone button on your remote to search films and shows"); } }); }
    }
    private String profiles() {
        TextView t = label("Who's watching?", 56, U.bold, -1); t.setGravity(Gravity.CENTER); put(t, 48, 180, 1184, -2); List<String> n = look.names(); int count = Math.min(6, n.size() + 1); float left = 640 - count * 100;
        for (int i = 0; i < count; i++) { final int k = i; boolean plus = i == n.size(); final String s = plus ? "Add person" : n.get(i); Views.Face f = put(face(i, "face " + i, plus), left + i * 200 + 18, 300, 164, 164); f.grow = 1.1f; f.says(s, ""); f.does(plus ? go("type:person") : new Runnable() { public void run() { look.use(k); show("home", null); } }); TextView v = label(s, 24, U.semi, -1); v.setGravity(Gravity.CENTER); put(v, left + i * 200, 482, 200, -2); } return "face " + look.who;
    }
}
