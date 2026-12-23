package tv.iptv.player;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

final class PlayerController implements SurfaceHolder.Callback, Epg.Listener, Scrub.Host {
    private static final int NONE = -1, LIVE = 0, MOVIE = 1, EPISODE = 2;
    private static final String[] ASPECTS = {"Fit", "Stretch", "Zoom"};

    private final MainActivity a;
    final FrameLayout view;
    private final SurfaceView surface;
    private final LiveBanner banner;
    private final LinearLayout bar;
    private final TextView vodTitle, vodSub, message, subtitles, zapTitle;
    private final Scrub scrub;
    private final Btn rwBtn, pauseBtn, ffBtn, audioBtn, subsBtn, aspectBtn, nextBtn;
    private final FrameLayout zap;
    private final RList zapList;
    private final Spinner spinner;

    private final Handler ph;
    private volatile MediaPlayer mp;
    private volatile int gen;
    private boolean surfaceReady, prepared, paused, seeking, bannerShown, barShown, zapShown;
    private int mode = NONE;
    private boolean destroyed;
    private View restoreFocus;

    private List<Item> channels = new ArrayList<>();
    private int index, retries;
    private String group = "";
    private long previousId = -1;
    private boolean altFormat;

    private Item movie, show;
    private List<Episode> eps = new ArrayList<>();
    private int epIndex;

    private String url;
    private long pos, dur, seekTarget = -1, lastSave, seekStarted;
    private int videoW, videoH, aspect;

