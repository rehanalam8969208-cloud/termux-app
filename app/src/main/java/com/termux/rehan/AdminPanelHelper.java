package com.termux.rehan;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.net.URLEncoder;

public class AdminPanelHelper {

    public static void showPasswordDialog(Activity activity) {
        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(activity, 20);
        root.setPadding(p, p, p, p);
        root.setBackground(makeBox(0xF50B1220, 0x6600E5FF, dp(activity, 16)));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText("Admin Access");
        tvTitle.setTextColor(0xFF00E5FF);
        tvTitle.setTextSize(17f);
        tvTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        root.addView(tvTitle);

        EditText etPass = new EditText(activity);
        etPass.setHint("Password daalein...");
        etPass.setHintTextColor(0xFF64748B);
        etPass.setTextColor(0xFFFFFFFF);
        etPass.setTextSize(14f);
        etPass.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        etPass.setBackground(makeBox(0xFF161F33, 0x4438BDF8, dp(activity, 10)));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etLp.setMargins(0, dp(activity, 14), 0, dp(activity, 16));
        etPass.setLayoutParams(etLp);
        root.addView(etPass);

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END);

        Button btnCancel = makeBtn(activity, "Cancel", 0xFF1E293B, 0xFFE2E8F0);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 40));
        cLp.setMargins(0, 0, dp(activity, 10), 0);
        btnCancel.setLayoutParams(cLp);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        row.addView(btnCancel);

        Button btnOpen = makeBtn(activity, "Unlock", 0xFF00E5FF, 0xFF04101C);
        btnOpen.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 40)));
        btnOpen.setOnClickListener(v -> {
            String pass = etPass.getText().toString().trim();
            if (pass.equals("रेहान भाई") || pass.equalsIgnoreCase("rehan bhai")) {
                dialog.dismiss();
                showAdminPanel(activity);
            } else {
                Toast.makeText(activity, "Galat password!", Toast.LENGTH_SHORT).show();
            }
        });
        row.addView(btnOpen);

        root.addView(row);
        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(activity.getResources().getDisplayMetrics().widthPixels - dp(activity, 44),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    public static void showAdminPanel(Activity activity) {
        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        ScrollView scroll = new ScrollView(activity);
        scroll.setBackground(makeBox(0xF8070D19, 0x6600E5FF, dp(activity, 18)));

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(activity, 18);
        root.setPadding(p, p, p, p);
        scroll.addView(root);

        // Header
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvHead = new TextView(activity);
        tvHead.setText("REHAN ADMIN PANEL");
        tvHead.setTextColor(0xFF00E5FF);
        tvHead.setTextSize(16f);
        tvHead.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvHead.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(tvHead);

        Button btnClose = makeBtn(activity, "Close", 0xFF334155, 0xFFFFFFFF);
        btnClose.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 36)));
        btnClose.setOnClickListener(v -> dialog.dismiss());
        header.addView(btnClose);
        root.addView(header);

        // --- SECTION 1: LIVE USERS ---
        LinearLayout cardUsers = makeCard(activity);
        TextView tvUsersLabel = makeSectionTitle(activity, "1. LIVE APP USERS");
        cardUsers.addView(tvUsersLabel);

        TextView tvStats = new TextView(activity);
        tvStats.setText("Loading live users...");
        tvStats.setTextColor(0xFFE6EDF3);
        tvStats.setTextSize(13f);
        tvStats.setTypeface(Typeface.MONOSPACE);
        tvStats.setPadding(0, dp(activity, 8), 0, dp(activity, 10));
        cardUsers.addView(tvStats);

        TextView tvRecentKeys = new TextView(activity);
        tvRecentKeys.setTextColor(0xFF94A3B8);
        tvRecentKeys.setTextSize(11f);
        tvRecentKeys.setTypeface(Typeface.MONOSPACE);
        tvRecentKeys.setPadding(0, 0, 0, dp(activity, 10));
        cardUsers.addView(tvRecentKeys);

        Button btnRefreshStats = makeBtn(activity, "Refresh Live Stats", 0xFF0EA5E9, 0xFFFFFFFF);
        btnRefreshStats.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 40)));
        Runnable loadStats = () -> {
            tvStats.setText("Fetching from Firebase...");
            ProManager.fetchAdminStats((stats, err) -> activity.runOnUiThread(() -> {
                if (stats == null) {
                    tvStats.setText("Error: " + err);
                    return;
                }
                tvStats.setText(
                        "Total Users   : " + stats.totalUsers + "\n" +
                        "Active Today  : " + stats.activeToday + "\n" +
                        "Online (15m)  : " + stats.activeNow + "\n" +
                        "Pro / Trial   : " + stats.proUsers
                );
                if (stats.recentKeys.isEmpty()) {
                    tvRecentKeys.setText("Keys: No keys generated yet.");
                } else {
                    StringBuilder sb = new StringBuilder("Saved Keys (" + stats.recentKeys.size() + "):\n");
                    int limit = Math.min(8, stats.recentKeys.size());
                    for (int i = 0; i < limit; i++) {
                        sb.append("• ").append(stats.recentKeys.get(i)).append("\n");
                    }
                    tvRecentKeys.setText(sb.toString().trim());
                }
            }));
        };
        btnRefreshStats.setOnClickListener(v -> loadStats.run());
        cardUsers.addView(btnRefreshStats);
        root.addView(cardUsers);

        // --- SECTION 2: PRO KEY GENERATOR ---
        LinearLayout cardKey = makeCard(activity);
        cardKey.addView(makeSectionTitle(activity, "2. GENERATE PRO KEY (ID)"));

        EditText etDays = makeInput(activity, "Days (e.g. 30)", true);
        etDays.setText("30");
        cardKey.addView(etDays);

        EditText etPlan = makeInput(activity, "Plan Name (e.g. Monthly Pro)", false);
        etPlan.setText("Monthly Pro");
        cardKey.addView(etPlan);

        LinearLayout presetRow = new LinearLayout(activity);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prLp.setMargins(0, 0, 0, dp(activity, 10));
        presetRow.setLayoutParams(prLp);

        Button b30 = makeBtn(activity, "30d", 0xFF1E293B, 0xFF00E5FF);
        Button b90 = makeBtn(activity, "90d", 0xFF1E293B, 0xFF00E5FF);
        Button b365 = makeBtn(activity, "365d", 0xFF1E293B, 0xFF00E5FF);
        LinearLayout.LayoutParams pBtnLp = new LinearLayout.LayoutParams(0, dp(activity, 36), 1f);
        pBtnLp.setMargins(dp(activity, 3), 0, dp(activity, 3), 0);
        b30.setLayoutParams(pBtnLp);
        b90.setLayoutParams(pBtnLp);
        b365.setLayoutParams(pBtnLp);
        b30.setOnClickListener(v -> { etDays.setText("30"); etPlan.setText("Monthly Pro"); });
        b90.setOnClickListener(v -> { etDays.setText("90"); etPlan.setText("3 Months Pro"); });
        b365.setOnClickListener(v -> { etDays.setText("365"); etPlan.setText("1 Year Pro"); });
        presetRow.addView(b30);
        presetRow.addView(b90);
        presetRow.addView(b365);
        cardKey.addView(presetRow);

        TextView tvGeneratedKey = new TextView(activity);
        tvGeneratedKey.setText("Tap Generate to create & save key");
        tvGeneratedKey.setTextColor(0xFFF59E0B);
        tvGeneratedKey.setTextSize(15f);
        tvGeneratedKey.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvGeneratedKey.setGravity(Gravity.CENTER);
        tvGeneratedKey.setPadding(0, dp(activity, 6), 0, dp(activity, 10));
        cardKey.addView(tvGeneratedKey);

        final String[] lastKey = new String[]{""};
        Button btnGen = makeBtn(activity, "Generate & Save Key", 0xFF16A34A, 0xFFFFFFFF);
        btnGen.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 42)));
        btnGen.setOnClickListener(v -> {
            int days = 30;
            try { days = Integer.parseInt(etDays.getText().toString().trim()); } catch (Exception ignored) {}
            if (days <= 0) days = 30;
            String plan = etPlan.getText().toString().trim();
            if (plan.isEmpty()) plan = days + " Days Pro";
            btnGen.setEnabled(false);
            btnGen.setText("Saving to Firebase...");
            ProManager.generateAndSaveKey(days, plan, (ok, msg) -> activity.runOnUiThread(() -> {
                btnGen.setEnabled(true);
                btnGen.setText("Generate & Save Key");
                if (ok) {
                    lastKey[0] = msg;
                    tvGeneratedKey.setText(msg);
                    Toast.makeText(activity, "Key saved: " + msg, Toast.LENGTH_LONG).show();
                    loadStats.run();
                } else {
                    Toast.makeText(activity, msg, Toast.LENGTH_LONG).show();
                }
            }));
        });
        cardKey.addView(btnGen);

        LinearLayout shareRow = new LinearLayout(activity);
        shareRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.setMargins(0, dp(activity, 8), 0, 0);
        shareRow.setLayoutParams(srLp);

        Button btnCopyKey = makeBtn(activity, "Copy Key", 0xFF334155, 0xFFFFFFFF);
        Button btnShareWa = makeBtn(activity, "Send WhatsApp", 0xFF059669, 0xFFFFFFFF);
        LinearLayout.LayoutParams halfLp = new LinearLayout.LayoutParams(0, dp(activity, 38), 1f);
        halfLp.setMargins(dp(activity, 3), 0, dp(activity, 3), 0);
        btnCopyKey.setLayoutParams(halfLp);
        btnShareWa.setLayoutParams(halfLp);
        btnCopyKey.setOnClickListener(v -> {
            if (lastKey[0].isEmpty()) {
                Toast.makeText(activity, "Pehle key generate karein", Toast.LENGTH_SHORT).show();
                return;
            }
            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Pro Key", lastKey[0]));
            Toast.makeText(activity, "Copied: " + lastKey[0], Toast.LENGTH_SHORT).show();
        });
        btnShareWa.setOnClickListener(v -> {
            if (lastKey[0].isEmpty()) {
                Toast.makeText(activity, "Pehle key generate karein", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                String text = "Your Rehan Hub Pro Key: " + lastKey[0] + "\nApp mein Get Pro > Unlock Key mein paste karein.";
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=" + URLEncoder.encode(text, "UTF-8")));
                activity.startActivity(i);
            } catch (Exception e) {
                Toast.makeText(activity, "WhatsApp open nahi hua", Toast.LENGTH_SHORT).show();
            }
        });
        shareRow.addView(btnCopyKey);
        shareRow.addView(btnShareWa);
        cardKey.addView(shareRow);
        root.addView(cardKey);

        // --- SECTION 3: BROADCAST POP-UP ---
        LinearLayout cardBroadcast = makeCard(activity);
        cardBroadcast.addView(makeSectionTitle(activity, "3. SEND POP-UP TO ALL USERS"));

        EditText etPopTitle = makeInput(activity, "Pop-up Title (e.g. New Update!)", false);
        cardBroadcast.addView(etPopTitle);

        EditText etPopMsg = makeInput(activity, "Message likhein jo sabko dikhega...", false);
        etPopMsg.setSingleLine(false);
        etPopMsg.setMinLines(3);
        etPopMsg.setGravity(Gravity.TOP | Gravity.START);
        cardBroadcast.addView(etPopMsg);

        EditText etPopLink = makeInput(activity, "Link (Optional - khaali chhod sakte hain)", false);
        cardBroadcast.addView(etPopLink);

        LinearLayout popBtnRow = new LinearLayout(activity);
        popBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnSendPop = makeBtn(activity, "Send Pop-up", 0xFF00E5FF, 0xFF04101C);
        Button btnOffPop = makeBtn(activity, "Turn OFF", 0xFFDC2626, 0xFFFFFFFF);
        btnSendPop.setLayoutParams(halfLp);
        btnOffPop.setLayoutParams(halfLp);

        btnSendPop.setOnClickListener(v -> {
            String t = etPopTitle.getText().toString().trim();
            String m = etPopMsg.getText().toString().trim();
            String l = etPopLink.getText().toString().trim();
            if (m.isEmpty()) {
                Toast.makeText(activity, "Message khaali nahi ho sakta", Toast.LENGTH_SHORT).show();
                return;
            }
            if (t.isEmpty()) t = "Rehan Hub Notice";
            btnSendPop.setEnabled(false);
            ProManager.sendBroadcastPopup(true, t, m, l, (ok, msg) -> activity.runOnUiThread(() -> {
                btnSendPop.setEnabled(true);
                Toast.makeText(activity, msg, Toast.LENGTH_LONG).show();
            }));
        });

        btnOffPop.setOnClickListener(v -> {
            btnOffPop.setEnabled(false);
            ProManager.sendBroadcastPopup(false, "", "", "", (ok, msg) -> activity.runOnUiThread(() -> {
                btnOffPop.setEnabled(true);
                Toast.makeText(activity, msg, Toast.LENGTH_LONG).show();
            }));
        });
        popBtnRow.addView(btnSendPop);
        popBtnRow.addView(btnOffPop);
        cardBroadcast.addView(popBtnRow);
        root.addView(cardBroadcast);

        dialog.setContentView(scroll);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(activity.getResources().getDisplayMetrics().widthPixels - dp(activity, 24),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
        loadStats.run();
    }

    private static LinearLayout makeCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, 14);
        card.setPadding(p, p, p, p);
        card.setBackground(makeBox(0xFF10192B, 0x3338BDF8, dp(ctx, 14)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(ctx, 12), 0, 0);
        card.setLayoutParams(lp);
        return card;
    }

    private static TextView makeSectionTitle(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(0xFF38BDF8);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setPadding(0, 0, 0, dp(ctx, 8));
        return tv;
    }

    private static EditText makeInput(Context ctx, String hint, boolean numeric) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(0xFF64748B);
        et.setTextColor(0xFFFFFFFF);
        et.setTextSize(13f);
        if (numeric) et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setPadding(dp(ctx, 10), dp(ctx, 9), dp(ctx, 10), dp(ctx, 9));
        et.setBackground(makeBox(0xFF161F33, 0x4438BDF8, dp(ctx, 10)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(ctx, 8));
        et.setLayoutParams(lp);
        return et;
    }

    private static Button makeBtn(Context ctx, String text, int bgColor, int txtColor) {
        Button b = new Button(ctx);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(txtColor);
        b.setTextSize(12.5f);
        b.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        b.setBackground(makeBox(bgColor, 0x00000000, dp(ctx, 10)));
        b.setPadding(dp(ctx, 12), 0, dp(ctx, 12), 0);
        return b;
    }

    private static GradientDrawable makeBox(int bgColor, int strokeColor, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(bgColor);
        d.setCornerRadius(radiusPx);
        if (strokeColor != 0) d.setStroke(2, strokeColor);
        return d;
    }

    private static int dp(Context ctx, int val) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }
}
