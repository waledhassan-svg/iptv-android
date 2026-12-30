package tv.iptv.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

final class Spinner extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Spinner(Context c) {
        super(c);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(App.dp(3.5f));
    }

    @Override
    protected void onDraw(Canvas c) {
        float pad = App.dp(4), s = Math.min(getWidth(), getHeight());
        float angle = (SystemClock.uptimeMillis() % 900) / 900f * 360f;
        p.setColor(0x33D4AF37);
        c.drawArc(pad, pad, s - pad, s - pad, 0, 360, false, p);
        p.setColor(Ui.GOLD_BRIGHT);
        c.drawArc(pad, pad, s - pad, s - pad, angle, 100, false, p);
        if (getVisibility() == VISIBLE && isShown()) invalidate();
    }
}

final class PairServer {
    interface Handler { String onCredentials(String server, String user, String pass, String license); }
    static final int PORT = 8765;
    private ServerSocket socket;
    private volatile boolean running;

    static String address() {
        try {
            String fallback = null;
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (!(addr instanceof Inet4Address) || addr.isLoopbackAddress()) continue;
                    String host = addr.getHostAddress();
                    if (host == null || host.startsWith("169.254.")) continue;
                    if (ni.getName().startsWith("wlan") || ni.getName().startsWith("eth")) return host + ":" + PORT;
                    fallback = host;
                }
            }
            return fallback == null ? null : fallback + ":" + PORT;
        } catch (Exception e) { return null; }
    }

    void start(final Handler handler) {
        if (running) return;
        running = true;
        Thread t = new Thread(() -> {
            try {
                socket = new ServerSocket(PORT);
                while (running) {
                    final Socket client = socket.accept();
                    App.net(() -> serve(client, handler));
                }
            } catch (IOException e) {
                if (running) Log.w(Xtream.TAG, "pairing server stopped: " + e.getMessage());
            }
        }, "pair-server");
        t.setDaemon(true);
        t.start();
    }

    void stop() {
        running = false;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        socket = null;
    }

    private void serve(Socket client, Handler handler) {
        try (Socket s = client) {
            s.setSoTimeout(25000);
            BufferedInputStream in = new BufferedInputStream(s.getInputStream());
            ByteArrayOutputStream head = new ByteArrayOutputStream();
            int prev3 = 0, prev2 = 0, prev1 = 0, cur;
            while ((cur = in.read()) != -1) {
                head.write(cur);
                if (prev3 == '\r' && prev2 == '\n' && prev1 == '\r' && cur == '\n') break;
                prev3 = prev2; prev2 = prev1; prev1 = cur;
                if (head.size() > 16384) return;
            }
            String[] lines = new String(head.toByteArray(), StandardCharsets.UTF_8).split("\r\n");
            String[] request = lines[0].split(" ");
            String method = request.length > 0 ? request[0] : "GET";
            String path = request.length > 1 ? request[1] : "/";
            int length = 0;
            for (String line : lines) {
                if (line.toLowerCase().startsWith("content-length:")) length = (int) Xtream.num(line.substring(15).trim());
            }
            OutputStream out = s.getOutputStream();
            if ("POST".equals(method) && path.startsWith("/pair") && length > 0 && length < 8192) {
                byte[] body = new byte[length];
                int got = 0;
                while (got < length) {
                    int n = in.read(body, got, length - got);
                    if (n < 0) break;
                    got += n;
                }
                JSONObject o = new JSONObject(new String(body, 0, got, StandardCharsets.UTF_8));
                String error = handler.onCredentials(o.optString("server"), o.optString("username"), o.optString("password"), o.optString("license"));
                JSONObject reply = new JSONObject();
                reply.put("ok", error == null);
                if (error != null) reply.put("error", error);
                respond(out, "application/json", reply.toString());
            } else {
                respond(out, "text/html; charset=utf-8", PAGE);
            }
        } catch (Throwable e) {
            Log.w(Xtream.TAG, "pairing request failed: " + e.getClass().getSimpleName());
        }
    }
    private static void respond(OutputStream out, String type, String content) throws IOException {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        out.write(("HTTP/1.1 200 OK\r\nContent-Type: " + type + "\r\nContent-Length: " + bytes.length
                + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(bytes);
        out.flush();
    }

    private static final String PAGE =
            "<!doctype html><html lang='ar' dir='rtl'><head><meta charset='utf-8'>" +
            "<meta name='viewport' content='width=device-width,initial-scale=1'>" +
            "<title>waled tv VIP - تفعيل الاشتراك</title>" +
            "<style>" +
            "body{margin:0;background:#070d0c;color:#fff;font-family:system-ui,-apple-system,sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;padding:16px}" +
            ".card{background:linear-gradient(145deg,#0d1b18,#08100f);border:1px solid rgba(212,175,55,0.35);border-radius:18px;padding:28px 24px;max-width:400px;width:100%;box-shadow:0 20px 50px rgba(0,0,0,0.75)}" +
            ".logo{text-align:center;font-size:28px;font-weight:800;letter-spacing:1px;margin-bottom:6px;color:#fff}" +
            ".logo span{color:#00c875}.badge{background:#d4af37;color:#000;font-size:11px;padding:2px 6px;border-radius:6px;vertical-align:super;margin-right:4px}" +
            ".sub{text-align:center;color:#9ab0ab;font-size:14px;margin-bottom:24px}" +
            "label{display:block;font-size:13px;color:#d4af37;margin-bottom:6px;font-weight:600}" +
            "input{width:100%;box-sizing:border-box;background:#050908;border:1px solid #1e332e;border-radius:10px;padding:12px 14px;color:#fff;font-size:15px;margin-bottom:16px;outline:none;direction:ltr}" +
            "input:focus{border-color:#00c875}" +
            "button{width:100%;background:linear-gradient(90deg,#00a862,#00c875);color:#fff;border:none;border-radius:12px;padding:14px;font-size:16px;font-weight:700;cursor:pointer;margin-top:4px;box-shadow:0 6px 20px rgba(0,200,117,0.3)}" +
            "button:disabled{opacity:0.6;cursor:not-allowed}" +
            "#msg{margin-top:14px;text-align:center;font-size:14px;min-height:20px}" +
            "</style></head><body>" +
            "<div class='card'>" +
            "<div class='logo'>waled <span>tv</span><span class='badge'>VIP</span></div>" +
            "<div class='sub'>أدخل بيانات الاشتراك لتفعيل الحساب على الشاشة</div>" +
            "<form id='f'>" +
            "<label>رابط السيرفر (Server URL)</label>" +
            "<input id='s' placeholder='http://example.com:8080' required>" +
            "<label>اسم المستخدم (Username)</label>" +
            "<input id='u' placeholder='Username' required>" +
            "<label>كلمة المرور (Password)</label>" +
            "<input id='p' type='password' placeholder='Password' required>" +
            "<label>كود التفعيل السنوي (License Key)</label>" +
            "<input id='l' placeholder='YYYYMMDD-XXXXXXXXXX'>" +
            "<button id='btn' type='submit'>تفعيل الاشتراك الآن</button>" +
            "</form>" +
            "<div id='msg'></div>" +
            "</div>" +
            "<script>" +
            "const f=document.getElementById('f'),m=document.getElementById('msg'),b=document.getElementById('btn');" +
            "const s=document.getElementById('s'),u=document.getElementById('u'),p=document.getElementById('p'),l=document.getElementById('l');" +
            "f.onsubmit=async e=>{e.preventDefault();b.disabled=true;m.style.color='#d4af37';m.textContent='جاري التحقق من البيانات...';" +
            "try{const r=await fetch('/pair',{method:'POST',headers:{'Content-Type':'application/json'}," +
            "body:JSON.stringify({server:s.value.trim(),username:u.value.trim(),password:p.value.trim(),license:l.value.trim()})});" +
            "const j=await r.json();if(j.ok){m.style.color='#00c875';m.textContent='تم الحفظ والتفعيل بنجاح! جاري فتح القنوات...';}" +
            "else{m.style.color='#ff5c5c';m.textContent=j.error||'بيانات الدخول غير صحيحة';b.disabled=false;}}" +
            "catch(err){m.style.color='#ff5c5c';m.textContent='تعذر الاتصال بالشاشة';b.disabled=false;}};" +
            "</script></body></html>";
}

final class Gate {
    private static final String REMOTE_DB_URL = "https://YOUR_https://firebaseio.com";

    final FrameLayout view;
    private final MainActivity app;
    private final PairServer pairServer = new PairServer();
    private final LinearLayout formBox, progressBox;
    private final EditText serverInput, userInput, passInput, licenseInput;
    private int adminTaps;
    private long lastAdminTap;
    private final TextView statusText, loginBtn, progTitle, progSub, retryBtn, pairHint, deviceCodeText;
    private final QrView qrView;
    private final Spinner spinner;
    private volatile boolean pollingRemote;

    Gate(MainActivity activity) {
        this.app = activity;
        view = new FrameLayout(activity);
        view.setBackgroundColor(Ui.BG);
        view.setVisibility(View.GONE);

        android.widget.ImageView loginBgImg = new android.widget.ImageView(activity);
        loginBgImg.setImageResource(R.drawable.login_bg);
        loginBgImg.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
        view.addView(loginBgImg, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(App.dp(16), App.dp(10), App.dp(16), App.dp(10));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(0x55091412);
        cardBg.setCornerRadius(App.dp(16));
        cardBg.setStroke(App.dp(1.5f), Ui.GOLD_DIM);
        card.setBackground(cardBg);

        TextView title = Ui.text(activity, 25f, Ui.GOLD_BRIGHT, Ui.BOLD);
        title.setText("waled tv VIP");
        title.setGravity(Gravity.CENTER);
        title.setPadding(App.dp(12), App.dp(10), App.dp(12), App.dp(12));
        card.addView(title);
        title.setOnClickListener(v -> {
            long now = System.currentTimeMillis();
            if (now - lastAdminTap > 2000L) adminTaps = 0;
            lastAdminTap = now;
            if (++adminTaps >= 7) {
                adminTaps = 0;
                openAdminPinDialog();
            }
        });
        formBox = new LinearLayout(activity);
        formBox.setOrientation(LinearLayout.HORIZONTAL);
        formBox.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout qrCol = new LinearLayout(activity);
        qrCol.setOrientation(LinearLayout.VERTICAL);
        qrCol.setGravity(Gravity.CENTER);
        qrCol.setPadding(App.dp(12), App.dp(12), App.dp(12), App.dp(12));
        GradientDrawable qrBoxBg = new GradientDrawable();
        qrBoxBg.setColor(0x66050A09);
        qrBoxBg.setCornerRadius(App.dp(12));
        qrBoxBg.setStroke(App.dp(1), 0x33D4AF37);
        qrCol.setBackground(qrBoxBg);

        qrView = new QrView(activity);
        qrCol.addView(qrView, new LinearLayout.LayoutParams(App.dp(105), App.dp(105)));

        pairHint = Ui.text(activity, 11.5f, 0xFF00C875, Ui.MED);
        pairHint.setGravity(Gravity.CENTER);
        pairHint.setPadding(0, App.dp(8), 0, App.dp(6));
        qrCol.addView(pairHint);

        deviceCodeText = Ui.text(activity, 13f, Ui.GOLD_BRIGHT, Ui.BOLD);
        deviceCodeText.setText("كود الجهاز: " + getDeviceCode());
        deviceCodeText.setGravity(Gravity.CENTER);
        deviceCodeText.setPadding(App.dp(10), App.dp(4), App.dp(10), App.dp(4));
        GradientDrawable codeBg = new GradientDrawable();
        codeBg.setColor(0xAA000000);
        codeBg.setCornerRadius(App.dp(6));
        deviceCodeText.setBackground(codeBg);
        qrCol.addView(deviceCodeText);

        LinearLayout.LayoutParams qrColLp = new LinearLayout.LayoutParams(App.dp(170), -2);
        qrColLp.rightMargin = App.dp(20);
        formBox.addView(qrCol, qrColLp);

        LinearLayout inputCol = new LinearLayout(activity);
        inputCol.setOrientation(LinearLayout.VERTICAL);

        serverInput = createInput(activity, "رابط السيرفر (http://...)", EditorInfo.TYPE_TEXT_VARIATION_URI);
        userInput = createInput(activity, "اسم المستخدم (Username)", EditorInfo.TYPE_CLASS_TEXT);
        passInput = createInput(activity, "كلمة المرور (Password)", EditorInfo.TYPE_CLASS_TEXT | EditorInfo.TYPE_TEXT_VARIATION_PASSWORD);

        inputCol.addView(serverInput);
        inputCol.addView(userInput);
        inputCol.addView(passInput);
        licenseInput = createInput(activity, "كود التفعيل السنوي (YYYYMMDD-XXXXXXXXXX)", EditorInfo.TYPE_CLASS_TEXT);
        inputCol.addView(licenseInput);
        loginBtn = Ui.text(activity, 15f, 0xFFFFFFFF, Ui.BOLD);
        loginBtn.setText("تسجيل الدخول");
        loginBtn.setGravity(Gravity.CENTER);
        loginBtn.setPadding(0, App.dp(11), 0, App.dp(11));
        loginBtn.setFocusable(true);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(0xFF00A862);
        btnBg.setCornerRadius(App.dp(10));
        loginBtn.setBackground(btnBg);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(-1, -2);
        btnLp.topMargin = App.dp(6);
        inputCol.addView(loginBtn, btnLp);

        statusText = Ui.text(activity, 12.5f, 0xFFFF6B6B, Ui.REG);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(0, App.dp(8), 0, 0);
        inputCol.addView(statusText);

        formBox.addView(inputCol, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(formBox);

        progressBox = new LinearLayout(activity);
        progressBox.setOrientation(LinearLayout.VERTICAL);
        progressBox.setGravity(Gravity.CENTER);
        progressBox.setVisibility(View.GONE);
        progressBox.setPadding(0, App.dp(16), 0, App.dp(8));

        spinner = new Spinner(activity);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(App.dp(40), App.dp(40));
        spLp.gravity = Gravity.CENTER;
        progressBox.addView(spinner, spLp);

        progTitle = Ui.text(activity, 17f, Ui.TEXT, Ui.BOLD);
        progTitle.setGravity(Gravity.CENTER);
        progTitle.setPadding(0, App.dp(14), 0, App.dp(4));
        progressBox.addView(progTitle);

        progSub = Ui.text(activity, 13.5f, Ui.TEXT2, Ui.REG);
        progSub.setGravity(Gravity.CENTER);
        progressBox.addView(progSub);

        retryBtn = Ui.text(activity, 14f, Ui.ON_FOCUS, Ui.BOLD);
        retryBtn.setText("إعادة المحاولة / تعديل البيانات");
        retryBtn.setGravity(Gravity.CENTER);
        retryBtn.setPadding(App.dp(20), App.dp(10), App.dp(20), App.dp(10));
        retryBtn.setFocusable(true);
        retryBtn.setVisibility(View.GONE);
        GradientDrawable retryBg = new GradientDrawable();
        retryBg.setColor(Ui.GOLD);
        retryBg.setCornerRadius(App.dp(8));
        retryBtn.setBackground(retryBg);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(-2, -2);
        rLp.topMargin = App.dp(16);
        progressBox.addView(retryBtn, rLp);

        card.addView(progressBox);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(App.dp(520), -2, Gravity.CENTER);
        cardLp.topMargin = App.dp(8);
        cardLp.bottomMargin = App.dp(8);
        android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(card, cardLp);
        view.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        loginBtn.setOnClickListener(v -> attemptLogin(
                serverInput.getText().toString().trim(),
                userInput.getText().toString().trim(),
                passInput.getText().toString().trim(),
                licenseInput.getText().toString().trim()
        ));

        retryBtn.setOnClickListener(v -> showSignIn());
    }
    private void openAdminPinDialog() {
        final EditText pinBox = new EditText(app);
        pinBox.setHint("أدخل رقم PIN");
        pinBox.setInputType(EditorInfo.TYPE_CLASS_NUMBER | EditorInfo.TYPE_NUMBER_VARIATION_PASSWORD);
        new android.app.AlertDialog.Builder(app)
                .setTitle("وضع الأدمن")
                .setView(pinBox)
                .setPositiveButton("دخول", (d, w) -> {
                    if (License.ADMIN_PIN.equals(pinBox.getText().toString().trim())) {
                        openAdminGeneratorDialog();
                    } else {
                        app.toast("رقم PIN غير صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void openAdminGeneratorDialog() {
        final EditText codeBox = new EditText(app);
        codeBox.setHint("كود جهاز العميل مثل WTV-A1B2C3");
        new android.app.AlertDialog.Builder(app)
                .setTitle("توليد كود تفعيل سنة (365 يومًا)")
                .setView(codeBox)
                .setPositiveButton("توليد كود سنة", (d, w) -> {
                    String client = codeBox.getText().toString().trim();
                    if (client.isEmpty()) {
                        app.toast("اكتب كود جهاز العميل أولًا");
                        return;
                    }
                    String generated = License.generateForDays(client, 365);
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) app.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("license", generated));
                    }
                    new android.app.AlertDialog.Builder(app)
                            .setTitle("تم التوليد والنسخ للحافظة")
                            .setMessage("الجهاز: " + client.toUpperCase(java.util.Locale.US) + "\nالكود: " + generated)
                            .setPositiveButton("موافق", null)
                            .show();
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private String getDeviceCode() {
        String id = Settings.Secure.getString(app.getContentResolver(), Settings.Secure.ANDROID_ID);
        if (id == null || id.length() < 6) id = "WTV123456";
        return "WTV-" + id.substring(0, 6).toUpperCase(java.util.Locale.US);
    }

    private EditText createInput(Context c, String hint, int inputType) {
        EditText et = new EditText(c);
        et.setHint(hint);
        et.setHintTextColor(Ui.TEXT3);
        et.setTextColor(Ui.TEXT);
        et.setTextSize(15.5f);
        et.setInputType(inputType);
        et.setSingleLine(true);
        et.setPadding(App.dp(12), App.dp(10), App.dp(12), App.dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Ui.BG);
        bg.setCornerRadius(App.dp(8));
        bg.setStroke(App.dp(1), Ui.FILL_HI);
        et.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = App.dp(10);
        et.setLayoutParams(lp);
        return et;
    }

    private static String cleanKey(String raw) {
        return (raw == null ? "" : raw)
                .trim()
                .replace(" ", "")
                .replace("\u200F", "")
                .replace("\u200E", "")
                .replace("–", "-")
                .replace("—", "-")
                .toUpperCase(java.util.Locale.US);
    }

    private void attemptLogin(final String server, final String user, final String pass, final String rawLicense) {
        if (server.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            statusText.setText("يرجى إدخال جميع البيانات المطلوبة");
            return;
        }
        if (!License.isValid()) {
            String key = cleanKey(rawLicense);
            if (!License.activate(getDeviceCode(), key)) {
                statusText.setText(License.lastError + " — كود جهازك: " + getDeviceCode());
                return;
            }
        }
        pollingRemote = false;
        showProgress("جاري التحقق من الاشتراك", "يرجى الانتظار...");
        App.net(() -> {
            try {
                final String err = Xtream.signIn(server, user, pass);
                App.main(() -> {
                    if (err == null) {
                        App.prefs.edit()
                                .putString("server", Xtream.normServer(server))
                                .putString("user", user.trim())
                                .putString("pass", pass.trim())
                                .commit();
                        pairServer.stop();
                        app.onSignedIn();
                    } else {
                        showSignIn();
                        statusText.setText(err);
                    }
                });
            } catch (Throwable t) {
                final String ex = "ERROR: " + t.getClass().getSimpleName() + " - " + t.getMessage();
                App.main(() -> {
                    showSignIn();
                    statusText.setText(ex);
                });
            }
        });
    }

    private void startRemotePolling() {
        if (REMOTE_DB_URL.contains("YOUR_")) return;
        pollingRemote = true;
        final String code = getDeviceCode();
        Thread t = new Thread(() -> {
            while (pollingRemote && visible()) {
                try {
                    String json = Xtream.text(REMOTE_DB_URL + "/devices/" + code + ".json", 8000);
                    if (json != null && !json.equals("null") && json.startsWith("{")) {
                        JSONObject o = new JSONObject(json);
                        String s = o.optString("server", "").trim();
                        String u = o.optString("user", "").trim();
                        String p = o.optString("pass", "").trim();
                        String l = o.optString("license", "").trim();
                        if (!s.isEmpty() && !u.isEmpty() && !p.isEmpty()) {
                            pollingRemote = false;
                            App.main(() -> {
                                serverInput.setText(s);
                                userInput.setText(u);
                                passInput.setText(p);
                                if (!l.isEmpty()) licenseInput.setText(l);
                                attemptLogin(s, u, p, l);
                            });
                            return;
                        }
                    }
                } catch (Exception ignored) {}
                try { Thread.sleep(5000); } catch (InterruptedException e) { return; }
            }
        }, "remote-activate");
        t.setDaemon(true);
        t.start();
    }

    void showSignIn() {
        view.setVisibility(View.VISIBLE);
        formBox.setVisibility(View.VISIBLE);
        progressBox.setVisibility(View.GONE);
        spinner.setVisibility(View.GONE);
        statusText.setText("");
        licenseInput.setVisibility(View.VISIBLE);
        serverInput.setText(App.prefs.getString("server", ""));
        userInput.setText(App.prefs.getString("user", ""));
        passInput.setText(App.prefs.getString("pass", ""));
        serverInput.requestFocus();

        String addr = PairServer.address();
        if (addr != null) {
            String url = "http://" + addr.replace("::", ":");
            qrView.setVisibility(View.VISIBLE);
            qrView.setText(url);
            pairHint.setText("امسح الباركود بكاميرا الهاتف\nأو افتح: " + url);
        } else {
            qrView.setVisibility(View.GONE);
            pairHint.setText("أرسل كود الجهاز للدعم للتفعيل عن بُعد");
        }

        pairServer.start((server, user, pass, license) -> {
            final String s = server == null ? "" : server.trim();
            final String u = user == null ? "" : user.trim();
            final String p = pass == null ? "" : pass.trim();
            final String l = cleanKey(license);
            if (s.isEmpty() || u.isEmpty() || p.isEmpty()) {
                return "يرجى إدخال رابط السيرفر واسم المستخدم وكلمة المرور";
            }
            try {
                if (!License.isValid() && !License.activate(getDeviceCode(), l)) {
                    final String why = License.lastError + " — كود الجهاز: " + getDeviceCode();
                    App.main(() -> statusText.setText(why));
                    return why;
                }
                final String err = Xtream.signIn(s, u, p);
                if (err != null) {
                    App.main(() -> statusText.setText(err));
                    return err;
                }
                App.prefs.edit()
                        .putString("server", Xtream.normServer(s))
                        .putString("user", u)
                        .putString("pass", p)
                        .commit();
                App.main(() -> {
                    try {
                        serverInput.setText(Xtream.normServer(s));
                        userInput.setText(u);
                        passInput.setText(p);
                        if (!l.isEmpty()) licenseInput.setText(l);
                        statusText.setText("تم الحفظ بنجاح، جاري فتح القنوات...");
                        pairServer.stop();
                        app.onSignedIn();
                    } catch (Throwable t) {
                        statusText.setText("ERROR: " + t.getClass().getSimpleName() + " - " + t.getMessage());
                    }
                });
                return null;
            } catch (Throwable t) {
                final String ex = "ERROR: " + t.getClass().getSimpleName() + " - " + t.getMessage();
                App.main(() -> statusText.setText(ex));
 return ex;
            }
        });

        startRemotePolling();
    }

    void showProgress(String title, String sub) {
        view.setVisibility(View.VISIBLE);
        formBox.setVisibility(View.GONE);
        progressBox.setVisibility(View.VISIBLE);
        spinner.setVisibility(View.VISIBLE);
        retryBtn.setVisibility(View.GONE);
        progTitle.setText(title);
        progSub.setText(sub);
    }

    void setProgress(String sub) {
        progSub.setText(sub);
    }

    void showFailure(String title, String error) {
        view.setVisibility(View.VISIBLE);
        formBox.setVisibility(View.GONE);
        progressBox.setVisibility(View.VISIBLE);
        spinner.setVisibility(View.GONE);
        retryBtn.setVisibility(View.VISIBLE);
        progTitle.setText(title);
        progSub.setText(error);
        retryBtn.requestFocus();
    }

    void hide() {
        pollingRemote = false;
        pairServer.stop();
        view.setVisibility(View.GONE);
    }

    boolean visible() {
        return view.getVisibility() == View.VISIBLE;
    }
}
