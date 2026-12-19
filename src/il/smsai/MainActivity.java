package il.smsai;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.provider.Telephony;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

public class MainActivity extends Activity {
    static final String NL = Prefs.NL;
    static final int BG = Color.parseColor("#0B1020");
    static final int CARD = Color.parseColor("#151B2E");
    static final int EDGE = Color.parseColor("#263150");
    static final int TXT = Color.parseColor("#F1F5F9");
    static final int MUTED = Color.parseColor("#A8B3CF");
    static final int ACC = Color.parseColor("#2DD4BF");
    static final int ACC2 = Color.parseColor("#6366F1");
    static final int OK = Color.parseColor("#4ADE80");
    static final int BAD = Color.parseColor("#F87171");
    static final int FIELD = Color.parseColor("#0E1426");

    static final String[] URLS = {
        "https://aistudio.google.com/apikey", "https://console.anthropic.com/settings/keys",
        "https://platform.openai.com/api-keys", "https://openrouter.ai/keys", "https://console.groq.com/keys",
        "https://cloud.cerebras.ai", "https://console.mistral.ai/api-keys",
        "https://platform.deepseek.com/api_keys", "https://console.x.ai"};
    static final boolean[] FREE = {true, false, false, true, true, true, false, false, false};
    static final String[] PERMS = {Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE};
    static final String[][] CMDS = {
        {"הוראות", "כל הפקודות. עובד לכולם."},
        {"מודלים", "רשימת המודלים ומספריהם. עובד לכולם."},
        {"מודל 6", "מחליף מודל רק עבור המספר ששלח. לא משפיע על אחרים."},
        {"מודל", "איזה מודל פעיל עבורך."},
        {"רמה 1", "תשובה קצרה מאוד. רמה 2 רגילה, רמה 3 מפורטת. אישי לכל מספר."},
        {"גמרא", "מדליק או מכבה מצב גמרא. אישי לכל מספר."},
        {"אני יוצא מתל אביב\nרוצה להגיע לירושלים", "מסלולי תחבורה ציבורית בלי AI. אפשר להוסיף שורה: יוצא בשעה 18:30 או רוצה להגיע בשעה 18:30."},
        {"הוסף 0501234567", "מנהל בלבד: הוספת מספר, והוא מקבל הודעת הצטרפות."},
        {"הסר 0501234567", "מנהל בלבד: הסרת מספר."},
        {"מורשים", "מנהל בלבד: רשימת המספרים."},
        {"מפתח gemini המפתח", "מנהל בלבד: שמירת מפתח AI."},
        {"תחילית .", "מנהל בלבד: קביעת תחילית. תחילית כבוי לביטול."},
        {"מודל כללי 6", "מנהל בלבד: מודל ברירת מחדל לכולם."},
        {"השב לכולם כן", "מנהל בלבד: לענות גם למי שלא ברשימה (לא = ביטול)."},
        {"שקט כן", "מנהל בלבד: מצב שקט (לא = ביטול)."},
        {"מגבלה 40", "מנהל בלבד: מקסימום שאלות לשעה לכל מספר."},
        {"סטטוס", "מנהל בלבד: סיכום ההגדרות."}};

