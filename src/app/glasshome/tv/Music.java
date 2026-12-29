package app.glasshome.tv;
import android.content.*;
import android.graphics.Bitmap;
import android.media.*;
import android.media.session.*;
/** What is playing now. Needs the person's permission on the TV. */
final class Music {
    boolean allowed = true, playing; String title = "", artist = ""; Bitmap art; float part = -1; private MediaController ctl;
    private int turn; private MediaMetadata meta;
    /** Called once a second. Sessions and artwork are looked up only every third time. Returns true when something visible changed. */
    boolean read(Context c) {
        String before = allowed + title + '|' + artist + playing + Math.round(part * 200) + (ctl == null); Bitmap ob = art;
        if (turn++ % 3 == 0) try {
            MediaController pick = null;
            for (MediaController m : ((MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE)).getActiveSessions(new ComponentName(c, MusicAccess.class))) { PlaybackState s = m.getPlaybackState(); if (s == null) continue; if (pick == null) pick = m; if (s.getState() == PlaybackState.STATE_PLAYING) { pick = m; break; } }
            allowed = true; ctl = pick; meta = pick == null ? null : pick.getMetadata(); String t = meta == null ? "" : str(meta, MediaMetadata.METADATA_KEY_DISPLAY_TITLE, MediaMetadata.METADATA_KEY_TITLE);
            if (!t.equals(title) || art == null) { art = meta == null ? null : meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART); if (art == null && meta != null) art = meta.getBitmap(MediaMetadata.METADATA_KEY_ART); }
            title = t; artist = meta == null ? "" : str(meta, MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE); if (meta == null) ctl = null;
        } catch (SecurityException e) { allowed = false; ctl = null; meta = null; art = null; title = artist = ""; }
        PlaybackState s = ctl == null ? null : ctl.getPlaybackState(); part = -1; playing = s != null && s.getState() == PlaybackState.STATE_PLAYING; long t = meta == null ? 0 : meta.getLong(MediaMetadata.METADATA_KEY_DURATION);
        if (s != null && t > 0) { double at = s.getPosition(); if (playing && s.getLastPositionUpdateTime() > 0) at += (android.os.SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed(); part = (float) Math.max(0, Math.min(1, at / t)); }
        return ob != art || !before.equals(allowed + title + '|' + artist + playing + Math.round(part * 200) + (ctl == null));
    }
    boolean any() { return ctl != null; }
    void toggle() { if (ctl == null) return; if (playing) ctl.getTransportControls().pause(); else ctl.getTransportControls().play(); }
    private static String str(MediaMetadata d, String a, String b) { String s = d.getString(a); if (s == null || s.length() == 0) s = d.getString(b); return s == null ? "" : s; }
}
