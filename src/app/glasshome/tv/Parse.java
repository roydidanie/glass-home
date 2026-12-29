package app.glasshome.tv;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;
/** Reads the answers of the weather, news and sports services. No Android screens here, so it can be tested on a computer. */
final class Parse {
    static final class Match { String tag = "", home = "", away = "", score = "", clock = ""; boolean live; }
    static String sky(int c) {
        return c == 0 ? "Clear" : c == 1 ? "Mostly clear" : c == 2 ? "Partly cloudy" : c == 3 ? "Cloudy" : c <= 48 ? "Fog" : c <= 57 ? "Drizzle" : c <= 67 ? "Rain" : c <= 77 ? "Snow" : c <= 82 ? "Showers" : c <= 86 ? "Snow showers" : "Thunderstorm";
    }
    /** Returns {degrees, code}. */
    static int[] weather(String json) throws JSONException { JSONObject o = new JSONObject(json).getJSONObject("current"); return new int[]{(int) Math.round(o.getDouble("temperature_2m")), o.getInt("weather_code")}; }
    /** Each place is {label, latitude, longitude}. */
    static List<String[]> places(String json) throws JSONException {
        List<String[]> l = new ArrayList<String[]>(); JSONArray a = new JSONObject(json).optJSONArray("results");
        for (int i = 0; a != null && i < a.length(); i++) { JSONObject o = a.getJSONObject(i); String c = o.optString("country", ""), r = o.optString("admin1", "");
            l.add(new String[]{o.getString("name"), String.valueOf(o.getDouble("latitude")), String.valueOf(o.getDouble("longitude")), (r.length() > 0 && !r.equals(o.getString("name")) ? r + ", " : "") + c}); }
        return l;
    }
    private static final String[] SHORT = {"Tottenham Hotspur", "Tottenham", "Brighton and Hove Albion", "Brighton", "Manchester United", "Man United", "Manchester City", "Man City", "Wolverhampton Wanderers", "Wolves", "Newcastle United", "Newcastle", "Nottingham Forest", "Forest", "West Ham United", "West Ham", "Crystal Palace", "Palace", "Leeds United", "Leeds", "Paris Saint-Germain", "PSG", "Paris SG", "PSG", "Bayern Munich", "Bayern", "Borussia Dortmund", "Dortmund", "Borussia M\u00F6nchengladbach", "Gladbach", "Bayer Leverkusen", "Leverkusen", "Eintracht Frankfurt", "Frankfurt", "Athletic Bilbao", "Athletic", "Atl\u00E9tico Madrid", "Atl\u00E9tico", "Atletico Madrid", "Atl\u00E9tico", "Inter Milan", "Inter"};
    /** The short name people use, for the small score in the top bar. */
    static String brief(String t) { for (int i = 0; i < SHORT.length; i += 2) if (SHORT[i].equalsIgnoreCase(t)) return SHORT[i + 1]; return t; }
    static String phase(String s) { return s.equals("1H") ? "1st half" : s.equals("2H") ? "2nd half" : s.equals("HT") ? "Half-time" : s.equals("ET") ? "Extra time" : s.equals("P") ? "Penalties" : s; }
    static boolean over(String s) { String u = s.toUpperCase(Locale.US); return u.contains("FINISH") || u.equals("FT") || u.equals("AET") || u.equals("PEN") || u.equals("AOT") || u.equals("AP"); }
    static boolean waiting(String s) { String u = s.toUpperCase(Locale.US); return u.length() == 0 || u.equals("NS") || u.equals("TBD") || u.equals("NOT STARTED") || u.contains("POSTP") || u.equals("PST") || u.contains("CANC") || u.contains("ABAND"); }
    static long when(JSONObject o) {
        String t = text(o, "strTimestamp"); if (t.length() < 19) return 0;
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US); f.setTimeZone(TimeZone.getTimeZone("UTC"));
        try { return f.parse(t.substring(0, 19).replace(' ', 'T')).getTime(); } catch (java.text.ParseException e) { return 0; }
    }
    static String text(JSONObject o, String k) { return o.isNull(k) ? "" : o.optString(k, "").trim(); }
    static void matches(String json, long now, TimeZone zone, Map<String, Match> live, Map<String, Match> next, Map<String, Match> done) throws JSONException {
        JSONArray a = new JSONObject(json).optJSONArray("events");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i); Match m = new Match(); m.home = text(o, "strHomeTeam"); m.away = text(o, "strAwayTeam"); if (m.home.length() == 0 || m.away.length() == 0) continue;
            String st = text(o, "strStatus"), id = text(o, "idEvent"), hs = text(o, "intHomeScore"), as = text(o, "intAwayScore"); long at = when(o); boolean scored = hs.length() > 0 && as.length() > 0;
            SimpleDateFormat f = new SimpleDateFormat("EEE HH:mm", Locale.UK); f.setTimeZone(zone);
            if (over(st) && scored) { m.tag = "Result"; m.score = hs + " - " + as; f.applyPattern("EEE d MMM"); m.clock = at > 0 ? f.format(new Date(at)) : ""; done.put(id, m); }
            else if (!waiting(st) && !over(st) && scored && at > 0 && now >= at - 600000 && now - at < 4 * 3600000L) { m.live = true; m.tag = "Live"; m.score = hs + " - " + as; String p = text(o, "strProgress"); m.clock = p.length() > 0 ? p + (Character.isDigit(p.charAt(p.length() - 1)) ? "'" : "") : st; live.put(id, m); }
            else if (at > now && !st.toUpperCase(Locale.US).contains("POSTP") && !st.toUpperCase(Locale.US).contains("CANC")) { m.tag = "Next"; m.score = "v"; if (at - now > 6 * 86400000L) f.applyPattern("d MMM HH:mm"); m.clock = f.format(new Date(at)); next.put(id, m); }
        }
    }
}
