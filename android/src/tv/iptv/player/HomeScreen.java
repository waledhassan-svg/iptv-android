package tv.iptv.player;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Home: subscription expiration gold header, large live/movies/series rails. */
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

        // Gold subscription status & expiration bar
        subInfo = Ui.text(a, 14.5f, Ui.GOLD_BRIGHT, Ui.BOLD);
        subInfo.setGravity(Gravity.CENTER);
        subInfo.setPadding(App.dp(18), App.dp(10), App.dp(18), App.dp(10));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(0xFF141821);
        cardBg.setCornerRadius(App.dp(12));
        cardBg.setStroke(App.dp(2), Ui.GOLD);
        subInfo.setBackground(cardBg);
        subInfo.setText(App.expDateText());
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.leftMargin = App.dp(Ui.EDGE);
        subLp.rightMargin = App.dp(Ui.EDGE);
        subLp.bottomMargin = App.dp(8);
        column.addView(subInfo, subLp);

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
