package com.termux.rehan;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;
import com.termux.app.HubThemeHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

public class ToolsStoreActivity extends AppCompatActivity {

    private LinearLayout container;
    private TextView tvStatus;
    private boolean isFetching = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HubThemeHelper.applyDarkSystemBars(this);
        setContentView(R.layout.activity_tools_store);

        container = findViewById(R.id.tools_container);
        tvStatus = findViewById(R.id.tv_store_status);
        Button btnBack = findViewById(R.id.btn_back);
        Button btnRefresh = findViewById(R.id.btn_refresh);
        Button btnPro = findViewById(R.id.btn_get_pro);

        btnBack.setOnClickListener(v -> finish());
        btnPro.setOnClickListener(v -> startActivity(new Intent(this, GetProActivity.class)));
        btnRefresh.setOnClickListener(v -> fetchToolsFromGitHub(true));

        String cached = ProManager.getCachedToolsJson(this);
        if (cached != null && !cached.trim().isEmpty()) {
            renderTools(cached, false);
        } else {
            fetchToolsFromGitHub(false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        String cached = ProManager.getCachedToolsJson(this);
        if (cached != null && !cached.trim().isEmpty() && !isFetching) {
            renderTools(cached, false);
        }
    }

    private void fetchToolsFromGitHub(boolean manualRefresh) {
        if (isFetching) return;
        isFetching = true;
        tvStatus.setText(manualRefresh ? "Refreshing tools..." : "Loading tools...");
        new Thread(() -> {
            try {
                String json = ProManager.httpGet(ProManager.GITHUB_TOOLS_JSON_URL);
                if (json == null || json.trim().isEmpty()) {
                    runOnUiThread(() -> {
                        isFetching = false;
                        String cached = ProManager.getCachedToolsJson(this);
                        if (!cached.isEmpty()) {
                            renderTools(cached, false);
                            Toast.makeText(this, "Offline — showing saved tools", Toast.LENGTH_SHORT).show();
                        } else {
                            tvStatus.setText("Could not load tools.json. Check internet or repo.");
                        }
                    });
                    return;
                }
                ProManager.saveCachedToolsJson(this, json);
                runOnUiThread(() -> {
                    isFetching = false;
                    renderTools(json, true);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    isFetching = false;
                    tvStatus.setText("Error: " + e.getMessage());
                });
            }
        }).start();
    }

    private void renderTools(String json, boolean justUpdated) {
        container.removeAllViews();
        try {
            JSONArray arr = new JSONArray(json);
            tvStatus.setText(arr.length() + " tools ready" + (justUpdated ? " (Updated)" : ""));
            boolean isPro = ProManager.isProActive(this);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item != null) addToolCard(item, isPro);
            }
        } catch (Exception e) {
            tvStatus.setText("Invalid tools.json format");
        }
    }

    private void addToolCard(JSONObject item, boolean isPro) {
        String name = item.optString("name", "Unnamed Tool");
        String id = item.optString("id", name.toLowerCase(Locale.US).replaceAll("[^a-z0-9]", "_"));
        String desc = item.optString("desc", "");
        String category = item.optString("category", "TOOL");
        String fallbackCmd = item.optString("cmd", "");
        String installCmd = item.optString("install_cmd", fallbackCmd);
        String runCmd = item.optString("run_cmd", fallbackCmd);
        String checkPath = item.optString("check_path", "");
        boolean requiresPro = item.optBoolean("pro", false);
        boolean installed = ProManager.isToolInstalled(this, id, checkPath);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(0xFF111827);
        cardBg.setCornerRadius(dp(14));
        cardBg.setStroke(dp(1), installed ? 0x663FB950 : 0x3338BDF8);
        card.setBackground(cardBg);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(12));
        card.setLayoutParams(lp);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(name + (requiresPro ? "  [PRO]" : "  [FREE]"));
        tvTitle.setTextColor(requiresPro ? 0xFFF59E0B : 0xFF22D3EE);
        tvTitle.setTextSize(15.5f);
        tvTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topRow.addView(tvTitle);

        if (installed) {
            TextView tvBadge = new TextView(this);
            tvBadge.setText("INSTALLED");
            tvBadge.setTextColor(0xFF3FB950);
            tvBadge.setTextSize(10f);
            tvBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setColor(0x223FB950);
            badgeBg.setCornerRadius(dp(6));
            badgeBg.setStroke(dp(1), 0x663FB950);
            tvBadge.setBackground(badgeBg);
            tvBadge.setPadding(dp(8), dp(3), dp(8), dp(3));
            topRow.addView(tvBadge);
        }
        card.addView(topRow);

        TextView tvCat = new TextView(this);
        tvCat.setText(category);
        tvCat.setTextColor(0xFF9CA3AF);
        tvCat.setTextSize(11f);
        tvCat.setPadding(0, dp(2), 0, 0);
        card.addView(tvCat);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc);
        tvDesc.setTextColor(0xFFE5E7EB);
        tvDesc.setTextSize(13f);
        tvDesc.setPadding(0, dp(8), 0, dp(12));
        card.addView(tvDesc);

        if (requiresPro && !isPro) {
            Button btnUnlock = makeBtn("Unlock with Pro", 0xFFD97706, 0xFFFFFFFF);
            btnUnlock.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));
            btnUnlock.setOnClickListener(v -> startActivity(new Intent(this, GetProActivity.class)));
            card.addView(btnUnlock);
        } else if (installed) {
            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);

            Button btnRun = makeBtn("Run Tool", 0xFF16A34A, 0xFFFFFFFF);
            LinearLayout.LayoutParams runLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            runLp.setMargins(0, 0, dp(8), 0);
            btnRun.setLayoutParams(runLp);
            btnRun.setOnClickListener(v -> runInTerminal(runCmd));
            btnRow.addView(btnRun);

            Button btnReinstall = makeBtn("Re-install", 0xFF334155, 0xFFE2E8F0);
            btnReinstall.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
            btnReinstall.setOnClickListener(v -> runInTerminal(installCmd));
            btnRow.addView(btnReinstall);

            card.addView(btnRow);
        } else {
            Button btnInstall = makeBtn("Install", 0xFF0EA5E9, 0xFFFFFFFF);
            btnInstall.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));
            btnInstall.setOnClickListener(v -> {
                ProManager.markToolInstalled(this, id, true);
                runInTerminal(installCmd);
            });
            card.addView(btnInstall);
        }

        container.addView(card);
    }

    private Button makeBtn(String text, int bgColor, int txtColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setGravity(Gravity.CENTER);
        btn.setTextColor(txtColor);
        btn.setTextSize(13f);
        btn.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bgColor);
        d.setCornerRadius(dp(10));
        btn.setBackground(d);
        btn.setPadding(dp(14), 0, dp(14), 0);
        return btn;
    }

    private void runInTerminal(String cmd) {
        if (cmd == null || cmd.trim().isEmpty()) {
            Toast.makeText(this, "No command configured for this tool.", Toast.LENGTH_SHORT).show();
            return;
        }
        HubThemeHelper.openTerminal(this, cmd.trim());
    }

    private int dp(int val) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, val, getResources().getDisplayMetrics()));
    }
}
