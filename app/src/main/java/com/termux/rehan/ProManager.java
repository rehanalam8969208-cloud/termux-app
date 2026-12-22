package com.termux.rehan;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ProManager {
    public static final String FIREBASE_DB_URL = "https://rehanalam-eed30-default-rtdb.asia-southeast1.firebasedatabase.app";
    public static final String GITHUB_TOOLS_DIR_API = "https://api.github.com/repos/rehanalam8969208-cloud/zeeshan/contents/tools";
    public static final String GITHUB_TOOLS_JSON_URL = "https://raw.githubusercontent.com/rehanalam8969208-cloud/zeeshan/main/tools.json";
    public static final String UPI_ID = "8271162035@ybl";
    public static final String PAYEE_NAME = "Rehan Alam";
    public static final String WHATSAPP_NUMBER = "918271162035";

    private static final String PREFS = "rehan_hub_pro_prefs";
    private static final String KEY_EXPIRES_AT = "pro_expires_at";
    private static final String KEY_PLAN = "pro_plan";
    private static final String KEY_TRIAL_USED = "trial_used";
    private static final String KEY_FIRST_SEEN = "first_seen_ts";
    private static final String KEY_TOOLS_CACHE = "cached_tools_json";
    private static final String KEY_LAST_BROADCAST_ID = "last_seen_broadcast_id";
    private static final String PREFIX_TOOL_INSTALLED = "tool_installed_";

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
        registerUserPing(ctx);
    }

    public static boolean isTrialUsedLocal(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_TRIAL_USED, false);
    }

    public static void markTrialUsedLocal(Context ctx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_TRIAL_USED, true).apply();
    }

    public static String getCachedToolsJson(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TOOLS_CACHE, "");
    }

    public static void saveCachedToolsJson(Context ctx, String json) {
        if (json == null) return;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_TOOLS_CACHE, json).apply();
    }

    /**
     * Reads every individual .json file inside zeeshan/tools/ directly via GitHub API
     * (no GitHub Actions required) and merges them with tools.json fallback/extras.
     */
    public static String fetchAllToolsJson() {
        JSONArray merged = new JSONArray();
        Set<String> seenIds = new HashSet<>();

        // 1. Load individual JSON files from zeeshan/tools/ folder
        try {
            String dirListing = httpGet(GITHUB_TOOLS_DIR_API);
            if (dirListing != null && dirListing.trim().startsWith("[")) {
                JSONArray files = new JSONArray(dirListing);
                for (int i = 0; i < files.length(); i++) {
                    JSONObject fObj = files.optJSONObject(i);
                    if (fObj == null) continue;
                    String fName = fObj.optString("name", "");
                    String dlUrl = fObj.optString("download_url", "");
                    if (!fName.toLowerCase(Locale.US).endsWith(".json") || dlUrl.isEmpty()) continue;
                    try {
                        String raw = httpGet(dlUrl);
                        if (raw != null) appendToolsFromRawJson(raw.trim(), merged, seenIds);
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }

        // 2. Also load root tools.json (adds any tools not already in tools/ folder, and acts as fallback)
        try {
            String rootJson = httpGet(GITHUB_TOOLS_JSON_URL);
            if (rootJson != null) {
                appendToolsFromRawJson(rootJson.trim(), merged, seenIds);
            }
        } catch (Exception ignored) {
        }

        return merged.length() > 0 ? merged.toString() : null;
    }

    private static void appendToolsFromRawJson(String raw, JSONArray target, Set<String> seenIds) {
        if (raw == null || raw.isEmpty()) return;
        try {
            if (raw.startsWith("[")) {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.optJSONObject(i);
                    addUniqueTool(obj, target, seenIds);
                }
            } else if (raw.startsWith("{")) {
                JSONObject obj = new JSONObject(raw);
                addUniqueTool(obj, target, seenIds);
            }
        } catch (Exception ignored) {
        }
    }

    private static void addUniqueTool(JSONObject obj, JSONArray target, Set<String> seenIds) {
        if (obj == null) return;
        String key = obj.optString("id", obj.optString("name", "")).trim().toLowerCase(Locale.US);
        if (key.isEmpty()) return;
        if (seenIds.add(key)) {
            target.put(obj);
        }
    }

    public static void prefetchToolsSilently(Context ctx) {
        final Context appCtx = ctx.getApplicationContext();
        new Thread(() -> {
            try {
                String json = fetchAllToolsJson();
                if (json != null && !json.trim().isEmpty()) {
                    new JSONArray(json);
                    String old = getCachedToolsJson(appCtx);
                    if (!json.trim().equals(old.trim())) {
                        saveCachedToolsJson(appCtx, json);
                    }
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    public static boolean isToolInstalled(Context ctx, String toolId, String checkPath) {
        if (checkPath != null && !checkPath.trim().isEmpty()) {
            String p = checkPath.trim();
            if (p.startsWith("~/")) {
                p = "/data/data/" + ctx.getPackageName() + "/files/home/" + p.substring(2);
            } else if (p.startsWith("$PREFIX/")) {
                p = "/data/data/" + ctx.getPackageName() + "/files/usr/" + p.substring(8);
            }
            if (new File(p).exists()) return true;
        }
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(PREFIX_TOOL_INSTALLED + toolId, false);
    }

    public static void markToolInstalled(Context ctx, String toolId, boolean installed) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREFIX_TOOL_INSTALLED + toolId, installed)
                .apply();
    }

    public interface Callback {
        void onResult(boolean success, String message);
    }

    public static class AdminStats {
        public int totalUsers;
        public int activeToday;
        public int activeNow;
        public int proUsers;
        public List<String> recentKeys = new ArrayList<>();
    }

    public interface StatsCallback {
        void onStats(AdminStats stats, String error);
    }

    public static void registerUserPing(Context ctx) {
        final Context appCtx = ctx.getApplicationContext();
        new Thread(() -> {
            try {
                SharedPreferences sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                long now = System.currentTimeMillis();
                long firstSeen = sp.getLong(KEY_FIRST_SEEN, 0L);
                if (firstSeen == 0L) {
                    firstSeen = now;
                    sp.edit().putLong(KEY_FIRST_SEEN, firstSeen).apply();
                }
                String deviceId = getDeviceId(appCtx);
                JSONObject body = new JSONObject();
                body.put("model", Build.MANUFACTURER + " " + Build.MODEL);
                body.put("android", Build.VERSION.RELEASE);
                body.put("firstSeen", firstSeen);
                body.put("lastSeen", now);
                body.put("pro", isProActive(appCtx));
                body.put("plan", getPlanName(appCtx));
                body.put("expiresAt", getExpiryTime(appCtx));
                httpPut(FIREBASE_DB_URL + "/users/" + deviceId + ".json", body.toString());
            } catch (Exception ignored) {
            }
        }).start();
    }

    public static void checkBroadcastPopup(final Activity activity) {
        if (activity == null) return;
        new Thread(() -> {
            try {
                String res = httpGet(FIREBASE_DB_URL + "/broadcast.json");
                if (res == null || res.trim().isEmpty() || res.trim().equals("null")) return;
                JSONObject obj = new JSONObject(res);
                boolean active = obj.optBoolean("active", false);
                if (!active) return;

                String id = obj.optString("id", "");
                String title = obj.optString("title", "Announcement");
                String message = obj.optString("message", "");
                String link = obj.optString("link", "").trim();
                if (message.isEmpty()) return;

                SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                String lastSeenId = sp.getString(KEY_LAST_BROADCAST_ID, "");
                if (!id.isEmpty() && id.equals(lastSeenId)) return;

                activity.runOnUiThread(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    showBroadcastDialog(activity, id, title, message, link);
                });
            } catch (Exception ignored) {
            }
        }).start();
    }

    private static void showBroadcastDialog(Activity activity, String id, String title, String message, String link) {
        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(true);

        int pad = dp(activity, 20);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF50B1220);
        bg.setCornerRadius(dp(activity, 18));
        bg.setStroke(dp(activity, 1), 0x6600E5FF);
        root.setBackground(bg);

        TextView tvTag = new TextView(activity);
        tvTag.setText("REHAN HUB NOTICE");
        tvTag.setTextColor(0xFF00E5FF);
        tvTag.setTextSize(10f);
        tvTag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        root.addView(tvTag);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(title);
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(18f);
        tvTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvTitle.setPadding(0, dp(activity, 6), 0, dp(activity, 10));
        root.addView(tvTitle);

        TextView tvMsg = new TextView(activity);
        tvMsg.setText(message);
        tvMsg.setTextColor(0xFFD1D5DB);
        tvMsg.setTextSize(14f);
        tvMsg.setPadding(0, 0, 0, dp(activity, 18));
        root.addView(tvMsg);

        LinearLayout btnRow = new LinearLayout(activity);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END);

        if (!link.isEmpty()) {
            Button btnLink = new Button(activity);
            btnLink.setText("Open Link");
            btnLink.setAllCaps(false);
            btnLink.setTextColor(0xFFFFFFFF);
            GradientDrawable linkBg = new GradientDrawable();
            linkBg.setColor(0xFF2563EB);
            linkBg.setCornerRadius(dp(activity, 10));
            btnLink.setBackground(linkBg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 40));
            lp.setMargins(0, 0, dp(activity, 10), 0);
            btnLink.setLayoutParams(lp);
            btnLink.setPadding(dp(activity, 14), 0, dp(activity, 14), 0);
            btnLink.setOnClickListener(v -> {
                activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit().putString(KEY_LAST_BROADCAST_ID, id).apply();
                dialog.dismiss();
                try {
                    activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
                } catch (Exception e) {
                    Toast.makeText(activity, "Invalid link", Toast.LENGTH_SHORT).show();
                }
            });
            btnRow.addView(btnLink);
        }

        Button btnOk = new Button(activity);
        btnOk.setText("OK");
        btnOk.setAllCaps(false);
        btnOk.setTextColor(0xFF04101C);
        btnOk.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        GradientDrawable okBg = new GradientDrawable();
        okBg.setColor(0xFF00E5FF);
        okBg.setCornerRadius(dp(activity, 10));
        btnOk.setBackground(okBg);
        btnOk.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 40)));
        btnOk.setPadding(dp(activity, 20), 0, dp(activity, 20), 0);
        btnOk.setOnClickListener(v -> {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY_LAST_BROADCAST_ID, id).apply();
            dialog.dismiss();
        });
        btnRow.addView(btnOk);

        root.addView(btnRow);
        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(activity.getResources().getDisplayMetrics().widthPixels - dp(activity, 40),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    public static void fetchAdminStats(StatsCallback cb) {
        new Thread(() -> {
            try {
                AdminStats stats = new AdminStats();
                long now = System.currentTimeMillis();
                long dayMs = 24L * 60L * 60L * 1000L;
                long onlineMs = 15L * 60L * 1000L;

                String usersRes = httpGet(FIREBASE_DB_URL + "/users.json");
                if (usersRes != null && !usersRes.trim().isEmpty() && !usersRes.trim().equals("null")) {
                    JSONObject usersObj = new JSONObject(usersRes);
                    Iterator<String> it = usersObj.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        JSONObject u = usersObj.optJSONObject(k);
                        if (u == null) continue;
                        stats.totalUsers++;
                        long lastSeen = u.optLong("lastSeen", 0L);
                        if (now - lastSeen <= dayMs) stats.activeToday++;
                        if (now - lastSeen <= onlineMs) stats.activeNow++;
                        long exp = u.optLong("expiresAt", 0L);
                        if (exp > now) stats.proUsers++;
                    }
                }

                String keysRes = httpGet(FIREBASE_DB_URL + "/keys.json");
                if (keysRes != null && !keysRes.trim().isEmpty() && !keysRes.trim().equals("null")) {
                    JSONObject keysObj = new JSONObject(keysRes);
                    Iterator<String> it = keysObj.keys();
                    while (it.hasNext()) {
                        String code = it.next();
                        JSONObject kObj = keysObj.optJSONObject(code);
                        if (kObj == null) continue;
                        String plan = kObj.optString("plan", kObj.optInt("days", 30) + "d");
                        String usedBy = kObj.optString("usedBy", "");
                        String status = usedBy.isEmpty() ? "UNUSED" : "USED";
                        stats.recentKeys.add(code + "  •  " + plan + "  [" + status + "]");
                    }
                }
                cb.onStats(stats, null);
            } catch (Exception e) {
                cb.onStats(null, e.getMessage());
            }
        }).start();
    }

    public static void generateAndSaveKey(int days, String planName, Callback cb) {
        new Thread(() -> {
            try {
                String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
                SecureRandom rnd = new SecureRandom();
                StringBuilder code = new StringBuilder("RHN-");
                for (int i = 0; i < 4; i++) code.append(chars.charAt(rnd.nextInt(chars.length())));
                code.append("-");
                for (int i = 0; i < 4; i++) code.append(chars.charAt(rnd.nextInt(chars.length())));
                String finalKey = code.toString();

                JSONObject body = new JSONObject();
                body.put("days", days);
                body.put("plan", planName);
                body.put("usedBy", "");
                body.put("createdAt", System.currentTimeMillis());

                boolean ok = httpPut(FIREBASE_DB_URL + "/keys/" + finalKey + ".json", body.toString());
                if (ok) {
                    cb.onResult(true, finalKey);
                } else {
                    cb.onResult(false, "Firebase save failed");
                }
            } catch (Exception e) {
                cb.onResult(false, "Error: " + e.getMessage());
            }
        }).start();
    }

    public static void sendBroadcastPopup(boolean active, String title, String message, String link, Callback cb) {
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("id", String.valueOf(System.currentTimeMillis()));
                body.put("active", active);
                body.put("title", title == null ? "" : title.trim());
                body.put("message", message == null ? "" : message.trim());
                body.put("link", link == null ? "" : link.trim());
                boolean ok = httpPut(FIREBASE_DB_URL + "/broadcast.json", body.toString());
                cb.onResult(ok, ok ? (active ? "Pop-up sent to all users!" : "Pop-up turned OFF.") : "Failed to update Firebase.");
            } catch (Exception e) {
                cb.onResult(false, "Error: " + e.getMessage());
            }
        }).start();
    }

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

    public static void verifyUnlockKey(Context ctx, String rawKey, Callback cb) {
        String key = rawKey == null ? "" : rawKey.trim().toUpperCase(Locale.US);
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
        String currentUrl = urlStr;
        for (int i = 0; i < 3; i++) {
            HttpURLConnection conn = (HttpURLConnection) new URL(currentUrl).openConnection();
            conn.setRequestMethod("GET");
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "RehanHub-Android");
            if (currentUrl.contains("api.github.com")) {
                conn.setRequestProperty("Accept", "application/vnd.github.v3+json");
            }
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 307 || code == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null || loc.isEmpty()) return null;
                currentUrl = loc;
                continue;
            }
            if (code < 200 || code >= 300) {
                conn.disconnect();
                return null;
            }
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            conn.disconnect();
            return sb.toString();
        }
        return null;
    }

    public static boolean httpPut(String urlStr, String jsonBody) throws Exception {
        String currentUrl = urlStr;
        for (int i = 0; i < 3; i++) {
            HttpURLConnection conn = (HttpURLConnection) new URL(currentUrl).openConnection();
            conn.setRequestMethod("PUT");
            conn.setInstanceFollowRedirects(false);
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "RehanHub-Android");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }
            int code = conn.getResponseCode();
            conn.disconnect();
            if (code == 301 || code == 302 || code == 307 || code == 308) {
                String loc = conn.getHeaderField("Location");
                if (loc == null || loc.isEmpty()) return false;
                currentUrl = loc;
                continue;
            }
            return code >= 200 && code < 300;
        }
        return false;
    }

    private static int dp(Context ctx, int val) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }
}
