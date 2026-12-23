package tv.iptv.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Process-wide singletons and small helpers. */
final class App {
    static final int LIVE = 0, VOD = 1, SERIES = 2, EPISODE = 3;

    static Context ctx;
    static float density = 2f;
    static SharedPreferences prefs;
    static Db db;
    static final Handler ui = new Handler(Looper.getMainLooper());
    static final ExecutorService io = Executors.newFixedThreadPool(4);
    static final ExecutorService netIo = Executors.newFixedThreadPool(3);

    interface DataListener { void onDataChanged(); }
    private static final ArrayList<DataListener> listeners = new ArrayList<>();

    private App() {}

    static void init(Context c) {
        if (ctx != null) return;
        ctx = c.getApplicationContext();
        density = ctx.getResources().getDisplayMetrics().density;
        prefs = ctx.getSharedPreferences("iptv", Context.MODE_PRIVATE);
        db = new Db(ctx);
        Img.init(ctx);
    }

    static int dp(float v) { return Math.round(v * density); }

    static void bg(Runnable r) { io.execute(r); }

    static void net(Runnable r) { netIo.execute(r); }

    static void main(Runnable r) { ui.post(r); }

    static void listen(DataListener l) { if (!listeners.contains(l)) listeners.add(l); }

    static void notifyDataChanged() {
        for (DataListener l : new ArrayList<>(listeners)) l.onDataChanged();
    }

    static boolean signedIn() {
        return prefs.getString("server", "").length() > 0 && prefs.getString("user", "").length() > 0;
    }

    /** Arabic-friendly and accent-stripped normalization for search matching. */
    static String norm(String s) {
        if (s == null) return "";
        String lower = s.toLowerCase(Locale.ROOT);
        String nfd = Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        // Normalize Arabic characters (alef variants, yaa, taa marbuta, tashkeel)
        nfd = nfd.replaceAll("[\\u064B-\\u065F\\u0670]", "");
        nfd = nfd.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا');
        nfd = nfd.replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي');
        return nfd;
    }

    static String expDateText() {
        long exp = prefs.getLong("acct_exp", 0L);
        String user = prefs.getString("user", "");
        if (exp <= 0) return "المستخدم: " + user + "  |  الاشتراك: مفتوح / غير محدد";
        String date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(exp * 1000L));
        return "المستخدم: " + user + "  |  تاريخ انتهاء وتجديد الاشتراك: " + date;
    }

    static String clock(long ms) {
        long s = Math.max(0, ms / 1000);
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (h > 0) return String.format(Locale.ROOT, "%d:%02d:%02d", h, m, sec);
        return String.format(Locale.ROOT, "%d:%02d", m, sec);
    }

    static String duration(long ms) {
        long min = Math.max(1, Math.round(ms / 60000.0));
        if (min >= 60) return (min / 60) + " h " + (min % 60 == 0 ? "" : (min % 60) + " min");
        return min + " min";
    }
}
