package il.smsai;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Telephony;
import android.service.notification.StatusBarNotification;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

class Prefs {
    static final String NL = "\n";

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("smsai", Context.MODE_PRIVATE); }
    static String get(Context c, String k, String d) { return sp(c).getString(k, d); }
    static void put(Context c, String k, String v) { sp(c).edit().putString(k, v).apply(); }
    static boolean flag(Context c, String k, boolean d) { return sp(c).getBoolean(k, d); }
    static void setFlag(Context c, String k, boolean v) { sp(c).edit().putBoolean(k, v).apply(); }

    static String norm(String s) {
        if (s == null) return "";
        String d = s.replaceAll("[^0-9]", "");
        if (d.startsWith("00972")) d = d.substring(2);
        if (d.startsWith("972")) d = "0" + d.substring(3);
        else if (d.length() == 9 && d.startsWith("5")) d = "0" + d;
        return d;
    }

    static List<String> numbers(Context c) {
        Set<String> out = new LinkedHashSet<>();
        for (String x : get(c, "numbers", "").split("[\\n,; ]+")) {
            String n = norm(x);
            if (n.length() >= 9) out.add(n);
        }
        return new ArrayList<>(out);
    }

    static void setNumbers(Context c, List<String> l) { put(c, "numbers", String.join(NL, l)); }

    static boolean allowed(Context c, String from) {
        if (flag(c, "all", false)) return true;
        String n = norm(from);
        return !n.isEmpty() && numbers(c).contains(n);
    }

    static boolean isAdmin(Context c, String from) {
        List<String> l = numbers(c);
        return !l.isEmpty() && l.get(0).equals(norm(from));
    }

    static String st(Context c, String from, String k, String d) { return get(c, "st_" + norm(from) + "_" + k, d); }
    static void setSt(Context c, String from, String k, String v) { put(c, "st_" + norm(from) + "_" + k, v); }

    static synchronized void log(Context c, String msg) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM HH:mm:ss", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("Asia/Jerusalem"));
        String s = f.format(new Date()) + "  " + msg + NL + get(c, "log", "");
        if (s.length() > 2500) s = s.substring(0, 2500);
        put(c, "log", s);
    }
}

class Models {
    static class M {
        int n;
        String name, provider, id;
        String[] al;
        M(int n, String name, String provider, String id, String... al) {
            this.n = n; this.name = name; this.provider = provider; this.id = id; this.al = al;
        }
    }

    static final String[] PROVIDERS = {"gemini", "anthropic", "openai", "openrouter", "groq", "cerebras", "mistral", "deepseek", "xai"};
    static final String[] PNAMES = {"Gemini (Google)", "Claude (Anthropic)", "OpenAI", "OpenRouter", "Groq", "Cerebras", "Mistral", "DeepSeek", "Grok (xAI)"};

    static final M[] ALL = {
        new M(1, "Claude Sonnet", "anthropic", "claude-sonnet-5-5", "sonnet", "סונט", "claude", "קלוד"),
        new M(2, "Claude Opus", "anthropic", "claude-opus-5-5", "opus", "אופוס"),
        new M(3, "Claude Haiku", "anthropic", "claude-haiku-5-5", "haiku", "האיקו"),
        new M(4, "GPT", "openai", "gpt-5", "gpt", "openai"),
        new M(5, "Gemini Pro", "gemini", "gemini-pro-latest", "pro", "פרו", "gemini", "גמיני"),
        new M(6, "Gemini Flash", "gemini", "gemini-flash-latest", "flash", "פלאש"),
        new M(7, "OpenRouter GPT-OSS", "openrouter", "openai/gpt-oss-120b:free", "gptoss"),
        new M(8, "OpenRouter Gemini", "openrouter", "google/gemini-2.5-flash", "orgemini"),
        new M(9, "Groq Llama", "groq", "llama-3.3-70b-versatile", "groq", "llama", "לאמה"),
        new M(10, "Cerebras", "cerebras", "gpt-oss-120b", "cerebras", "סרברס"),
        new M(11, "Mistral Large", "mistral", "mistral-large-latest", "mistral", "מיסטרל"),
        new M(12, "OpenRouter Llama", "openrouter", "meta-llama/llama-3.3-70b-instruct:free", "orllama"),
        new M(13, "DeepSeek", "deepseek", "deepseek-chat", "deepseek", "דיפסיק"),
        new M(14, "Grok", "xai", "grok-4", "grok", "גרוק", "xai")};

    static M byNum(int k) {
        for (M m : ALL) if (m.n == k) return m;
        return ALL[5];
    }

    static M find(String q) {
        String s = q.trim().toLowerCase();
        for (M m : ALL) {
            if (String.valueOf(m.n).equals(s)) return m;
            for (String a : m.al) if (a.toLowerCase().equals(s)) return m;
        }
        return null;
    }

    static String key(Context c, M m) { return Prefs.get(c, "key_" + m.provider, "").trim(); }
}

class Ai {
    static String endpoint(String p) {
        switch (p) {
            case "openai": return "https://api.openai.com/v1/chat/completions";
            case "openrouter": return "https://openrouter.ai/api/v1/chat/completions";
            case "groq": return "https://api.groq.com/openai/v1/chat/completions";
            case "cerebras": return "https://api.cerebras.ai/v1/chat/completions";
            case "mistral": return "https://api.mistral.ai/v1/chat/completions";
            case "deepseek": return "https://api.deepseek.com/chat/completions";
            default: return "https://api.x.ai/v1/chat/completions";
        }
    }

