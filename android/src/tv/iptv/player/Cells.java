package tv.iptv.player;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

final class Pic implements Img.Target {
    private final View host;
    private final boolean opaque;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix = new Matrix();
    private final RectF dst = new RectF();
    private String url;
    private Bitmap bmp;
    private BitmapShader shader;
    private long shownAt;
    private int w, h;
    private boolean gaveUp, asked;

    Pic(View host, boolean opaque) {
        this.host = host;
        this.opaque = opaque;
    }

    void set(String url, int w, int h) {
        if (url != null && url.equals(this.url) && bmp != null) return;
        this.url = url;
        this.w = w;
        this.h = h;
        gaveUp = asked = false;
        bmp = null;
        shader = null;
        shownAt = 0;
        if (!Img.bad(url)) {
            Bitmap hit = Img.cached(url, w);
            if (hit != null) bmp = hit; else Img.load(url, w, h, opaque, this);
        }
        host.invalidate();
    }

    @Override
    public String wantedImage() { return url; }

    @Override
    public void onImage(String u, Bitmap b) {
        bmp = b;
        shader = null;
        shownAt = SystemClock.uptimeMillis();
        host.invalidate();
    }

    boolean has() { return bmp != null; }

    boolean missing() {
        if (bmp != null) return false;
        if (Img.bad(url)) {
            gaveUp = true;
            asked = false;
            return true;
        }
        if (gaveUp && !asked) {
            asked = true;
            Img.load(url, w, h, opaque, this);
        }
        return gaveUp;
    }

    private int alpha() {
        if (shownAt == 0) return 255;
        float t = (SystemClock.uptimeMillis() - shownAt) / 240f;
        if (t >= 1f) {
            shownAt = 0;
            return 255;
        }
        host.postInvalidateOnAnimation();
        return Math.round(255 * t);
    }

    void cover(Canvas c, RectF r, float radius) {
        if (bmp == null) return;
        if (shader == null) shader = new BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        float s = Math.max(r.width() / bmp.getWidth(), r.height() / bmp.getHeight());
        matrix.setScale(s, s);
        matrix.postTranslate(r.left + (r.width() - bmp.getWidth() * s) / 2f, r.top + (r.height() - bmp.getHeight() * s) / 2f);
        shader.setLocalMatrix(matrix);
        paint.setShader(shader);
        paint.setAlpha(alpha());
        c.drawRoundRect(r, radius, radius, paint);
    }

    void fit(Canvas c, RectF r) {
        if (bmp == null) return;
        float s = Math.min(r.width() / bmp.getWidth(), r.height() / bmp.getHeight());
        float w = bmp.getWidth() * s, h = bmp.getHeight() * s;
        dst.set(r.centerX() - w / 2f, r.centerY() - h / 2f, r.centerX() + w / 2f, r.centerY() + h / 2f);
        paint.setShader(null);
        paint.setAlpha(alpha());
        c.drawBitmap(bmp, null, dst, paint);
    }
}

final class Glyph {
    static final int NONE = 0, CHECK = 1, HEART = 2, CHEVRON = 3, PLAY = 4, PLUS = 5, RESTART = 6, PAUSE = 7;
    private static final Path path = new Path();
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Glyph() {}