    static final String HELP_SWITCH = "כשהמתג כבוי האפליקציה לא עונה לאף הודעה. כשהוא דולק היא עונה להודעות ממספרים מורשים (שמתחילות בתחילית אם הוגדרה).";
    static final String HELP_NUMBERS = "מי מורשה לשאול את ה-AI. מספר אחד בכל שורה. המספר הראשון הוא המנהל ורק הוא יכול לשנות הגדרות ב-SMS." + NL + NL + "כשמוסיפים מספר חדש ושומרים, הוא מקבל הודעה אוטומטית שהוא נוסף עם הוראות. המנהל מקבל את כל הפקודות." + NL + NL + "הודעה ממספר שלא ברשימה מתעלמת לחלוטין.";
    static final String HELP_ALL = "במקום לענות רק לרשימה, עונה לכל מי ששולח. יקר ומסוכן כי כל תשובה עולה כסף. לא מומלץ.";
    static final String HELP_LIMIT = "כמה שאלות מותר לכל מספר בשעה. 0 = בלי הגבלה. מגן מעלות גבוהה.";
    static final String HELP_PREFIX = "תו או מילה שחייבים להופיע בתחילת ההודעה כדי שהיא תיענה, למשל נקודה (.)." + NL + NL + "הודעה בלי התחילית לא נענית, וגם לא מושתקת ולא נמחקת, אז אפשר לשוחח רגיל עם אותו מספר." + NL + NL + "התחילית חובה אם רוצים מצב שקט.";
    static final String HELP_QUIET = "מסתיר את ההתראה ומנסה למחוק הודעה שמגיעה ממספר רשום וגם מתחילה בתחילית. הודעה בלי תחילית נשארת רגילה לגמרי." + NL + NL + "חובה להגדיר תחילית." + NL + "חובה לאשר 'גישה להתראות' (בלשונית הבית)." + NL + NL + "מחיקה אמיתית אפשרית רק אם האפליקציה היא אפליקציית ה-SMS הראשית של הטלפון. בלי זה אנדרואיד חוסם מחיקה, וההודעה תישאר בתיבה אבל בלי התראה.";
    static final String HELP_KEYS = "כל ספק AI דורש מפתח אישי. מספיק מפתח אחד (מומלץ Gemini, חינמי). לחצו 'הנפק מפתח' כדי לפתוח את האתר, התחברו, צרו מפתח, העתיקו והדביקו כאן. המפתח נשמר רק בטלפון הזה.";
    static final String HELP_MODEL = "המודל שיענה כשלא נבחר אחר. כל מספר יכול לבחור מודל משלו בהודעה 'מודל 5', וזה משפיע רק עליו. חייב להיות מפתח לספק של המודל.";
    static final String HELP_CMDS = "לחצו על פקודה כדי להעתיק, ואז שלחו אותה כהודעה לטלפון. פקודות מנהל עובדות רק מהמספר הראשון, השאר עובדות לכל המורשים.";
    static final String HELP_LOG = "הפעולות האחרונות: הודעות שהתקבלו, תשובות ושגיאות. כאן מגלים מה הבעיה אם אין מענה.";

