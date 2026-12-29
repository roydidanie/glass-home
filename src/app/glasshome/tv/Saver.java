package app.glasshome.tv;
import android.os.Handler;
import android.service.dreams.DreamService;
/** Screensaver version of the large clock. The person has to choose it in the TV's settings. */
public final class Saver extends DreamService {
    private final Handler h = new Handler(); private Views.Clock v;
    private final Runnable tick = new Runnable() { public void run() { v.invalidate(); h.postDelayed(this, 60000 - System.currentTimeMillis() % 60000 + 50); } };
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow(); setInteractive(false); setFullscreen(true); setScreenBright(false); U.init(this); Look k = new Look(this); v = new Views.Clock(this, Scene.make(this, Scene.pick(this, k))); v.d = new Data(k.all, new Runnable() { public void run() { } }); setContentView(v);
    }
    @Override public void onDreamingStarted() { super.onDreamingStarted(); tick.run(); }
    @Override public void onDreamingStopped() { h.removeCallbacks(tick); super.onDreamingStopped(); }
    @Override public void onDetachedFromWindow() { if (v != null && v.d != null) v.d.stop(); super.onDetachedFromWindow(); }
}
