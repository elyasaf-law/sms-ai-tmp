package il.smsai;

import android.content.Context;
import android.os.Build;
import android.provider.Telephony;
import android.telephony.SmsManager;
import java.util.ArrayList;
import java.util.List;

class Engine {
    static final String NL = Prefs.NL;

    static final String[][] AL = {
        {"gemini", "gemini", "גמיני", "google"},
        {"anthropic", "anthropic", "claude", "קלוד"},
        {"openai", "openai", "gpt"},
        {"openrouter", "openrouter"},
        {"groq", "groq"},
        {"cerebras", "cerebras", "סרברס"},
        {"mistral", "mistral", "מיסטרל"},
        {"deepseek", "deepseek", "דיפסיק"},
        {"xai", "xai", "grok", "גרוק"}};

    static boolean isDefault(Context c) {
        try { return c.getPackageName().equals(Telephony.Sms.getDefaultSmsPackage(c)); }
        catch (Exception e) { return false; }
    }

    static void sendSms(Context c, String to, String msg) {
        SmsManager sm = Build.VERSION.SDK_INT >= 31 ? c.getSystemService(SmsManager.class) : SmsManager.getDefault();
        ArrayList<String> parts = sm.divideMessage(msg);
        sm.sendMultipartTextMessage(to, null, parts, null, null);
    }

    static String welcome(Context c, String n) {
        if (Prefs.isAdmin(c, n)) return "ברוך הבא ל-SMS AI! אתה המנהל של המערכת. הנה כל הפקודות:" + NL + NL + help(c, n);
        String p = Prefs.get(c, "prefix", "").trim();
        return "נוספת למערכת SMS AI. שלח למספר הזה כל שאלה ותקבל תשובה ב-SMS." + NL
            + (p.isEmpty() ? "" : "התחל כל הודעה ב: " + p + NL)
            + "שלח הוראות לרשימת הפקודות.";
    }

    static void welcomeNew(final Context c) {
        new Thread(new Runnable() {
            public void run() {
                List<String> done = new ArrayList<>();
                for (String x : Prefs.get(c, "welcomed", "").split(NL)) if (!x.trim().isEmpty()) done.add(x.trim());
                for (String n : Prefs.numbers(c)) {
                    if (done.contains(n)) continue;
                    try {
                        sendSms(c, n, welcome(c, n));
                        done.add(n);
                        Prefs.put(c, "welcomed", String.join(NL, done));
                        Prefs.log(c, "נשלחה הודעת הצטרפות ל-" + n);
                    } catch (Throwable e) {
                        Prefs.log(c, "הודעת הצטרפות לא נשלחה: " + e.getMessage());
                        break;
                    }
                }
            }
        }).start();
    }

    static String provider(String q) {
        String s = q.trim().toLowerCase();
        for (String[] a : AL) for (int i = 1; i < a.length; i++) if (a[i].equals(s)) return a[0];
        return null;
    }

    static Boolean yn(String a) {
        String s = a.trim().toLowerCase();
        if (s.equals("כן") || s.equals("on") || s.equals("פעיל") || s.equals("הפעל") || s.equals("1")) return Boolean.TRUE;
        if (s.equals("לא") || s.equals("off") || s.equals("כבוי") || s.equals("כבה") || s.equals("0")) return Boolean.FALSE;
        return null;
    }

    static Models.M cur(Context c, String from) {
        String n = Prefs.st(c, from, "model", Prefs.get(c, "model", "6"));
        int k = 6;
        try { k = Integer.parseInt(n.trim()); } catch (Exception e) { }
        return Models.byNum(k);
    }

    static String help(Context c, String from) {
        String p = Prefs.get(c, "prefix", "").trim();
        String h = "פקודות (שלח כהודעה רגילה):" + NL
            + "הוראות - הרשימה הזו" + NL
            + "מודלים - רשימת המודלים והמספרים שלהם" + NL
            + "מודל 6 או מודל פלאש - מחליף מודל AI רק עבורך (6 = מהיר, 1 = Claude Sonnet, 5 = Gemini Pro)" + NL
            + "מודל - מראה את המודל הנוכחי שלך" + NL
            + "רמה 1 - תשובה קצרה מאוד, רמה 2 - רגילה, רמה 3 - מפורטת" + NL
            + "גמרא - מדליק/מכבה מצב גמרא (הסבר עם רשי, תוספות ומקורות). אפשר גם: גמרא כבוי" + NL
            + "מסלול תחבורה ציבורית (בלי AI): שלח בשורות נפרדות: אני יוצא מ... / רוצה להגיע ל... ואפשר להוסיף: יוצא בשעה 18:30 או רוצה להגיע בשעה 18:30" + NL
            + (p.isEmpty() ? "" : "התחילית חובה בכל הודעה: " + p + NL)
            + "כל טקסט אחר - נשלח ל-AI והתשובה חוזרת ב-SMS";
        if (Prefs.isAdmin(c, from)) {
            h += NL + NL + "פקודות מנהל (משפיעות גם על האפליקציה):" + NL
                + "הוסף 05XXXXXXXX / הסר 05XXXXXXXX - מספר מורשה (מוסיף שולח למספר הודעת הצטרפות)" + NL
                + "מורשים - רשימת המספרים" + NL
                + "מפתח gemini ABC - שומר מפתח (ספקים: gemini claude openai openrouter groq cerebras mistral deepseek xai)" + NL
                + "תחילית . - קביעת תחילית; תחילית כבוי - ביטול" + NL
                + "מודל כללי 6 - מודל ברירת מחדל לכולם" + NL
                + "השב לכולם כן/לא - לענות גם למי שלא ברשימה" + NL
                + "שקט כן/לא - הסתרת התראות ומחיקת הודעות עם תחילית (דורש תחילית)" + NL
                + "מגבלה 40 - מקסימום שאלות ל-AI בשעה לכל מספר (0 = ללא הגבלה)" + NL
                + "סטטוס - סיכום ההגדרות";
        }
        return h;
    }

