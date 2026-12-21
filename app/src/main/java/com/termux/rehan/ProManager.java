package com.termux.rehan;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ProManager {
    public static final String FIREBASE_DB_URL = "https://rehanalam-eed30-default-rtdb.firebaseio.com";
    public static final String GITHUB_TOOLS_JSON_URL = "https://raw.githubusercontent.com/rehanalam8969208-cloud/zeeshan/main/tools.json";
    public static final String UPI_ID = "8271162035@ybl";
    public static final String PAYEE_NAME = "Rehan Alam";
    public static final String WHATSAPP_NUMBER = "918271162035";

    private static final String PREFS = "rehan_hub_pro_prefs";
    private static final String KEY_EXPIRES_AT = "pro_expires_at";
    private static final String KEY_PLAN = "pro_plan";
    private static final String KEY_TRIAL_USED = "trial_used";

    public static String getDeviceId(Context ctx) {
        String id = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
        return (id == null || id.isEmpty()) ? "unknown_device" : id;
    }

    public static boolean isProActive(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long exp = sp.getLong(KEY_EXPIRES_AT, 0L);
        return exp > System.currentTimeMillis();
    }

    public static long getExpiryTime(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_EXPIRES_AT, 0L);
    }

    public static String getPlanName(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PLAN, "Free");
    }

    public static void savePro(Context ctx, long expiresAtMillis, String planName) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_EXPIRES_AT, expiresAtMillis)
                .putString(KEY_PLAN, planName)
                .apply();
    }

    public static boolean isTrialUsedLocal(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_TRIAL_USED, false);
    }

    public static void markTrialUsedLocal(Context ctx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_TRIAL_USED, true).apply();
    }

    public interface Callback {
        void onResult(boolean success, String message);
    }

    /**
     * Activates a 3-day free trial locked to 1 device via Firebase REST API.
     */
    public static void activateFreeTrial(Context ctx, Callback cb) {
        if (isTrialUsedLocal(ctx)) {
            cb.onResult(false, "Free trial has already been used on this device.");
            return;
        }
        new Thread(() -> {
            try {
                String deviceId = getDeviceId(ctx);
                String trialUrl = FIREBASE_DB_URL + "/trials/" + deviceId + ".json";
                String existing = httpGet(trialUrl);
                if (existing != null && !existing.trim().equals("null") && !existing.trim().isEmpty()) {
                    markTrialUsedLocal(ctx);
                    cb.onResult(false, "Free trial already claimed on this device.");
                    return;
                }
                long now = System.currentTimeMillis();
                long expires = now + (3L * 24L * 60L * 60L * 1000L);
                JSONObject body = new JSONObject();
                body.put("activatedAt", now);
                body.put("expiresAt", expires);
                boolean ok = httpPut(trialUrl, body.toString());
                if (ok) {
                    markTrialUsedLocal(ctx);
                    savePro(ctx, expires, "3-Day Trial");
                    cb.onResult(true, "3-Day Free Trial activated.");
                } else {
                    cb.onResult(false, "Could not connect to server. Please try again.");
                }
            } catch (Exception e) {
                cb.onResult(false, "Error: " + e.getMessage());
            }
        }).start();
    }

    /**
     * Verifies a Pro unlock key from Firebase: /keys/<CODE>.json
     * Expected JSON in Firebase: { "days": 30, "plan": "Monthly", "usedBy": "" }
     */
    public static void verifyUnlockKey(Context ctx, String rawKey, Callback cb) {
        String key = rawKey == null ? "" : rawKey.trim().toUpperCase();
        if (key.isEmpty()) {
            cb.onResult(false, "Please enter a valid unlock key.");
            return;
        }
        new Thread(() -> {
            try {
                String deviceId = getDeviceId(ctx);
                String keyUrl = FIREBASE_DB_URL + "/keys/" + key + ".json";
                String res = httpGet(keyUrl);
                if (res == null || res.trim().equals("null") || res.trim().isEmpty()) {
                    cb.onResult(false, "Invalid unlock key.");
                    return;
                }
                JSONObject obj = new JSONObject(res);
                String usedBy = obj.optString("usedBy", "");
                if (!usedBy.isEmpty() && !usedBy.equals(deviceId)) {
                    cb.onResult(false, "This key is already bound to another device.");
                    return;
                }
                int days = obj.optInt("days", 30);
                String plan = obj.optString("plan", days + " Days Pro");
                long expires = System.currentTimeMillis() + (days * 24L * 60L * 60L * 1000L);
                obj.put("usedBy", deviceId);
                obj.put("activatedAt", System.currentTimeMillis());
                obj.put("expiresAt", expires);
                boolean saved = httpPut(keyUrl, obj.toString());
                if (saved) {
                    savePro(ctx, expires, plan);
                    cb.onResult(true, plan + " unlocked successfully.");
                } else {
                    cb.onResult(false, "Failed to update key status.");
                }
            } catch (Exception e) {
                cb.onResult(false, "Network error: " + e.getMessage());
            }
        }).start();
    }

    public static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) return null;
        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        conn.disconnect();
        return sb.toString();
    }

    public static boolean httpPut(String urlStr, String jsonBody) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("PUT");
        conn.setDoOutput(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }
        int code = conn.getResponseCode();
        conn.disconnect();
        return code >= 200 && code < 300;
    }
}
