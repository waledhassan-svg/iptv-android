package tv.iptv.player;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Home: Shahid VIP Hero Banner, expiry date only, and large live/movies/series rails. */
final class HomeScreen extends Screen {
    private VScroll scroll;
    private TextView empty, subInfo;
    private Rail live, resume, favorites, recent, movies, pickMovies, series, pickSeries, mine;
    private Rail[] rails;

    HomeScreen(MainActivity a) { super(a); }

    private static String onlyExpiryText() {
        long exp = App.prefs.getLong("acct_exp", 0);
        if (exp > 0) {
            String date = new SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(new Date(exp * 1000L));
            return "تاريخ انتهاء التجديد: " + date;
        }
        return "تاريخ انتهاء التجديد: مفتوح (غير محدود)";
    }

    @Override
    protected View build() {
        FrameLayout root = new FrameLayout(a);
        scroll = new VScroll(a);
        LinearLayout column = new LinearLayout(a);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        column.setPadding(0, App.dp(8), 0, App.dp(Ui.EDGE_V + 16));

        // --- حاوية البانر الرئيسي بمقاس مضبوط 100% داخل إطار الشاشة ---
        FrameLayout heroFrame = new FrameLayout(a);
        GradientDrawable frameBorder = new GradientDrawable();
        frameBorder.setCornerRadius(App.dp(14));
        frameBorder.setStroke(App.dp(1.5f), Ui.GOLD);
        heroFrame.setBackground(frameBorder);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            heroFrame.setClipToOutline(true);
        }

        // صورة الخلفية مضبوطة على مقاس البانر فقط دون تكبير الشاشة
        ImageView bgImg = new ImageView(a);
        bgImg.setImageResource(R.drawable.hero_bg);
        bgImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        heroFrame.addView(bgImg, new FrameLayout.LayoutParams(-1, -1));

        // طبقة تظليل خفيفة لإبراز النصوص بوضوح
        View overlay = new View(a);
        overlay.setBackgroundColor(0x55071210);
        heroFrame.addView(overlay, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout heroBanner = new LinearLayout(a);
        heroBanner.setOrientation(LinearLayout.VERTICAL);
        heroBanner.setGravity(Gravity.CENTER_VERTICAL);
        heroBanner.setPadding(App.dp(24), App.dp(16), App.dp(24), App.dp(16));

        // الصف العلوي للبانر: الشعار + شارة VIP + رقم الدعم
        LinearLayout topRow = new LinearLayout(a);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView brandTitle = Ui.text(a, 24f, 0xFFFFFFFF, Ui.BOLD);
        brandTitle.setText("waled tv ");
        brandTitle.setShadowLayer(App.dp(6), 0, App.dp(2), 0xFF000000);
        topRow.addView(brandTitle);

        TextView vipBadge = Ui.text(a, 12f, 0xFF071210, Ui.BOLD);
        vipBadge.setText(" VIP ");
        vipBadge.setPadding(App.dp(8), App.dp(3), App.dp(8), App.dp(3));
        GradientDrawable vipBg = new GradientDrawable();
        vipBg.setColor(Ui.GOLD_BRIGHT);
        vipBg.setCornerRadius(App.dp(6));
        vipBadge.setBackground(vipBg);
        topRow.addView(vipBadge);

        View spacer = new View(a);
        topRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView supportBadge = Ui.text(a, 13.5f, 0xFFFFFFFF, Ui.BOLD);
        supportBadge.setText("  للاستفسار والاشتراك: 01002279723  ");
        supportBadge.setPadding(App.dp(14), App.dp(7), App.dp(14), App.dp(7));
        GradientDrawable supBg = new GradientDrawable();
        supBg.setColor(0xE600A862);
        supBg.setCornerRadius(App.dp(20));
        supBg.setStroke(App.dp(1), 0xFF00E68A);
        supportBadge.setBackground(supBg);
        topRow.addView(supportBadge);

        heroBanner.addView(topRow, new LinearLayout.LayoutParams(-1, -2));

        // الوصف السينمائي في منتصف البانر
        TextView heroDesc = Ui.text(a, 14.5f, 0xFFFFFFFF, Ui.MED);
        heroDesc.setText("الترفيه كما يجب أن يكون  •  أحدث الأفلام والمسلسلات والبطولات الحصرية بجودة 4K");
        heroDesc.setShadowLayer(App.dp(6), 0, App.dp(2), 0xFF000000);
        heroDesc.setPadding(0, App.dp(10), 0, App.dp(12));
        heroBanner.addView(heroDesc);

        // شريط ميعاد انتهاء التجديد فقط
        subInfo = Ui.text(a, 14f, Ui.GOLD_BRIGHT, Ui.BOLD);
        subInfo.setGravity(Gravity.CENTER);
        subInfo.setPadding(App.dp(16), App.dp(7), App.dp(16), App.dp(7));
        GradientDrawable subBg = new GradientDrawable();
        subBg.setColor(0xD9071210);
        subBg.setCornerRadius(App.dp(10));
        subBg.setStroke(App.dp(1.5f), Ui.GOLD);
        subInfo.setBackground(subBg);
        subInfo.setText(onlyExpiryText());
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-2, -2);
        subLp.gravity = Gravity.END;
        heroBanner.addView(subInfo, subLp);

