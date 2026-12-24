package tv.iptv.player;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Home: Shahid VIP style Hero Banner, subscription header, and live/movies/series rails. */
final class HomeScreen extends Screen {
    private VScroll scroll;
    private TextView empty, subInfo;
    private Rail live, resume, favorites, recent, movies, pickMovies, series, pickSeries, mine;
    private Rail[] rails;

    HomeScreen(MainActivity a) { super(a); }

    @Override
    protected View build() {
        FrameLayout root = new FrameLayout(a);
        scroll = new VScroll(a);
        LinearLayout column = new LinearLayout(a);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        column.setPadding(0, App.dp(8), 0, App.dp(Ui.EDGE_V + 12));

        // --- البانر الرئيسي الفخم (Hero Banner - ستايل شاهد VIP) ---
        LinearLayout heroBanner = new LinearLayout(a);
        heroBanner.setOrientation(LinearLayout.VERTICAL);
        heroBanner.setPadding(App.dp(24), App.dp(20), App.dp(24), App.dp(20));
        GradientDrawable heroBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0A241E, 0xFF071210, 0xFF142B24}
        );
        heroBg.setCornerRadius(App.dp(16));
        heroBg.setStroke(App.dp(1.5f), Ui.GOLD);
        heroBanner.setBackground(heroBg);

        // الصف العلوي للبانر: الشعار + شارة VIP + رقم الدعم
        LinearLayout topRow = new LinearLayout(a);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView brandTitle = Ui.text(a, 24f, 0xFFFFFFFF, Ui.BOLD);
        brandTitle.setText("waled tv ");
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
        supBg.setColor(0xFF00A862);
        supBg.setCornerRadius(App.dp(20));
        supBg.setStroke(App.dp(1), 0xFF00E68A);
        supportBadge.setBackground(supBg);
        topRow.addView(supportBadge);

        heroBanner.addView(topRow, new LinearLayout.LayoutParams(-1, -2));

        // الوصف السينمائي في منتصف البانر
        TextView heroDesc = Ui.text(a, 15f, Ui.TEXT, Ui.MED);
        heroDesc.setText("عالم الترفيه والبطولات الحصرية بين يديك  •  أحدث الأفلام والمسلسلات والبث المباشر بجودة 4K بدون تقطيع");
        heroDesc.setPadding(0, App.dp(10), 0, App.dp(12));
        heroBanner.addView(heroDesc);

        // شريط حالة الاشتراك وتاريخ الانتهاء أسفل البانر
        subInfo = Ui.text(a, 13.5f, Ui.GOLD_BRIGHT, Ui.BOLD);
        subInfo.setGravity(Gravity.CENTER);
        subInfo.setPadding(App.dp(14), App.dp(8), App.dp(14), App.dp(8));
        GradientDrawable subBg = new GradientDrawable();
        subBg.setColor(0x66050B0A);
        subBg.setCornerRadius(App.dp(10));
        subBg.setStroke(App.dp(1), Ui.GOLD_DIM);
        subInfo.setBackground(subBg);
        subInfo.setText(App.expDateText());
        heroBanner.addView(subInfo, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(-1, -2);
        heroLp.leftMargin = App.dp(Ui.EDGE);
        heroLp.rightMargin = App.dp(Ui.EDGE);
        heroLp.bottomMargin = App.dp(12);
        column.addView(heroBanner, heroLp);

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
        if (subInfo != null) subInfo.setText(App.expDateText());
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
                if (subInfo != null) subInfo.setText(App.expDateText());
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
