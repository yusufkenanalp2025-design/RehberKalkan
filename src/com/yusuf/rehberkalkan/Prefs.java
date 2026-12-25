package com.yusuf.rehberkalkan;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Prefs {

    private static final String PREF_NAME = "rehber_kalkan_prefs";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_PAUSED_UNTIL = "paused_until";
    private static final String KEY_ALLOW_REPEAT = "allow_repeat";
    private static final String KEY_WHITELIST = "whitelist";
    private static final String KEY_HISTORY = "history_json";
    private static final String KEY_LAST_REJECT_PREFIX = "last_rej_";

    public static final long REPEAT_WINDOW_MS = 3L * 60L * 1000L; // 3 dakika
    public static final long PAUSE_DURATION_MS = 60L * 60L * 1000L; // 1 saat
    private static final int MAX_HISTORY = 100;

    private Prefs() {}

    public static class RejectedCall {
        public final String number;
        public final long timestamp;

        public RejectedCall(String number, long timestamp) {
            this.number = number;
            this.timestamp = timestamp;
        }
    }

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context ctx) {
        return sp(ctx).getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(Context ctx, boolean enabled) {
        sp(ctx).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static long getPausedUntil(Context ctx) {
        return sp(ctx).getLong(KEY_PAUSED_UNTIL, 0L);
    }

    public static boolean isPaused(Context ctx) {
        return getPausedUntil(ctx) > System.currentTimeMillis();
    }

    public static void pauseForOneHour(Context ctx) {
        sp(ctx).edit().putLong(KEY_PAUSED_UNTIL, System.currentTimeMillis() + PAUSE_DURATION_MS).apply();
    }

    public static void clearPause(Context ctx) {
        sp(ctx).edit().putLong(KEY_PAUSED_UNTIL, 0L).apply();
    }

    public static boolean isAllowRepeatCallers(Context ctx) {
        return sp(ctx).getBoolean(KEY_ALLOW_REPEAT, true);
    }

    public static void setAllowRepeatCallers(Context ctx, boolean allow) {
        sp(ctx).edit().putBoolean(KEY_ALLOW_REPEAT, allow).apply();
    }

    /**
     * Telefon numarasini karsilastirma icin sadece rakamlara indirger.
     * Turkiye numaralari (+90 5xx / 05xx / 5xx) icin son 10 haneyi kullanir.
     */
    public static String normalizeNumber(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() > 10) {
            return digits.substring(digits.length() - 10);
        }
        return digits;
    }

    public static Set<String> getWhitelist(Context ctx) {
        Set<String> stored = sp(ctx).getStringSet(KEY_WHITELIST, null);
        return stored == null ? new HashSet<String>() : new HashSet<String>(stored);
    }

    public static boolean isWhitelisted(Context ctx, String rawNumber) {
        String norm = normalizeNumber(rawNumber);
        if (norm.isEmpty()) return false;
        Set<String> list = getWhitelist(ctx);
        for (String item : list) {
            if (norm.equals(normalizeNumber(item))) {
                return true;
            }
        }
        return false;
    }

    public static void addToWhitelist(Context ctx, String rawNumber) {
        if (rawNumber == null || rawNumber.trim().isEmpty()) return;
        String clean = rawNumber.trim();
        Set<String> list = getWhitelist(ctx);
        // Ayni normalize numara varsa tekrar ekleme
        String norm = normalizeNumber(clean);
        for (String existing : list) {
            if (!norm.isEmpty() && norm.equals(normalizeNumber(existing))) {
                return;
            }
        }
        list.add(clean);
        sp(ctx).edit().putStringSet(KEY_WHITELIST, list).apply();
    }

    public static void removeFromWhitelist(Context ctx, String entry) {
        Set<String> list = getWhitelist(ctx);
        list.remove(entry);
        sp(ctx).edit().putStringSet(KEY_WHITELIST, list).apply();
    }

    public static boolean wasRejectedRecently(Context ctx, String rawNumber) {
        String norm = normalizeNumber(rawNumber);
        if (norm.isEmpty()) return false;
        long last = sp(ctx).getLong(KEY_LAST_REJECT_PREFIX + norm, 0L);
        if (last <= 0L) return false;
        long elapsed = System.currentTimeMillis() - last;
        if (elapsed >= 0L && elapsed <= REPEAT_WINDOW_MS) {
            // Ikinci aramaya izin verildi, kaydi sifirla
            sp(ctx).edit().remove(KEY_LAST_REJECT_PREFIX + norm).apply();
            return true;
        }
        return false;
    }

    public static void markRejectedNow(Context ctx, String rawNumber) {
        String norm = normalizeNumber(rawNumber);
        if (norm.isEmpty()) return;
        sp(ctx).edit().putLong(KEY_LAST_REJECT_PREFIX + norm, System.currentTimeMillis()).apply();
    }

    public static void addRejectedCall(Context ctx, String displayNumber, long timestamp) {
        try {
            String json = sp(ctx).getString(KEY_HISTORY, "[]");
            JSONArray oldArr = new JSONArray(json);
            JSONArray newArr = new JSONArray();

            JSONObject entry = new JSONObject();
            entry.put("number", displayNumber);
            entry.put("ts", timestamp);
            newArr.put(entry);

            int limit = Math.min(oldArr.length(), MAX_HISTORY - 1);
            for (int i = 0; i < limit; i++) {
                newArr.put(oldArr.getJSONObject(i));
            }
            sp(ctx).edit().putString(KEY_HISTORY, newArr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static List<RejectedCall> getRejectedCalls(Context ctx) {
        List<RejectedCall> result = new ArrayList<>();
        try {
            String json = sp(ctx).getString(KEY_HISTORY, "[]");
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                result.add(new RejectedCall(o.optString("number", "Bilinmeyen"), o.optLong("ts", 0L)));
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public static void clearHistory(Context ctx) {
        sp(ctx).edit().putString(KEY_HISTORY, "[]").apply();
    }
}
