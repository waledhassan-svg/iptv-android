static final int BG = 0xFF071210;
    static final int GOLD = 0xFFD4AF37;
    static final int GOLD_BRIGHT = 0xFFF3D066;
    static final int GOLD_DIM = 0x55D4AF37;
    static final int TEXT = 0xFFF5F5F7;
    static final int TEXT2 = 0xFFB8C8C4;
    static final int TEXT3 = 0xFF839994;
    static final int FILL = 0xFF0D1E1B;
    static final int FILL_HI = 0xFF152E2A;
    static final int SELECTED = 0x3300C875;
    static final int FOCUS = 0xFF00C875;
    static final int ON_FOCUS = 0xFF071210;
    static final int ON_FOCUS2 = 0xFF1B3A35;
    static final int GOLD = 0xFFD4AF37;
    static final int GOLD_BRIGHT = 0xFFF3D066;
    static final int GOLD_DIM = 0x55D4AF37;
    static final int TEXT = 0xFFF5F5F7;
    static final int TEXT2 = 0xFFB8BCC8;
    static final int TEXT3 = 0xFF8A8F9E;
    static final int FILL = 0xFF141821;
    static final int FILL_HI = 0xFF1E2433;
    static final int SELECTED = 0x33D4AF37;
    static final int FOCUS = 0xFFD4AF37;
    static final int ON_FOCUS = 0xFF0A0C10;
    static final int ON_FOCUS2 = 0xFF222630;

    static final int EDGE = 44, EDGE_V = 24;

    static final Typeface REG = Typeface.create("sans-serif", Typeface.NORMAL);
    static final Typeface MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    static final TimeInterpolator EASE = new DecelerateInterpolator(1.6f);

    private Ui() {}

    static float sp(float v) { return v * App.density; }

    static long ms(int real) {
        return real;
    }

    static TextPaint paint(float sp, Typeface tf, int color) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTextSize(sp(sp));
        p.setTypeface(tf);
        p.setColor(color);
        return p;
    }

    static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    static int mix(int a, int b, float t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)

                | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }

    static int alpha(int color, float a) {
        return (Math.round((color >>> 24) * Math.max(0f, Math.min(1f, a))) << 24) | (color & 0xFFFFFF);
    }

    static String fit(String s, TextPaint p, float width) {
        if (s == null || s.isEmpty() || width <= 0) return "";
        return TextUtils.ellipsize(s, p, width, TextUtils.TruncateAt.END).toString();
    }

    static TextView text(Context c, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(sp));
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        return t;
    }

    static String count(int n) { return String.format(java.util.Locale.US, "%,d", n); }
}
