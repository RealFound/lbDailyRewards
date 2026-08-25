package lbdev.lbdailyrewards.util;

import lbdev.lbdailyrewards.LbDailyRewards;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class TimeUtil {

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private TimeUtil() {}

    public static ZoneId getConfiguredZone() {
        String tz = LbDailyRewards.getInstance().getConfig().getString("settings.timezone", "Europe/Istanbul");
        try {
            return ZoneId.of(tz);
        } catch (Exception e) {
            LbDailyRewards.getInstance().getLogger().warning("Gecersiz timezone: " + tz);
            return ZoneId.of("Europe/Istanbul");
        }
    }

    public static long getCurrentTimeMillis() {
        return System.currentTimeMillis();
    }

    public static ZonedDateTime getCurrentTime() {
        return ZonedDateTime.now(getConfiguredZone());
    }

    public static Instant getExpiry(long startMillis, int windowHours) {
        return Instant.ofEpochMilli(startMillis).plusSeconds(windowHours * 3600L);
    }

    public static boolean isExpired(long startMillis, int windowHours) {
        if (startMillis == 0L) return false;
        return Instant.now().isAfter(getExpiry(startMillis, windowHours));
    }

    public static long getRemainingMillis(long startMillis, int windowHours) {
        if (startMillis == 0L) return Long.MAX_VALUE;
        long expiry = startMillis + (windowHours * 3600L * 1000L);
        long remaining = expiry - System.currentTimeMillis();
        return Math.max(0L, remaining);
    }

    public static String formatDuration(long millis) {
        if (millis <= 0) return "0 saniye";
        if (millis == Long.MAX_VALUE) return "∞";

        long totalSeconds = millis / 1000L;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        if (hours > 0 && minutes > 0) return hours + " saat " + minutes + " dakika";
        if (hours > 0) return hours + " saat";
        if (minutes > 0 && seconds > 0) return minutes + " dakika " + seconds + " saniye";
        if (minutes > 0) return minutes + " dakika";
        return seconds + " saniye";
    }

    public static String formatTimestamp(long epochMillis) {
        if (epochMillis == 0L) return "Hic";
        ZonedDateTime dt = Instant.ofEpochMilli(epochMillis).atZone(getConfiguredZone());
        return dt.format(DISPLAY_FORMAT);
    }
}
