package app.glasshome.tv;
import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import java.util.*;
/**
 * Gives the remote's Settings and Live TV buttons their jobs back when Google's home screen is turned off.
 * It sees button presses only, never what is on the screen, and passes every other button straight on.
 * Runs in its own small process so the home screen itself can still be closed to free memory.
 */
public final class Buttons extends AccessibilityService {
    static final int NONE = 0, SETTINGS = 1, TV = 2;
    private static final String[] GOOGLE = {"com.google.android.apps.tv.launcherx", "com.google.android.tvlauncher"};
    private final LinkedList<String> log = new LinkedList<String>(); private int learn; private long until, acted; private ResultReceiver reply;

    /** Google TV remotes send "notification" for the settings button. TCL sends "guide" for local channels, and some TCL remotes send 4001. */
    static int job(int code, int mySettings, int myTv) {
        if (code == mySettings) return SETTINGS; if (code == myTv) return TV;
        return code == KeyEvent.KEYCODE_SETTINGS || code == KeyEvent.KEYCODE_NOTIFICATION ? SETTINGS : code == KeyEvent.KEYCODE_TV || code == KeyEvent.KEYCODE_GUIDE || code == 4001 ? TV : NONE;
    }
    /** Buttons that must always keep their normal job. */
    static boolean basic(int k) {
        return k >= KeyEvent.KEYCODE_DPAD_UP && k <= KeyEvent.KEYCODE_DPAD_CENTER || k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9 || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER || k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_HOME || k == KeyEvent.KEYCODE_ESCAPE
            || k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_VOLUME_MUTE || k == KeyEvent.KEYCODE_MUTE || k == KeyEvent.KEYCODE_POWER || k == KeyEvent.KEYCODE_SLEEP || k == KeyEvent.KEYCODE_WAKEUP || k == KeyEvent.KEYCODE_TV_POWER || k == KeyEvent.KEYCODE_UNKNOWN;
    }
    static boolean on(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_accessibility_services"); if (s == null) return false;
        ComponentName me = new ComponentName(c, Buttons.class); for (String p : s.split(":")) if (me.equals(ComponentName.unflattenFromString(p))) return true; return false;
    }
    /** While Google's own home screen is on, it looks after these buttons. */
    static boolean google(Context c) { for (String p : GOOGLE) try { if (c.getPackageManager().getApplicationInfo(p, 0).enabled) return true; } catch (Exception ignored) { } return false; }
    static boolean act(Context c, int job) {
        if (job == SETTINGS) return start(c, new Intent(Settings.ACTION_SETTINGS));
        for (String p : new String[]{"com.tcl.tv", "com.mediatek.wwtv.tvcenter"}) if (start(c, Apps.open(c, p))) return true;
        return start(c, new Intent(Intent.ACTION_VIEW, android.media.tv.TvContract.Channels.CONTENT_URI));
    }
    private static boolean start(Context c, Intent i) { if (i == null) return false; try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true; } catch (RuntimeException e) { return false; } }

    private SharedPreferences own() { return getSharedPreferences("buttons", 0); }
    /** The home screen asks for the next button pressed, so an unusual remote can be taught. */
    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && i.hasExtra("learn")) { learn = i.getIntExtra("learn", NONE); reply = i.getParcelableExtra("reply"); until = SystemClock.elapsedRealtime() + 15000; }
        return START_NOT_STICKY;
    }
    @Override protected boolean onKeyEvent(KeyEvent e) {
        int k = e.getKeyCode(); if (basic(k) || e.isPrintingKey()) return false; boolean first = e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0; long now = SystemClock.elapsedRealtime();
        if (first && learn != NONE && now < until) {
            own().edit().putInt(learn == SETTINGS ? "settings" : "tv", k).apply(); note(k, "learned as " + learn); if (reply != null) reply.send(k, null); learn = NONE; reply = null; acted = now; return true;
        }
        int job = job(k, own().getInt("settings", -1), own().getInt("tv", -1)); boolean google = job != NONE && google(this);
        if (job == NONE || google) { if (first) note(k, google ? "left to Google" : "passed on"); return false; }
        if (first && now - acted > 700) { acted = now; note(k, (act(this, job) ? "opened " : "could not open ") + (job == SETTINGS ? "settings" : "live TV")); }
        return true;
    }
    private void note(int k, String what) { log.add(KeyEvent.keyCodeToString(k) + " " + what); while (log.size() > 12) log.removeFirst(); }
    @Override protected void dump(java.io.FileDescriptor f, java.io.PrintWriter w, String[] a) { w.println("google=" + google(this) + " taught settings=" + own().getInt("settings", -1) + " tv=" + own().getInt("tv", -1) + " recent=" + log); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
}