    static String post(String url, String body, String[][] headers) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(20000);
        h.setReadTimeout(90000);
        h.setRequestMethod("POST");
        h.setDoOutput(true);
        h.setRequestProperty("Content-Type", "application/json");
        for (String[] x : headers) h.setRequestProperty(x[0], x[1]);
        OutputStream os = h.getOutputStream();
        os.write(body.getBytes("UTF-8"));
        os.close();
        int code = h.getResponseCode();
        InputStream is = code >= 400 ? h.getErrorStream() : h.getInputStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            BufferedReader r = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String l;
            while ((l = r.readLine()) != null) sb.append(l);
            r.close();
        }
        if (code >= 400) {
            String e = sb.toString();
            throw new Exception("HTTP " + code + ": " + (e.length() > 200 ? e.substring(0, 200) : e));
        }
        return sb.toString();
    }

    static String ask(Context c, Models.M m, String system, String user) throws Exception {
        String key = Models.key(c, m);
        if (key.isEmpty()) throw new Exception("חסר מפתח ל-" + m.provider);
        if (m.provider.equals("gemini")) {
            JSONObject b = new JSONObject();
            b.put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", system))));
            b.put("contents", new JSONArray().put(new JSONObject().put("role", "user").put("parts", new JSONArray().put(new JSONObject().put("text", user)))));
            String r = post("https://generativelanguage.googleapis.com/v1beta/models/" + m.id + ":generateContent", b.toString(), new String[][]{{"x-goog-api-key", key}});
            JSONArray parts = new JSONObject(r).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) sb.append(parts.getJSONObject(i).optString("text", ""));
            return sb.toString().trim();
        }
        if (m.provider.equals("anthropic")) {
            JSONObject b = new JSONObject();
            b.put("model", m.id);
            b.put("max_tokens", 1024);
            b.put("system", system);
            b.put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", user)));
            String r = post("https://api.anthropic.com/v1/messages", b.toString(), new String[][]{{"x-api-key", key}, {"anthropic-version", "2023-06-01"}});
            JSONArray parts = new JSONObject(r).getJSONArray("content");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) sb.append(parts.getJSONObject(i).optString("text", ""));
            return sb.toString().trim();
        }
        JSONObject b = new JSONObject();
        b.put("model", m.id);
        JSONArray msgs = new JSONArray();
        msgs.put(new JSONObject().put("role", "system").put("content", system));
        msgs.put(new JSONObject().put("role", "user").put("content", user));
        b.put("messages", msgs);
        String r = post(endpoint(m.provider), b.toString(), new String[][]{{"Authorization", "Bearer " + key}});
        return new JSONObject(r).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content", "").trim();
    }
}

class Quiet {
    static class E { String num, body; long t; }
    static final List<E> recent = new ArrayList<>();

    static String last9(String n) {
        String d = n.replaceAll("[^0-9]", "");
        return d.length() > 9 ? d.substring(d.length() - 9) : d;
    }

    static void mark(Context c, String from, String body) {
        final E e = new E();
        e.num = Prefs.norm(from);
        e.body = body;
        e.t = System.currentTimeMillis();
        synchronized (recent) { recent.add(e); }
        final Context app = c.getApplicationContext();
        Handler h = new Handler(Looper.getMainLooper());
        long[] ds = {300, 1200, 3000, 7000, 15000};
        for (final long d : ds) {
            h.postDelayed(new Runnable() {
                public void run() {
                    sweep(app);
                    if (d >= 2500) tryDelete(app, e);
                }
            }, d);
        }
    }

    static void tryDelete(Context c, E e) {
        try {
            int n = c.getContentResolver().delete(Telephony.Sms.CONTENT_URI, "address LIKE ? AND body = ?", new String[]{"%" + last9(e.num), e.body});
            if (n > 0) Prefs.log(c, "נמחקה הודעה מ-" + e.num);
        } catch (Throwable x) { }
    }

    static String str(CharSequence s) { return s == null ? "" : s.toString(); }

    static boolean matches(Context c, StatusBarNotification sbn) {
        if (sbn.getPackageName().equals(c.getPackageName())) return false;
        Bundle x = sbn.getNotification().extras;
        if (x == null) return false;
        String title = str(x.getCharSequence("android.title"));
        String text = str(x.getCharSequence("android.text"));
        String big = str(x.getCharSequence("android.bigText"));
        long now = System.currentTimeMillis();
        synchronized (recent) {
            Iterator<E> it = recent.iterator();
            while (it.hasNext()) if (now - it.next().t > 120000) it.remove();
            for (E e : recent) {
                String p = e.body.length() > 25 ? e.body.substring(0, 25) : e.body;
                if (!p.isEmpty() && (text.contains(p) || big.contains(p) || title.contains(p))) return true;
                String td = title.replaceAll("[^0-9]", "");
                if (td.length() >= 9 && td.endsWith(last9(e.num))) return true;
            }
        }
        return false;
    }

    static void sweep(Context c) {
        Comp.NotificationService s = Comp.NotificationService.inst;
        if (s == null) return;
        try {
            for (StatusBarNotification sbn : s.getActiveNotifications()) {
                if (matches(c, sbn)) s.cancelNotification(sbn.getKey());
            }
        } catch (Throwable x) { }
    }

    static void check(Context c, StatusBarNotification sbn) {
        Comp.NotificationService s = Comp.NotificationService.inst;
        if (s == null) return;
        try { if (matches(c, sbn)) s.cancelNotification(sbn.getKey()); } catch (Throwable x) { }
    }
}
