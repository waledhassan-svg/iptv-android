package tv.iptv.player;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

final class License {
    private static final String SECRET = "WALED_PRIVATE_KEY_2026_CHANGE_ME";
    static final String ADMIN_PIN = "19101979";
    static volatile String lastError = "";

    static String normalizeDevice(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toUpperCase(Locale.US)
                .replace(" ", "")
                .replace("–", "-")
                .replace("—", "-");
        if (s.startsWith("WTV") && !s.startsWith("WTV-") && s.length() > 3) {
            s = "WTV-" + s.substring(3);
        } else if (!s.isEmpty() && !s.startsWith("WTV-")) {
            s = "WTV-" + s;
        }
        return s;
    }

    static String generateForDays(String deviceCode, int days) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, days);
        String expStr = new SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.getTime());
        return generate(deviceCode, expStr);
    }

    static String generate(String deviceCode, String yyyyMMdd) {
        String cleanDev = normalizeDevice(deviceCode);
        String cleanExp = yyyyMMdd == null ? "" : yyyyMMdd.trim();
        return cleanExp + "-" + sign(cleanDev + "|" + cleanExp);
    }

    static boolean activate(String deviceCode, String inputCode) {
        lastError = "";
        if (inputCode == null) {
            lastError = "الكود فارغ";
            return false;
        }
        String clean = inputCode.trim().toUpperCase(Locale.US)
                .replace(" ", "")
                .replace("\u200F", "")
                .replace("\u200E", "")
                .replace("–", "-")
                .replace("—", "-");
        String[] parts = clean.split("-");
        if (parts.length != 2 || parts[0].length() != 8) {
            lastError = "صيغة الكود غير صحيحة";
            return false;
        }

        String expStr = parts[0];
        String expected = generate(deviceCode, expStr);
        if (!expected.equals(clean)) {
            lastError = "الكود لا يطابق هذا الجهاز";
            return false;
        }

        long now = System.currentTimeMillis();
        long expMillis = parseEndOfDay(expStr);
        if (expMillis <= now) {
            String today = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(now));
            lastError = "تاريخ الشاشة غير مضبوط (" + today + ")";
            return false;
        }

        App.prefs.edit()
                .putLong("license_exp", expMillis)
                .putLong("license_last_seen", now)
                .apply();
        return true;
    }

    static boolean isValid() {
        long exp = App.prefs.getLong("license_exp", 0L);
        if (exp <= 0L) return false;
        long now = System.currentTimeMillis();
        long lastSeen = App.prefs.getLong("license_last_seen", 0L);
        if (now + 3600000L < lastSeen) return false;
        if (now > lastSeen) App.prefs.edit().putLong("license_last_seen", now).apply();
        return exp > now;
    }

    static String expiryLabel() {
        long exp = App.prefs.getLong("license_exp", 0L);
        if (exp <= 0L) return "";
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(exp));
    }

    private static long parseEndOfDay(String yyyyMMdd) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
            f.setLenient(false);
            Date d = f.parse(yyyyMMdd + "235959");
            return d == null ? 0L : d.getTime();
        } catch (Exception e) {
            return 0L;
        }
    }

    private static String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 5; i++) {
                sb.append(String.format(Locale.US, "%02X", hash[i] & 0xFF));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