        heroFrame.addView(heroBanner, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(-1, App.dp(165));
        heroLp.leftMargin = App.dp(Ui.EDGE);
        heroLp.rightMargin = App.dp(Ui.EDGE);
        heroLp.bottomMargin = App.dp(12);
        column.addView(heroFrame, heroLp);

        rails = new Rail[]{
                live = new Rail(a, "البث المباشر (Live TV)", Rail.CATS, scroll),
                resume = new Rail(a, "متابعة المشاهدة (Continue Watching)", Rail.RESUME, scroll),
                favorites = new Rail(a, "القنوات المفضلة (Favourites)", Rail.CHANNELS, scroll),
                recent = new Rail(a, "شوهد مؤخراً (Recently Watched)", Rail.CHANNELS, scroll),
                movies = new Rail(a, "أحدث الأفلام (Latest Movies)", Rail.POSTERS, scroll),
                pickMovies = new Rail(a, "أفلام مقترحة (Recommended Movies)", Rail.POSTERS, scroll),
                series = new Rail(a, "أحدث المسلسلات (Latest Series)", Rail.POSTERS, scroll),
                pickSeries = new Rail(a, "مسلسلات مقترحة (Recommended Series)", Rail.POSTERS, scroll),
                mine = new Rail(a, "قائمتي (My List)", Rail.POSTERS, scroll)};
        for (Rail r : rails) column.addView(r.box, new LinearLayout.LayoutParams(-1, -2));
        scroll.setContent(column);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        empty = Ui.text(a, 15f, Ui.TEXT2, Ui.REG);
        empty.setGravity(Gravity.CENTER);
        empty.setLineSpacing(App.dp(6), 1f);
        empty.setText("لا يوجد محتوى بعد.\nافتح القنوات أو الأفلام أو المسلسلات لبدء المشاهدة.");
        empty.setVisibility(View.GONE);
        root.addView(empty, new FrameLayout.LayoutParams(-1, -1));
        return root;
    }

    @Override
    View entry() {
        for (Rail r : rails) if (r.shown()) return r.list;
        return null;
    }

    @Override
    void refresh() {
        dirty = false;
        if (subInfo != null) subInfo.setText(onlyExpiryText());
        App.bg(() -> {
            final List<Cat> cats = new ArrayList<>();
            if (!App.db.favIds(App.LIVE).isEmpty()) cats.add(new Cat(LiveScreen.FAV, "المفضلة"));
            cats.addAll(App.db.topCats(App.LIVE, 24));
            final List<Prog> cont = App.db.continueWatching();
            final List<Item> fav = App.db.favs(App.LIVE);
            final List<Item> rec = App.db.recentChannels(20);
            final List<Item> list = new ArrayList<>(App.db.favs(App.VOD));
            list.addAll(App.db.favs(App.SERIES));
            final List<Item> mov = App.db.newest(App.VOD, 40);
            final List<Item> ser = App.db.newest(App.SERIES, 40);
            final List<Item> pm = App.db.recommended(App.VOD, 40);
            final List<Item> ps = App.db.recommended(App.SERIES, 40);
            App.main(() -> {
                if (subInfo != null) subInfo.setText(onlyExpiryText());
                boolean lost = live.set(cats, true);
                lost |= resume.set(cont, true);
                lost |= favorites.set(fav, true);
                lost |= recent.set(rec, true);
                lost |= movies.set(mov, true);
                lost |= pickMovies.set(pm, true);
                lost |= series.set(ser, true);
                lost |= pickSeries.set(ps, true);
                lost |= mine.set(list, true);
                View first = entry();
                empty.setVisibility(first == null ? View.VISIBLE : View.GONE);
                if (lost && visible) {
                    scroll.reset();
                    if (first != null) first.requestFocus(); else a.focusTabs();
                }
                a.contentReady();
            });
        });
    }
}
