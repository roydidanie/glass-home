package app.glasshome.tv;
import android.content.*;
import android.net.*;
import android.os.*;
import android.util.Xml;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import org.xmlpull.v1.XmlPullParser;
/** Fetches weather, headlines and matches while Home is on screen, and keeps the last good answer. */
final class Data {
    static final String[][] LEAGUES = {{"Premier League", "4328"}, {"Champions League", "4480"}, {"La Liga", "4335"}, {"Serie A", "4332"}, {"Bundesliga", "4331"}, {"NBA", "4387"}};
    static final String[][] TOPICS = {{"Africa", "news/world/africa"}, {"World", "news/world"}, {"Sport", "sport"}, {"Football", "sport/football"}, {"Technology", "news/technology"}, {"Business", "news/business"}};
    interface Done { void done(List<String[]> places, boolean failed); }
    final Handler ui = new Handler(Looper.getMainLooper()); private final ExecutorService work = Executors.newFixedThreadPool(3);
    private final SharedPreferences p; private final Runnable changed;
    int degrees, code; boolean hasWeather; final Map<String, String> status = new ConcurrentHashMap<String, String>(); List<String> news = new ArrayList<String>(); List<Parse.Match> matches = new ArrayList<Parse.Match>();
    private long nextWeather, nextNews, nextScores;
    Data(SharedPreferences shared, Runnable changed) {
        p = shared; this.changed = changed;
        if (p.contains("degrees")) { hasWeather = true; degrees = p.getInt("degrees", 0); code = p.getInt("code", 0); }
        for (String s : p.getString("headlines", "").split("\n")) if (s.length() > 0) news.add(s);
        while (news.size() > 6) news.remove(news.size() - 1);
    }
    private boolean old(String k) { return Math.abs(System.currentTimeMillis() - p.getLong(k, 0)) > 2 * 3600000L; }
    boolean oldWeather() { return old("weatherAt"); }
    boolean oldNews() { return old("newsAt"); }
    String city() { return p.getString("city", ""); }
    String topic() { return p.getString("topic", "World"); }
    String league() { return p.getString("league", "Premier League"); }
    void city(String[] c) { p.edit().putString("city", c[0]).putString("lat", c[1]).putString("lon", c[2]).remove("degrees").apply(); hasWeather = false; nextWeather = 0; }
    void topic(String t) { p.edit().putString("topic", t).remove("headlines").apply(); news = new ArrayList<String>(); nextNews = 0; }
    void league(String t) { p.edit().putString("league", t).apply(); matches = new ArrayList<Parse.Match>(); nextScores = 0; }
    void retry() { nextWeather = nextNews = nextScores = 0; }
    static String id(String[][] t, String name) { for (String[] r : t) if (r[0].equals(name)) return r[1]; return t[0][1]; }
    void tick(Look k) {
        final long now = SystemClock.elapsedRealtime(); final boolean w = k.on("Weather") && now >= nextWeather, n = k.on("News") && now >= nextNews, s = k.on("Scores") && now >= nextScores;
        final String topic = topic(), league = league();
        if (w) { nextWeather = now + 60000; job(new Runnable() { public void run() { weather(); } }); }
        if (n) { nextNews = now + 60000; job(new Runnable() { public void run() { news(topic); } }); }
        if (s) { nextScores = now + 120000; job(new Runnable() { public void run() { scores(league); } }); }
    }
    private void job(final Runnable r) { work.execute(new Runnable() { public void run() { r.run(); ui.post(changed); } }); }
    private void log(String what, Object e) { status.put(what, new Date() + " " + e); android.util.Log.i("GlassHome", what + ": " + e); }
    private void weather() {
        try {
            if (city().length() == 0) {
                String tz = TimeZone.getDefault().getID(); int cut = tz.lastIndexOf('/'); if (cut < 0 || tz.startsWith("Etc")) return;
                List<String[]> l = Parse.places(get(geo(tz.substring(cut + 1).replace('_', ' ')))); if (l.isEmpty()) return;
                p.edit().putString("city", l.get(0)[0]).putString("lat", l.get(0)[1]).putString("lon", l.get(0)[2]).apply();
            }
            final String at = p.getString("lat", "0") + p.getString("lon", "0");
            final int[] r = Parse.weather(get("https://api.open-meteo.com/v1/forecast?latitude=" + p.getString("lat", "0") + "&longitude=" + p.getString("lon", "0") + "&current=temperature_2m,weather_code"));
            ui.post(new Runnable() { public void run() { if (!at.equals(p.getString("lat", "0") + p.getString("lon", "0"))) return; degrees = r[0]; code = r[1]; hasWeather = true; nextWeather = SystemClock.elapsedRealtime() + 30 * 60000; p.edit().putInt("degrees", r[0]).putInt("code", r[1]).putLong("weatherAt", System.currentTimeMillis()).apply(); log("weather", "ok"); } });
        } catch (Exception e) { log("weather", e); }
    }
    private void news(final String topic) {
        try {
            XmlPullParser x = Xml.newPullParser(); x.setInput(new StringReader(get("https://feeds.bbci.co.uk/" + id(TOPICS, topic) + "/rss.xml"))); final List<String> l = new ArrayList<String>(); boolean item = false;
            for (int e = x.next(); e != XmlPullParser.END_DOCUMENT && l.size() < 6; e = x.next()) if (e == XmlPullParser.START_TAG) { if (x.getName().equals("item")) item = true; else if (item && x.getName().equals("title")) { String t = x.nextText().trim().replace('\n', ' '); if (t.length() > 0) l.add(t); item = false; } }
            if (l.isEmpty()) return;
            ui.post(new Runnable() { public void run() { if (!topic.equals(topic())) return; news = l; nextNews = SystemClock.elapsedRealtime() + 30 * 60000; StringBuilder b = new StringBuilder(); for (String s : l) b.append(s).append('\n'); p.edit().putString("headlines", b.toString()).putLong("newsAt", System.currentTimeMillis()).apply(); log("news", "ok " + l.size()); } });
        } catch (Exception e) { log("news", e); }
    }
    private void scores(final String league) {
        String base = "https://www.thesportsdb.com/api/v1/json/123/", id = id(LEAGUES, league); final Map<String, Parse.Match> live = new LinkedHashMap<String, Parse.Match>(), next = new LinkedHashMap<String, Parse.Match>(), done = new LinkedHashMap<String, Parse.Match>();
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US); f.setTimeZone(TimeZone.getTimeZone("UTC")); boolean any = false;
        for (String u : new String[]{base + "eventsday.php?d=" + f.format(new Date()) + "&l=" + id, base + "eventsnextleague.php?id=" + id, base + "eventspastleague.php?id=" + id})
            try { Parse.matches(get(u), System.currentTimeMillis(), TimeZone.getDefault(), live, next, done); any = true; } catch (Exception e) { log("scores", e); }
        if (!any) return; log("scores", "live " + live.size() + ", next " + next.size() + ", results " + done.size()); final List<Parse.Match> l = new ArrayList<Parse.Match>(live.values()); int n = 0; for (Parse.Match m : next.values()) if (n++ < 4) l.add(m); n = 0; for (Parse.Match m : done.values()) if (n++ < 3) l.add(m);
        ui.post(new Runnable() { public void run() { if (!league.equals(league())) return; matches = l; nextScores = SystemClock.elapsedRealtime() + (live.isEmpty() ? 15 : 2) * 60000; } });
    }
    static String geo(String q) throws UnsupportedEncodingException { return "https://geocoding-api.open-meteo.com/v1/search?count=6&language=en&format=json&name=" + URLEncoder.encode(q, "UTF-8"); }
    void places(final String q, final Done d) {
        work.execute(new Runnable() { public void run() { List<String[]> l = new ArrayList<String[]>(); boolean bad = false; try { l = Parse.places(get(geo(q))); } catch (Exception e) { bad = true; } final List<String[]> r = l; final boolean b = bad; ui.post(new Runnable() { public void run() { d.done(r, b); } }); } });
    }
    void stop() { work.shutdownNow(); }
    private static String get(String u) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(15000); c.setRequestProperty("User-Agent", "GlassHome/0.1 (Android TV)");
        try {
            if (c.getResponseCode() != 200) throw new IOException("answer " + c.getResponseCode()); InputStream in = c.getInputStream(); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > 2000000) throw new IOException("too large"); } return o.toString("UTF-8");
        } finally { c.disconnect(); }
    }
    /** 0 = no connection, 1 = connected without internet, 2 = online. */
    static int net(Context c) {
        ConnectivityManager m = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE); Network n = m.getActiveNetwork(); NetworkCapabilities k = n == null ? null : m.getNetworkCapabilities(n);
        return k == null ? 0 : k.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ? 2 : 1;
    }
}