    EditText numbers, prefix, limit;
    EditText[] keys = new EditText[Models.PROVIDERS.length];
    CheckBox all, quiet, showKeys;
    Spinner model;
    Switch sw;
    TextView log, count, stateTxt;
    TextView[] st = new TextView[6];
    LinearLayout[] pages = new LinearLayout[4];
    ScrollView[] scrolls = new ScrollView[4];
    TextView[] tabs = new TextView[4];
    LinearLayout cur;
    boolean ready = false;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    GradientDrawable box(int fill, int stroke, int r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(r));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    GradientDrawable grad(int a, int b, int r) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{a, b});
        g.setCornerRadius(dp(r));
        return g;
    }

    TextView tv(String t, int sp, boolean bold, int color) {
        TextView x = new TextView(this);
        x.setText(t);
        x.setTextSize(sp);
        x.setTextColor(color);
        if (bold) x.setTypeface(null, Typeface.BOLD);
        return x;
    }

    void info(String title, String msg) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("הבנתי", null).show();
    }

    TextView helpBtn(final String title, final String msg) {
        TextView b = tv("?", 18, true, ACC);
        b.setGravity(Gravity.CENTER);
        b.setBackground(box(Color.TRANSPARENT, ACC, 24));
        b.setContentDescription("הסבר: " + title);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(40), dp(40));
        p.setMargins(dp(8), 0, 0, 0);
        b.setLayoutParams(p);
        b.setOnClickListener(v -> info(title, msg));
        return b;
    }

    LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    LinearLayout card(String title, String sub, String msg) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(box(CARD, EDGE, 20));
        l.setPadding(dp(18), dp(16), dp(18), dp(18));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(14), dp(14), dp(14), 0);
        cur.addView(l, p);
        LinearLayout r = row();
        r.addView(tv(title, 21, true, TXT), new LinearLayout.LayoutParams(0, -2, 1f));
        if (msg != null) r.addView(helpBtn(title, msg));
        l.addView(r);
        if (sub != null) {
            TextView s = tv(sub, 15, false, MUTED);
            s.setPadding(0, dp(6), 0, dp(2));
            l.addView(s);
        }
        return l;
    }

    void label(LinearLayout parent, String t, String msg) {
        LinearLayout r = row();
        r.setPadding(0, dp(14), 0, dp(2));
        r.addView(tv(t, 17, true, TXT), new LinearLayout.LayoutParams(0, -2, 1f));
        if (msg != null) r.addView(helpBtn(t, msg));
        parent.addView(r);
    }

    void note(LinearLayout parent, String t) {
        TextView x = tv(t, 15, false, MUTED);
        x.setPadding(0, dp(6), 0, dp(4));
        parent.addView(x);
    }

    EditText field(LinearLayout parent, String hint, boolean multi) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(Color.parseColor("#6B7693"));
        e.setTextSize(17);
        e.setTextColor(TXT);
        e.setMinHeight(dp(52));
        e.setBackground(box(FIELD, EDGE, 14));
        e.setPadding(dp(14), dp(10), dp(14), dp(10));
        if (multi) { e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE); e.setMinLines(3); e.setGravity(Gravity.TOP | Gravity.START); }
        else { e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); e.setSingleLine(true); }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(2));
        parent.addView(e, p);
        return e;
    }

    Button btn(LinearLayout parent, String t, boolean solid, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(solid ? Color.parseColor("#06201C") : ACC);
        b.setBackground(solid ? grad(ACC, Color.parseColor("#5EEAD4"), 26) : box(Color.TRANSPARENT, ACC, 26));
        b.setStateListAnimator(null);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(54));
        p.setMargins(0, dp(10), 0, 0);
        parent.addView(b, p);
        return b;
    }

    CheckBox check(LinearLayout parent, String t, String msg) {
        LinearLayout r = row();
        r.setPadding(0, dp(10), 0, 0);
        CheckBox c = new CheckBox(this);
        c.setText(t);
        c.setTextSize(17);
        c.setTextColor(TXT);
        c.setMinHeight(dp(48));
        c.setButtonTintList(ColorStateList.valueOf(ACC));
        r.addView(c, new LinearLayout.LayoutParams(0, -2, 1f));
        if (msg != null) r.addView(helpBtn(t, msg));
        parent.addView(r);
        return c;
    }

    TextView status(LinearLayout parent, String btnText, final Runnable action, String title, String msg) {
        LinearLayout r = row();
        r.setPadding(0, dp(10), 0, 0);
        TextView t = tv("", 17, true, TXT);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView b = tv(btnText, 15, true, Color.parseColor("#06201C"));
        b.setGravity(Gravity.CENTER);
        b.setBackground(grad(ACC, Color.parseColor("#5EEAD4"), 20));
        b.setPadding(dp(16), 0, dp(16), 0);
        b.setOnClickListener(v -> action.run());
        r.addView(b, new LinearLayout.LayoutParams(-2, dp(40)));
        r.addView(helpBtn(title, msg));
        parent.addView(r);
        return t;
    }

    void open(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { Toast.makeText(this, url, Toast.LENGTH_LONG).show(); }
    }

    void copy(String s) {
        ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("cmd", s));
        Toast.makeText(this, "הועתק", Toast.LENGTH_SHORT).show();
    }

    boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }
    boolean permsOk() { return has(PERMS[0]) && has(PERMS[1]) && has(PERMS[2]); }

    boolean notifAccess() {
        String s = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(getPackageName());
    }

    boolean battery() {
        try { return getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()); }
        catch (Exception e) { return false; }
    }

    void askPerms() {
        if (permsOk()) { Toast.makeText(this, "כל ההרשאות מאושרות", Toast.LENGTH_SHORT).show(); return; }
        if (Prefs.flag(this, "askedperm", false)) {
            Toast.makeText(this, "אשרו בהגדרות: הרשאות, SMS וטלפון", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } else {
            Prefs.setFlag(this, "askedperm", true);
            requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE, Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    void askBattery() {
        try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
    }

    void askDefault() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = getSystemService(RoleManager.class);
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_SMS), 7);
            } else {
                Intent i = new Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT);
                i.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, getPackageName());
                startActivityForResult(i, 7);
            }
        } catch (Exception e) {
            Toast.makeText(this, "שגיאה: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    void show(int k) {
        for (int i = 0; i < 4; i++) {
            scrolls[i].setVisibility(i == k ? View.VISIBLE : View.GONE);
            tabs[i].setTextColor(i == k ? ACC : MUTED);
            tabs[i].setBackground(i == k ? box(Color.parseColor("#1B2540"), 0, 18) : null);
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(CARD);
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        outer.setBackgroundColor(BG);

        LinearLayout top = row();
        top.setPadding(dp(20), dp(14), dp(20), dp(6));
        LinearLayout tt = new LinearLayout(this);
        tt.setOrientation(LinearLayout.VERTICAL);
        tt.addView(tv("SMS AI", 28, true, TXT));
        count = tv("", 14, false, MUTED);
        tt.addView(count);
        top.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
        outer.addView(top);

        FrameLayout frame = new FrameLayout(this);
        outer.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1f));
        for (int i = 0; i < 4; i++) {
            scrolls[i] = new ScrollView(this);
            pages[i] = new LinearLayout(this);
            pages[i].setOrientation(LinearLayout.VERTICAL);
            pages[i].setPadding(0, 0, 0, dp(100));
            scrolls[i].addView(pages[i]);
            frame.addView(scrolls[i], new FrameLayout.LayoutParams(-1, -1));
        }

        cur = pages[0];
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(grad(Color.parseColor("#0F766E"), ACC2, 24));
        hero.setPadding(dp(20), dp(18), dp(20), dp(18));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.setMargins(dp(14), dp(8), dp(14), 0);
        cur.addView(hero, hp);
        stateTxt = tv("", 26, true, Color.WHITE);
        hero.addView(stateTxt);
        hero.addView(tv("מענה אוטומטי להודעות SMS באמצעות AI", 15, false, Color.parseColor("#E0F2FE")));
        sw = new Switch(this);
        sw.setText("מענה אוטומטי");
        sw.setTextColor(Color.WHITE);
        sw.setTextSize(18);
        sw.setMinHeight(dp(52));
        sw.setOnCheckedChangeListener((v, on) -> { if (ready) Prefs.setFlag(MainActivity.this, "enabled", on); stateTxt.setText(on ? "פעיל" : "כבוי"); });
        LinearLayout sr = row();
        sr.addView(sw, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView hq = helpBtn("מענה אוטומטי", HELP_SWITCH);
        hq.setTextColor(Color.WHITE);
        hq.setBackground(box(Color.TRANSPARENT, Color.WHITE, 24));
        sr.addView(hq);
        hero.addView(sr);

        LinearLayout c1 = card("מה עוד חסר", "ירוק = מוכן. אדום = חסר, והכפתור מטפל בזה.", "רשימת בדיקה שמראה מה עוד צריך כדי שהכל יעבוד.");
        st[0] = status(c1, "אשר", () -> askPerms(), "הרשאות SMS וטלפון", "נדרשות כדי לקבל ולשלוח הודעות. בסמסונג חובה. אם ההרשאה אפורה: הגדרות האפליקציה, שלוש נקודות, אפשר הגדרות מוגבלות.");
        st[1] = status(c1, "הדבק", () -> { show(2); keys[0].requestFocus(); }, "מפתח AI", "בלי מפתח אי אפשר לענות. הדביקו לפחות מפתח אחד בלשונית AI.");
        st[2] = status(c1, "הוסף", () -> { show(1); numbers.requestFocus(); }, "מספר מורשה", "בלי מספר מורשה האפליקציה לא עונה לאף אחד.");
        st[3] = status(c1, "בטל", () -> askBattery(), "חיסכון בסוללה", "אם הטלפון מחסל אפליקציות ברקע, המענה נעצר. אשרו שהאפליקציה לא תיחסם.");
        st[4] = status(c1, "אפשר", () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)), "גישה להתראות", "נדרשת רק למצב שקט. במסך שייפתח בחרו SMS AI והדליקו. אם האפשרות אפורה: הגדרות האפליקציה, שלוש נקודות, אפשר הגדרות מוגבלות.");
        st[5] = status(c1, "הגדר", () -> askDefault(), "אפליקציית SMS ראשית (אופציונלי)", "הדרך היחידה שאנדרואיד מאפשר למחוק הודעות באמת. אם האפליקציה תהיה הראשית, הודעות רגילות יוצגו ויישמרו על ידה בלבד. מומלץ רק בטלפון ייעודי.");

        LinearLayout c7 = card("בדיקות", null, "כלים לוודא שהכל עובד.");
        btn(c7, "בדיקת AI", true, v -> { save(); test(); });
        btn(c7, "שלח למנהל את רשימת הפקודות", false, v -> sendHelp());

        cur = pages[1];
        LinearLayout c2 = card("מי מורשה", "מספר בכל שורה. הראשון הוא המנהל.", HELP_NUMBERS);
        numbers = field(c2, "0501234567", true);
        all = check(c2, "להשיב לכל מי ששולח (לא מומלץ)", HELP_ALL);
        label(c2, "מגבלת שאלות לשעה לכל מספר", HELP_LIMIT);
        limit = field(c2, "40", false);
        limit.setInputType(InputType.TYPE_CLASS_NUMBER);

        LinearLayout c3 = card("תחילית ומצב שקט", "רק הודעה שמתחילה בתחילית נענית ומושתקת. בלי תחילית לא נוגעים בהודעה.", HELP_PREFIX);
        label(c3, "תחילית הפעלה", HELP_PREFIX);
        prefix = field(c3, ".", false);
        quiet = check(c3, "מצב שקט: להסתיר התראה ולמחוק הודעות עם תחילית", HELP_QUIET);
        note(c3, "פועל רק כשיש תחילית.");

        cur = pages[2];
        LinearLayout c5 = card("מפתחות AI", "מספיק ספק אחד. לחצו הנפק מפתח, התחברו, העתיקו והדביקו.", HELP_KEYS);
        for (int i = 0; i < keys.length; i++) {
            LinearLayout r = row();
            r.setPadding(0, dp(14), 0, 0);
            r.addView(tv(Models.PNAMES[i], 17, true, TXT), new LinearLayout.LayoutParams(0, -2, 1f));
            if (FREE[i]) {
                TextView fr = tv("חינם", 12, true, Color.parseColor("#052E16"));
                fr.setGravity(Gravity.CENTER);
                fr.setBackground(box(OK, 0, 10));
                fr.setPadding(dp(8), dp(2), dp(8), dp(2));
                LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-2, -2);
                fp.setMargins(dp(6), 0, dp(6), 0);
                r.addView(fr, fp);
            }
            final String url = URLS[i];
            TextView lk = tv("הנפק מפתח", 14, true, ACC);
            lk.setGravity(Gravity.CENTER);
            lk.setBackground(box(Color.TRANSPARENT, ACC, 20));
            lk.setPadding(dp(14), 0, dp(14), 0);
            lk.setOnClickListener(v -> open(url));
            r.addView(lk, new LinearLayout.LayoutParams(-2, dp(40)));
            c5.addView(r);
            keys[i] = field(c5, "הדבק מפתח כאן", false);
        }
        showKeys = check(c5, "הצג מפתחות", "כברירת מחדל המפתחות מוסתרים כדי שלא יראו בצילום מסך.");
        showKeys.setOnCheckedChangeListener((v, on) -> hideKeys(!on));
        hideKeys(true);
        label(c5, "מודל ברירת מחדל", HELP_MODEL);
        model = new Spinner(this);
        String[] names = new String[Models.ALL.length];
        for (int i = 0; i < names.length; i++) names[i] = Models.ALL[i].n + " - " + Models.ALL[i].name;
        model.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, names) {
            @Override
            public View getView(int pos, View cv, ViewGroup parent) {
                TextView t = (TextView) super.getView(pos, cv, parent);
                t.setTextColor(TXT);
                t.setTextSize(17);
                return t;
            }
        });
        model.setBackground(box(FIELD, EDGE, 14));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(54));
        mp.setMargins(0, dp(6), 0, 0);
        c5.addView(model, mp);

        cur = pages[3];
        LinearLayout c6 = card("פקודות", "לחצו להעתקה ושלחו כהודעה.", HELP_CMDS);
        for (String[] cmd : CMDS) {
            final String cc = cmd[0];
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setBackground(box(FIELD, EDGE, 14));
            r.setPadding(dp(14), dp(10), dp(14), dp(10));
            r.addView(tv(cc, 17, true, ACC));
            r.addView(tv(cmd[1], 14, false, MUTED));
            r.setOnClickListener(v -> copy(cc));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.setMargins(0, dp(8), 0, 0);
            c6.addView(r, rp);
        }
        LinearLayout c8 = card("יומן", null, HELP_LOG);
        log = tv("", 14, false, TXT);
        log.setTextIsSelectable(true);
        log.setPadding(0, dp(8), 0, 0);
        c8.addView(log);
        btn(c8, "רענון", false, v -> refresh());
        btn(c8, "נקה יומן", false, v -> { Prefs.put(this, "log", ""); refresh(); });

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(CARD);
        bar.setPadding(dp(6), dp(6), dp(6), dp(6));
        String[] tn = {"בית", "מורשים", "AI", "עוד"};
        String[] ti = {"🏠", "👥", "🔑", "⚡"};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            tabs[i] = tv(ti[i] + NL + tn[i], 14, true, MUTED);
            tabs[i].setGravity(Gravity.CENTER);
            tabs[i].setContentDescription(tn[i]);
            tabs[i].setOnClickListener(v -> show(k));
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, dp(60), 1f);
            tp.setMargins(dp(3), 0, dp(3), 0);
            bar.addView(tabs[i], tp);
        }
        LinearLayout saveRow = new LinearLayout(this);
        saveRow.setOrientation(LinearLayout.VERTICAL);
        saveRow.setBackgroundColor(CARD);
        saveRow.setPadding(dp(14), dp(2), dp(14), 0);
        btn(saveRow, "שמירה", true, v -> { save(); Toast.makeText(this, "נשמר", Toast.LENGTH_SHORT).show(); });
        outer.addView(saveRow, new LinearLayout.LayoutParams(-1, -2));
        outer.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        setContentView(outer);
        show(0);
        load();
        ready = true;
    }

    void hideKeys(boolean hide) {
        for (EditText k : keys) {
            k.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | (hide ? InputType.TYPE_TEXT_VARIATION_PASSWORD : InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD));
            k.setSingleLine(true);
        }
    }

    void load() {
        numbers.setText(Prefs.get(this, "numbers", ""));
        prefix.setText(Prefs.get(this, "prefix", ""));
        limit.setText(Prefs.get(this, "limit", "40"));
        all.setChecked(Prefs.flag(this, "all", false));
        quiet.setChecked(Prefs.flag(this, "quiet", false));
        sw.setChecked(Prefs.flag(this, "enabled", true));
        stateTxt.setText(sw.isChecked() ? "פעיל" : "כבוי");
        int k = 6;
        try { k = Integer.parseInt(Prefs.get(this, "model", "6").trim()); } catch (Exception e) { }
        model.setSelection(Math.max(0, Math.min(Models.ALL.length - 1, k - 1)));
        for (int i = 0; i < keys.length; i++) keys[i].setText(Prefs.get(this, "key_" + Models.PROVIDERS[i], ""));
        refresh();
    }

    void mark(TextView t, boolean ok, String label) {
        t.setText((ok ? "✔  " : "✖  ") + label);
        t.setTextColor(ok ? OK : BAD);
    }

    void refresh() {
        boolean anyKey = false;
        for (String p : Models.PROVIDERS) if (!Prefs.get(this, "key_" + p, "").trim().isEmpty()) anyKey = true;
        mark(st[0], permsOk(), "הרשאות SMS וטלפון");
        mark(st[1], anyKey, "מפתח AI");
        mark(st[2], !Prefs.numbers(this).isEmpty(), "מספר מורשה");
        mark(st[3], battery(), "חיסכון בסוללה");
        mark(st[4], notifAccess(), "גישה להתראות (למצב שקט)");
        mark(st[5], Engine.isDefault(this), "SMS ראשית (אופציונלי)");
        count.setText("נענו עד עכשיו: " + Prefs.get(this, "count", "0"));
        String lg = Prefs.get(this, "log", "");
        log.setText(lg.isEmpty() ? "אין עדיין פעילות" : lg);
    }

    void save() {
        Prefs.put(this, "numbers", numbers.getText().toString());
        Prefs.put(this, "prefix", prefix.getText().toString());
        Prefs.put(this, "limit", limit.getText().toString().trim().isEmpty() ? "40" : limit.getText().toString().trim());
        Prefs.put(this, "model", String.valueOf(model.getSelectedItemPosition() + 1));
        Prefs.setFlag(this, "all", all.isChecked());
        if (quiet.isChecked() && prefix.getText().toString().trim().isEmpty()) {
            quiet.setChecked(false);
            Toast.makeText(this, "מצב שקט דורש תחילית. הוא כובה.", Toast.LENGTH_LONG).show();
        }
        Prefs.setFlag(this, "quiet", quiet.isChecked());
        for (int i = 0; i < keys.length; i++) Prefs.put(this, "key_" + Models.PROVIDERS[i], keys[i].getText().toString().trim());
        if (has(Manifest.permission.SEND_SMS)) Engine.welcomeNew(this);
    }

    void sendHelp() {
        save();
        List<String> l = Prefs.numbers(this);
        if (l.isEmpty()) { Toast.makeText(this, "אין מספר מנהל", Toast.LENGTH_SHORT).show(); return; }
        final String to = l.get(0);
        new Thread(() -> {
            String r;
            try { Engine.sendSms(MainActivity.this, to, Engine.welcome(MainActivity.this, to)); r = "נשלחה הודעה ל-" + to; }
            catch (Throwable e) { r = "שגיאה: " + e.getMessage(); }
            final String out = r;
            runOnUiThread(() -> Toast.makeText(MainActivity.this, out, Toast.LENGTH_LONG).show());
        }).start();
    }

    void test() {
        final Models.M m = Models.byNum(model.getSelectedItemPosition() + 1);
        Toast.makeText(this, "בודק " + m.name + "...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String r;
            try { r = "הצליח! תשובה: " + Ai.ask(MainActivity.this, m, "ענה בעברית במילה אחת", "אמור שלום"); }
            catch (Exception e) { r = "נכשל: " + e.getMessage(); }
            final String out = r;
            runOnUiThread(() -> info("תוצאת הבדיקה", out));
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        refresh();
    }

    @Override
    protected void onResume() { super.onResume(); if (ready) load(); }

    @Override
    protected void onPause() { super.onPause(); if (ready) save(); }
}