    private final Runnable tuner = () -> openCurrent();
    private final Runnable hideBanner = () -> setBanner(false);
    private final Runnable hideBar = () -> { if (!paused && seekTarget < 0) setBar(false); };
    private final Runnable hideZap = () -> setZap(false);
    private final Runnable commitSeek = this::commitSeek;
    private final Runnable markRecent = this::markRecent;
    private final Runnable spinnerOff = () -> spinnerShow(false);
    private final Runnable zapSweep = this::sweepEpg;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (mode == NONE) return;
            tick();
            App.ui.postDelayed(this, 500);
        }
    };

    PlayerController(final MainActivity a) {
        this.a = a;
        HandlerThread thread = new HandlerThread("player");
        thread.start();
        ph = new Handler(thread.getLooper());

        view = new FrameLayout(a);
        view.setBackgroundColor(Color.BLACK);
        view.setFocusable(true);
        view.setVisibility(View.GONE);
        view.setOnClickListener(v -> {
            if (mode == LIVE) setZap(!zapShown);
            else if (mode != NONE) setBar(!barShown);
        });

        surface = new SurfaceView(a);
        surface.getHolder().addCallback(this);
        view.addView(surface, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));

        subtitles = Ui.text(a, 19f, Ui.TEXT, Ui.MED);
        subtitles.setGravity(Gravity.CENTER);
        subtitles.setShadowLayer(App.dp(3), 0, App.dp(1), 0xFF000000);
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(App.dp(760), -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        fl.bottomMargin = App.dp(46);
        view.addView(subtitles, fl);

        banner = new LiveBanner(a);
        banner.setAlpha(0f);
        banner.setTranslationY(App.dp(16));
        view.addView(banner, new FrameLayout.LayoutParams(-1, App.dp(190), Gravity.BOTTOM));

        bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setClipChildren(false);
        bar.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x00000000, 0xCC000000, 0xF5000000}));
        bar.setPadding(App.dp(Ui.EDGE), App.dp(50), App.dp(Ui.EDGE), App.dp(Ui.EDGE_V));
        bar.setAlpha(0f);
        bar.setTranslationY(App.dp(16));
        bar.setVisibility(View.GONE);
        vodTitle = Ui.text(a, 22f, Ui.GOLD_BRIGHT, Ui.BOLD);
        vodTitle.setMaxLines(1);
        bar.addView(vodTitle);
        vodSub = Ui.text(a, 13f, Ui.TEXT2, Ui.REG);
        vodSub.setMaxLines(1);
        vodSub.setPadding(0, App.dp(4), 0, 0);
        bar.addView(vodSub);
        scrub = new Scrub(a);
        scrub.host = this;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, App.dp(36));
        lp.topMargin = App.dp(8);
        bar.addView(scrub, lp);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setClipChildren(false);
        rwBtn = new Btn(a, "<< -15s", Glyph.NONE, () -> jumpBy(-15000));
        pauseBtn = new Btn(a, "Pause / Play", Glyph.PAUSE, this::toggle);
        ffBtn = new Btn(a, "+15s >>", Glyph.NONE, () -> jumpBy(15000));
        audioBtn = new Btn(a, "Audio", Glyph.NONE, () -> tracks(true));
        subsBtn = new Btn(a, "Subtitles", Glyph.NONE, () -> tracks(false));
        aspectBtn = new Btn(a, "Picture: Fit", Glyph.NONE, this::cycleAspect);
        nextBtn = new Btn(a, "Next Ep", Glyph.NONE, this::nextEpisode);
        row.addView(rwBtn);
        for (Btn b : new Btn[]{pauseBtn, ffBtn, audioBtn, subsBtn, aspectBtn, nextBtn}) {
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
            bl.leftMargin = App.dp(10);
            row.addView(b, bl);
        }
        lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = App.dp(10);
        bar.addView(row, lp);
        view.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        zap = new FrameLayout(a);
        zap.setVisibility(View.GONE);
        zap.setAlpha(0f);
        View scrim = new View(a);
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xF2000000, 0xE6000000, 0x00000000}));
        zap.addView(scrim, new FrameLayout.LayoutParams(App.dp(620), -1));
        zapTitle = Ui.text(a, 13f, Ui.GOLD_BRIGHT, Ui.BOLD);
        fl = new FrameLayout.LayoutParams(App.dp(400), -2);
        fl.leftMargin = App.dp(Ui.EDGE);
        fl.topMargin = App.dp(Ui.EDGE_V + 4);
        zap.addView(zapTitle, fl);
        zapList = new RList(a);
        zapList.cellH = App.dp(56);
        zapList.padStart = App.dp(4);
        zapList.padEnd = App.dp(Ui.EDGE_V);
        zapList.lead = App.dp(120);
        zapList.trail = App.dp(150);
        zapList.trap = View.FOCUS_LEFT | View.FOCUS_RIGHT | View.FOCUS_UP | View.FOCUS_DOWN;
        zapList.setAdapter(new RList.Adapter() {
            @Override public int count() { return channels.size(); }
            @Override public View create(RList l) { return new RowCell(a); }
            @Override public void bind(View v, int p) {
                Item it = channels.get(p);
                Epg.Show now = Epg.now(Epg.peek(it.id));
                v.setTag(p);
                ((RowCell) v).set(number(p), true, it.icon, it.name, now == null ? null : now.title, null,
                        Glyph.NONE, now == null ? -1 : now.fraction(System.currentTimeMillis()));
            }
            @Override public void state(View v, float f, boolean sel) {
                Object tag = v.getTag();
                ((RowCell) v).state(f, tag instanceof Integer && (Integer) tag == index);
            }
        });
        zapList.listener = new RList.Listener() {
            @Override void onSelect(int p) {
                stay(hideZap, 12000);
                App.ui.removeCallbacks(zapSweep);
                App.ui.postDelayed(zapSweep, 260);
            }
            @Override void onClick(int p) {
                setZap(false);
                if (p != index) switchTo(p, 0);
            }
        };
        fl = new FrameLayout.LayoutParams(App.dp(430), -1);
        fl.leftMargin = App.dp(Ui.EDGE - 14);
        fl.topMargin = App.dp(Ui.EDGE_V + 26);
        zap.addView(zapList, fl);
        view.addView(zap, new FrameLayout.LayoutParams(-1, -1));

        spinner = new Spinner(a);
        spinner.setVisibility(View.GONE);
        view.addView(spinner, new FrameLayout.LayoutParams(App.dp(40), App.dp(40), Gravity.CENTER));

        message = Ui.text(a, 15f, Ui.TEXT, Ui.MED);
        message.setGravity(Gravity.CENTER);
        message.setLineSpacing(App.dp(6), 1f);
        message.setVisibility(View.GONE);
        view.addView(message, new FrameLayout.LayoutParams(App.dp(520), -2, Gravity.CENTER));
    }

    boolean active() { return mode != NONE; }

    private String number(int p) {
        Item it = channels.get(p);
        return String.valueOf(it.num > 0 ? it.num : p + 1);
    }

    void playLive(List<Item> list, int at, String groupName) {
        ArrayList<Item> playable = new ArrayList<>(list.size());
        long wanted = at >= 0 && at < list.size() ? list.get(at).id : -1;
        int start = 0;
        for (Item it : list) {
            if (it.divider()) continue;
            if (it.id == wanted) start = playable.size();
            playable.add(it);
        }
        if (destroyed || playable.isEmpty()) return;
        list = playable;
        at = start;
        begin(LIVE);
        channels = list;
        index = Math.max(0, Math.min(at, list.size() - 1));
        group = groupName == null ? "" : groupName;
        previousId = -1;