    static void draw(Canvas c, int glyph, float x, float y, float size, int color) {
        if (glyph == NONE) return;
        p.setColor(color);
        p.setStrokeWidth(Math.max(2f, size * 0.12f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        path.rewind();
        switch (glyph) {
            case CHECK:
                p.setStyle(Paint.Style.STROKE);
                path.moveTo(x + size * 0.14f, y + size * 0.54f);
                path.lineTo(x + size * 0.40f, y + size * 0.78f);
                path.lineTo(x + size * 0.86f, y + size * 0.24f);
                break;
            case CHEVRON:
                p.setStyle(Paint.Style.STROKE);
                path.moveTo(x + size * 0.36f, y + size * 0.18f);
                path.lineTo(x + size * 0.68f, y + size * 0.5f);
                path.lineTo(x + size * 0.36f, y + size * 0.82f);
                break;
            case PLUS:
                p.setStyle(Paint.Style.STROKE);
                path.moveTo(x + size * 0.5f, y + size * 0.14f);
                path.lineTo(x + size * 0.5f, y + size * 0.86f);
                path.moveTo(x + size * 0.14f, y + size * 0.5f);
                path.lineTo(x + size * 0.86f, y + size * 0.5f);
                break;
            case PLAY:
                p.setStyle(Paint.Style.FILL);
                path.moveTo(x + size * 0.22f, y + size * 0.1f);
                path.lineTo(x + size * 0.9f, y + size * 0.5f);
                path.lineTo(x + size * 0.22f, y + size * 0.9f);
                path.close();
                break;
            case PAUSE:
                p.setStyle(Paint.Style.FILL);
                path.addRect(x + size * 0.18f, y + size * 0.1f, x + size * 0.4f, y + size * 0.9f, Path.Direction.CW);
                path.addRect(x + size * 0.6f, y + size * 0.1f, x + size * 0.82f, y + size * 0.9f, Path.Direction.CW);
                break;
            case HEART:
                p.setStyle(Paint.Style.FILL);
                path.moveTo(x + size * 0.5f, y + size * 0.9f);
                path.cubicTo(x - size * 0.1f, y + size * 0.52f, x + size * 0.12f, y + size * 0.02f, x + size * 0.5f, y + size * 0.3f);
                path.cubicTo(x + size * 0.88f, y + size * 0.02f, x + size * 1.1f, y + size * 0.52f, x + size * 0.5f, y + size * 0.9f);
                path.close();
                break;
            case RESTART:
                p.setStyle(Paint.Style.STROKE);
                path.addArc(x + size * 0.14f, y + size * 0.14f, x + size * 0.86f, y + size * 0.86f, -60, 300);
                path.moveTo(x + size * 0.5f, y + size * 0.0f);
                path.lineTo(x + size * 0.72f, y + size * 0.17f);
                path.lineTo(x + size * 0.5f, y + size * 0.36f);
                break;
            default:
                return;
        }
        c.drawPath(path, p);
    }
}

final class PosterCell extends View {
    static final int LABEL = 28, LABEL2 = 44;
    private final Pic pic = new Pic(this, true);
    private final RectF art = new RectF();
    private final TextPaint titlePaint = Ui.paint(13.5f, Ui.BOLD, Ui.TEXT);
    private final TextPaint subPaint = Ui.paint(12f, Ui.REG, Ui.TEXT2);
    private final TextPaint holdPaint = Ui.paint(13f, Ui.MED, Ui.TEXT2);
    private final Paint fill = Ui.fill(Ui.FILL);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean twoLine;
    private final float radius = App.dp(11);
    private final TextPaint tagPaint = Ui.paint(10f, Ui.BOLD, Ui.ON_FOCUS);
    private String title = "", sub = "", shown = "", shownSub = "", tag = "";
    private float progress = -1, focus, tagW;
    private StaticLayout hold;

    PosterCell(Context c, boolean twoLine) {
        super(c);
        this.twoLine = twoLine;
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(App.dp(1.2f));
        border.setColor(Ui.GOLD_DIM);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(App.dp(3f));
    }

    void set(String name, String sub, String url, float progress) {
        this.title = Names.title(name);
        this.tag = Names.tag(name);
        this.tagW = tag.isEmpty() ? 0 : tagPaint.measureText(tag);
        this.sub = sub == null ? "" : sub;
        this.progress = progress;
        hold = null;
        fitText();
        int w = Math.max(getWidth(), App.dp(160));
        pic.set(Img.sized(url, w), w, w * 3 / 2);
        invalidate();
    }

    void state(float f) {
        focus = f;
        float s = 1f + 0.075f * f;
        setScaleX(s);
        setScaleY(s);
        invalidate();
    }

    private void fitText() {
        shown = Ui.fit(title, titlePaint, getWidth());
        shownSub = Ui.fit(sub, subPaint, getWidth());
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        art.set(0, 0, w, h - App.dp(twoLine ? LABEL2 : LABEL));
        setPivotX(w / 2f);
        setPivotY(art.height() / 2f);
        fitText();
    }

    @Override
    protected void onDraw(Canvas c) {
        if (!pic.has() || focus < 1f) c.drawRoundRect(art, radius, radius, fill);
        if (pic.has()) {
            pic.cover(c, art, radius);
        } else if (pic.missing() && !title.isEmpty()) {
            if (hold == null) {
                int w = Math.max(1, (int) art.width() - App.dp(20));
                hold = new StaticLayout(title, holdPaint, w, Layout.Alignment.ALIGN_CENTER, 1.0f, 0.0f, false);
            }
            c.save();
            c.translate(App.dp(10), art.centerY() - hold.getHeight() / 2f);
            hold.draw(c);
            c.restore();
        }
        c.drawRoundRect(art, radius, radius, border);
        if (tagW > 0 && pic.has()) {
            float x = App.dp(7), y = App.dp(7), h = App.dp(17);
            bar.setColor(Ui.GOLD);
            c.drawRoundRect(x, y, x + tagW + App.dp(10), y + h, App.dp(5), App.dp(5), bar);
            c.drawText(tag, x + App.dp(5), y + App.dp(12.5f), tagPaint);
        }
     