    static String models() {
        StringBuilder sb = new StringBuilder("מודלים:");
        for (Models.M m : Models.ALL) sb.append(NL).append(m.n).append(" ").append(m.name).append(" (").append(m.al[0]).append(")");
        return sb.toString();
    }

    static String admin(Context c, String t) {
        if (t.startsWith("מפתח ")) {
            String[] p = t.split(" ", 3);
            if (p.length < 3) return "שימוש: מפתח gemini <המפתח>";
            String pr = provider(p[1]);
            if (pr == null) return "ספק לא מוכר. אפשרויות: gemini claude openai openrouter groq cerebras mistral deepseek xai";
            Prefs.put(c, "key_" + pr, p[2].trim());
            return "המפתח של " + pr + " נשמר";
        }
        if (t.equals("תחילית") || t.startsWith("תחילית ")) {
            String a = t.substring("תחילית".length()).trim();
            if (a.equals("כבוי") || a.equals("ללא") || a.equals("off")) a = "";
            Prefs.put(c, "prefix", a);
            if (a.isEmpty()) Prefs.setFlag(c, "quiet", false);
            return a.isEmpty() ? "תחילית בוטלה (מצב שקט כבוי)" : "תחילית: " + a;
        }
        if (t.startsWith("מודל כללי ")) {
            Models.M m = Models.find(t.substring("מודל כללי ".length()));
            if (m == null) return "לא מצאתי מודל. שלח: מודלים";
            Prefs.put(c, "model", String.valueOf(m.n));
            return "מודל ברירת מחדל: " + m.name;
        }
        if (t.startsWith("מגבלה ")) {
            try {
                int v = Integer.parseInt(t.substring("מגבלה ".length()).trim());
                if (v < 0) v = 0;
                Prefs.put(c, "limit", String.valueOf(v));
                return v == 0 ? "ללא הגבלה" : "מגבלה: " + v + " שאלות לשעה לכל מספר";
            } catch (Exception e) {
                return "שימוש: מגבלה 40";
            }
        }
        if (t.startsWith("השב לכולם")) {
            Boolean b = yn(t.substring("השב לכולם".length()));
            if (b == null) return "שלח: השב לכולם כן/לא";
            Prefs.setFlag(c, "all", b.booleanValue());
            return b.booleanValue() ? "אענה לכל מי ששולח" : "אענה רק למורשים";
        }
        if (t.equals("שקט") || t.startsWith("שקט ")) {
            Boolean b = yn(t.substring(3));
            if (b == null) return "שלח: שקט כן/לא";
            if (b.booleanValue() && Prefs.get(c, "prefix", "").trim().isEmpty()) return "מצב שקט דורש תחילית. שלח קודם: תחילית .";
            Prefs.setFlag(c, "quiet", b.booleanValue());
            return b.booleanValue() ? "מצב שקט פעיל להודעות עם תחילית" : "מצב שקט כבוי";
        }
        if (t.equals("מורשים")) {
            List<String> l = Prefs.numbers(c);
            return l.isEmpty() ? "אין מורשים" : "מורשים (הראשון מנהל):" + NL + String.join(NL, l);
        }
        if (t.equals("סטטוס")) {
            StringBuilder ks = new StringBuilder();
            for (String p : Models.PROVIDERS) if (!Prefs.get(c, "key_" + p, "").trim().isEmpty()) ks.append(p).append(" ");
            String pre = Prefs.get(c, "prefix", "").trim();
            return "סטטוס:" + NL
                + "מענה: " + (Prefs.flag(c, "enabled", true) ? "פעיל" : "כבוי") + NL
                + "תחילית: " + (pre.isEmpty() ? "אין" : pre) + NL
                + "מודל כללי: " + Models.byNum(parseInt(Prefs.get(c, "model", "6"), 6)).name + NL
                + "מורשים: " + Prefs.numbers(c).size() + NL
                + "מגבלה לשעה: " + Prefs.get(c, "limit", "40") + NL
                + "שקט: " + (Prefs.flag(c, "quiet", false) ? "כן" : "לא") + NL
                + "השב לכולם: " + (Prefs.flag(c, "all", false) ? "כן" : "לא") + NL
                + "מפתחות: " + (ks.length() == 0 ? "אין" : ks.toString().trim());
        }
        return null;
    }

