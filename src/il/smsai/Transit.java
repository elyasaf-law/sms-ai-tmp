package il.smsai;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

class Transit {
    static final ZoneId Z = ZoneId.of("Asia/Jerusalem");
    static final String BASE = "https://api.transitous.org/api/";
    static final String NL = "\n";

    static String get(String u) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(u).openConnection();
        h.setConnectTimeout(20000);
        h.setReadTimeout(40000);
        h.setRequestProperty("User-Agent", "SMS-AI/1.0");
        BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String l;
        while ((l = r.readLine()) != null) sb.append(l);
        r.close();
        return sb.toString();
    }

    static String enc(String s) throws Exception { return URLEncoder.encode(s, "UTF-8"); }

    static String clean(String s) {
        s = s.trim();
        while (s.startsWith("-") || s.startsWith("\u05be")) s = s.substring(1).trim();
        while (s.endsWith(".") || s.endsWith(",")) s = s.substring(0, s.length() - 1).trim();
        return s;
    }

    static double[] geo(String q) throws Exception {
        JSONArray a = new JSONArray(get(BASE + "v1/geocode?text=" + enc(q) + "&language=he&place=31.8,35.0"));
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            if ("IL".equals(o.optString("country"))) return new double[]{o.getDouble("lat"), o.getDouble("lon")};
        }
        return null;
    }

    static String hm(String iso) {
        return OffsetDateTime.parse(iso).atZoneSameInstant(Z).toLocalTime().toString().substring(0, 5);
    }

    static String mode(String m) {
        if (m.equals("BUS")) return "אוטובוס";
        if (m.contains("RAIL")) return "רכבת";
        if (m.equals("SUBWAY")) return "רכבת תחתית";
        if (m.equals("TRAM")) return "רכבת קלה";
        if (m.equals("FERRY")) return "מעבורת";
        return m.toLowerCase();
    }

    static boolean is(String t) { return t.contains("יוצא מ") && t.contains("להגיע ל"); }

    static String handle(String t) {
        if (!is(t)) return null;
        try {
            String s = t.replace("אני יוצא", "יוצא").replace("יוצא", NL + "יוצא").replace("רוצה להגיע", NL + "רוצה להגיע");
            String from = null, to = null;
            int dh = -1, dm = 0, ah = -1, am = 0;
            Pattern tp = Pattern.compile("(יוצא|להגיע)\\s+בשעה\\s+(\\d{1,2})[:.](\\d{2})");
            for (String line : s.split(NL)) {
                line = line.trim();
                if (line.isEmpty()) continue;
                Matcher m = tp.matcher(line);
                if (m.find()) {
                    int h = Integer.parseInt(m.group(2)), mi = Integer.parseInt(m.group(3));
                    if (m.group(1).equals("יוצא")) { dh = h; dm = mi; } else { ah = h; am = mi; }
                    continue;
                }
                if (line.startsWith("יוצא מ")) from = clean(line.substring("יוצא מ".length()));
                else if (line.startsWith("רוצה להגיע ל")) to = clean(line.substring("רוצה להגיע ל".length()));
            }
            if (from == null || to == null || from.isEmpty() || to.isEmpty()) return null;
            double[] a = geo(from);
            if (a == null) return "לא מצאתי את המקום: " + from;
            double[] b = geo(to);
            if (b == null) return "לא מצאתי את המקום: " + to;
            ZonedDateTime now = ZonedDateTime.now(Z);
            ZonedDateTime when = now;
            boolean arrive = false;
            int hh = dh >= 0 ? dh : ah, mm = dh >= 0 ? dm : am;
            if (hh >= 0) {
                arrive = dh < 0;
                when = now.withHour(hh).withMinute(mm).withSecond(0).withNano(0);
                if (when.isBefore(now.minusMinutes(5))) when = when.plusDays(1);
            }
            String u = BASE + "v5/plan?fromPlace=" + a[0] + "," + a[1] + "&toPlace=" + b[0] + "," + b[1]
                + "&time=" + enc(when.toInstant().toString()) + "&arriveBy=" + arrive + "&numItineraries=4&language=he";
            JSONObject j = new JSONObject(get(u));
            JSONArray its = j.optJSONArray("itineraries");
            if (its == null || its.length() == 0) return "לא נמצא מסלול בתחבורה ציבורית";
            String when0 = hh < 0 ? "" : (arrive ? " (הגעה עד " : " (יציאה מ-") + String.format("%02d:%02d", hh, mm) + ")";
            StringBuilder sb = new StringBuilder("מסלולים מ" + from + " ל" + to + when0 + ":");
            for (int i = 0; i < its.length(); i++) {
                JSONObject it = its.getJSONObject(i);
                sb.append(NL).append(NL).append(i + 1).append(") ").append(hm(it.getString("startTime"))).append(" עד ").append(hm(it.getString("endTime")))
                    .append(", ").append(it.optInt("duration") / 60).append(" דקות, ").append(it.optInt("transfers")).append(" החלפות");
                JSONArray lg = it.getJSONArray("legs");
                for (int k = 0; k < lg.length(); k++) {
                    JSONObject l = lg.getJSONObject(k);
                    String md = l.optString("mode");
                    if (md.equals("WALK")) continue;
                    String r = l.optString("routeShortName", "");
                    if (r.isEmpty()) r = l.optString("headsign", "");
                    sb.append(NL).append(mode(md)).append(r.isEmpty() ? "" : " " + r).append(": ")
                        .append(hm(l.getString("startTime"))).append(" ").append(l.getJSONObject("from").optString("name"))
                        .append(" > ").append(hm(l.getString("endTime"))).append(" ").append(l.getJSONObject("to").optString("name"));
                }
            }
            String out = sb.toString();
            return out.length() > 1300 ? out.substring(0, 1300) : out;
        } catch (Exception e) {
            return "שגיאה בחיפוש מסלול: " + e.getMessage();
        }
    }
}
