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

/** Home: Full-screen Hero Banner background, expiry date only, and large live/movies/series rails. */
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

        // صورة البانر الداخلية بحجم الشاشة الكامل
        ImageView bgImg = new ImageView(a);
        bgImg.setImageResource(R.drawable.hero_bg);
        bgImg.setScaleType(ImageView.ScaleType.FIT_XY);
        root.addView(bgImg, new FrameLayout.LayoutParams(-1, -1));

        // طبقة تظليل سينمائية خفيفة لوضوح القوائم والنصوص فوق الخلفية
        View overlay = new View(a);
        overlay.setBackgroundColor(0x88071210);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));

        scroll = new VScroll(a);
        LinearLayout column = new LinearLayout(a);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        column.setPadding(0, App.dp(8), 0, App.dp(Ui.EDGE_V + 16));

        // شريط الترحيب العلوي (بدون رقم التليفون)
        LinearLayout heroBanner = new LinearLayout(a);
        heroBanner.setOrientation(LinearLayout.VERTICAL);
        heroBanner.setGravity(Gravity.CENTER_VERTICAL);
        heroBanner.setPadding(App.dp(Ui.EDGE), App.dp(10), App.dp(Ui.EDGE), App.dp(10));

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

        // شريط ميعاد انتهاء التجديد
        subInfo = Ui.text(a, 13.5f, Ui.GOLD_BRIGHT, Ui.BOLD);
        subInfo.setGravity(Gravity.CENTER);
        subInfo.setPadding(App.dp(14), App.dp(6), App.dp(14), App.dp(6));
        GradientDrawable subBg = new GradientDrawable();
        subBg.setColor(0xD9071210);
        subBg.setCornerRadius(App.dp(10));
        subBg.setStroke(App.dp(1.5f), Ui.GOLD);
        subInfo.setBackground(subBg);
        subInfo.setText(onlyExpiryText());
        topRow.addView(subInfo, new LinearLayout.LayoutParams(-2, -2));

        heroBanner.addView(topRow, new LinearLayout.LayoutParams(-1, -2));

        TextView heroDesc = Ui.text(a, 14f, 0xFFFFFFFF, Ui.MED);
        heroDesc.setText("الترفيه كما يجب أن يكون  •  أحدث الأفلام والمسلسلات والبطولات الحصرية بجودة 4K");
        heroDesc.setShadowLayer(App.dp(6), 0, App.dp(2), 0xFF000000);
        heroDesc.setPadding(0, App.dp(6), 0, App.dp(6));
        heroBanner.addView(heroDesc);

        column.addView(heroBanner, new LinearLayout.LayoutParams(-1, -2));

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