    static int parseInt(String s, int d) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return d; }
    }

    static boolean overLimit(Context c, String from) {
        int limit = parseInt(Prefs.get(c, "limit", "40"), 40);
        if (limit <= 0) return false;
        String k = "rl_" + Prefs.norm(from);
        long hr = System.currentTimeMillis() / 3600000L;
        String[] p = Prefs.get(c, k, "").split(":");
        long h0 = -1;
        int cnt = 0;
        if (p.length == 2) {
            try { h0 = Long.parseLong(p[0]); cnt = Integer.parseInt(p[1]); } catch (Exception e) { }
        }
        if (h0 != hr) cnt = 0;
        if (cnt >= limit) return true;
        Prefs.put(c, k, hr + ":" + (cnt + 1));
        return false;
    }

    static String handle(Context c, String from, String raw) {
        if (raw == null || !Prefs.allowed(c, from)) return null;
        String t = raw.trim();
        String pre = Prefs.get(c, "prefix", "").trim();
        if (!pre.isEmpty()) {
            if (!t.startsWith(pre)) return null;
            t = t.substring(pre.length()).trim();
        }
        if (t.isEmpty()) return null;
        if (Prefs.isAdmin(c, from)) {
            String ar = admin(c, t);
            if (ar != null) return ar;
        }
        String low = t.toLowerCase();
        if (low.equals("הוראות") || low.equals("פקודות") || low.equals("עזרה") || low.equals("help")) return help(c, from);
        if (low.equals("מודלים")) return models();
        if (low.equals("מודל") || low.startsWith("מודל ")) {
            String a = t.substring(4).trim();
            if (a.isEmpty()) return "מודל נוכחי: " + cur(c, from).name;
            Models.M m = Models.find(a);
            if (m == null) return "לא מצאתי מודל. שלח: מודלים";
            Prefs.setSt(c, from, "model", String.valueOf(m.n));
            return "עברתי ל-" + m.name;
        }
        if (low.equals("רמה") || low.startsWith("רמה ")) {
            String a = t.substring(3).trim();
            if (!a.equals("1") && !a.equals("2") && !a.equals("3")) return "שלח: רמה 1 (קצר), 2 (רגיל) או 3 (מפורט)";
            Prefs.setSt(c, from, "level", a);
            return "רמה " + a;
        }
        if (low.startsWith("גמרא")) {
            String a = t.substring(4).trim().toLowerCase();
            boolean was = Prefs.st(c, from, "gemara", "0").equals("1");
            boolean on = a.isEmpty() ? !was : !(a.equals("כבוי") || a.equals("off"));
            Prefs.setSt(c, from, "gemara", on ? "1" : "0");
            return on ? "מצב גמרא פעיל" : "מצב גמרא כבוי";
        }
        if (low.startsWith("הוסף ") || low.startsWith("הסר ")) {
            if (!Prefs.isAdmin(c, from)) return "פקודה למנהל בלבד";
            boolean add = low.startsWith("הוסף");
            String n = Prefs.norm(t.substring(4));
            if (n.length() < 9) return "מספר לא תקין";
            List<String> l = Prefs.numbers(c);
            if (add) { if (!l.contains(n)) l.add(n); }
            else if (l.indexOf(n) > 0) l.remove(n);
            else return "לא ניתן להסיר";
            Prefs.setNumbers(c, l);
            if (add) { welcomeNew(c); return "נוסף " + n + " ונשלחה אליו הודעה"; }
            return "הוסר " + n;
        }
        String tr = Transit.handle(t);
        if (tr != null) return tr;
        if (overLimit(c, from)) return "הגעת למגבלת השאלות לשעה. נסה שוב מאוחר יותר";
        String lv = Prefs.st(c, from, "level", "2");
        String sys = "אתה עוזר שעונה בעברית בהודעת SMS. ";
        if (lv.equals("1")) sys += "ענה בקצרה מאוד, עד שני משפטים. ";
        else if (lv.equals("3")) sys += "ענה בהרחבה ובפירוט, עד כשמונה שורות. ";
        else sys += "ענה בקצרה ובבהירות. ";
        if (Prefs.st(c, from, "gemara", "0").equals("1"))
            sys += "אתה תלמיד חכם בקי בשס ובפוסקים. ענה על שאלות בגמרא והלכה, הסבר את הסוגיה ואת דברי רשי ותוספות והראשונים, וציין מקורות (מסכת ודף). ";
        sys += "בלי עיצוב מיוחד ובלי כוכביות.";
        try {
            String r = Ai.ask(c, cur(c, from), sys, t);
            if (r.isEmpty()) return "אין תשובה";
            if (r.length() > 1400) r = r.substring(0, 1400);
            return r;
        } catch (Exception e) {
            String m = String.valueOf(e.getMessage());
            return "שגיאה: " + (m.length() > 200 ? m.substring(0, 200) : m);
        }
    }
}
