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

    static String generateForDays(String deviceCode, int days) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, days);
        String expStr = new SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.getTime());
        return generate(deviceCode, expStr);
    }

    static String generate(String deviceCode, String yyyyMMdd) {
        String cleanDev = deviceCode == null ? "" : deviceCode.trim().toUpperCase(Locale.US);
        String cleanExp = yyyyMMdd == null ? "" : yyyyMMdd.trim();
        return cleanExp + "-" + sign(cleanDev + "|" + cleanExp);
    }

    static boolean activate(String deviceCode, String inputCode) {
        if (inputCode == null) return false;
        String clean = inputCode.trim().toUpperCase(Locale.US);
        String[] parts = clean.split("-");
        if (parts.length != 2 || parts[0].length() != 8) return false;

        String expStr = parts[0];
        if (!generate(deviceCode, expStr).equals(clean)) return false;

        long now = System.currentTimeMillis();
        long expMillis = parseEndOfDay(expStr);
        if (expMillis <= now) return false;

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
