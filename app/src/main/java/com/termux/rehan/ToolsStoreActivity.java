package com.termux.rehan;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
    private String lastRenderedJson = "";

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

        if (btnRefresh != null) btnRefresh.setVisibility(View.GONE);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());
        if (btnPro != null) btnPro.setOnClickListener(v -> startActivity(new Intent(this, GetProActivity.class)));

        String cached = ProManager.getCachedToolsJson(this);
        if (cached != null && !cached.trim().isEmpty()) {
            renderTools(cached);
        } else {
            tvStatus.setText("Preparing tools...");
        }

        silentSyncFromGitHub();
    }

    @Override
    protected void onResume() {
        super.onResume();
        String cached = ProManager.getCachedToolsJson(this);
        if (cached != null && !cached.trim().isEmpty()) {
            renderTools(cached);
        }
        silentSyncFromGitHub();
    }

    private void silentSyncFromGitHub() {
        new Thread(() -> {
            try {
                String json = ProManager.httpGet(ProManager.GITHUB_TOOLS_JSON_URL);
                if (json == null || json.trim().isEmpty()) return;
                new JSONArray(json);
                String cleanNew = json.trim();
                String old = ProManager.getCachedToolsJson(this).trim();
                if (!cleanNew.equals(old)) {
                    ProManager.saveCachedToolsJson(this, cleanNew);
                }
                if (!cleanNew.equals(lastRenderedJson)) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            renderTools(cleanNew);
                        }
                    });
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    private void renderTools(String json) {
        container.removeAllViews();
        try {
            JSONArray arr = new JSONArray(json);
            lastRenderedJson = json.trim();
            tvStatus.setText(arr.length() + " Tools Available");
            boolean isPro = ProManager.isProActive(this);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item != null) addToolCard(item, isPro);
            }
        } catch (Exception e) {
            tvStatus.setText("Store ready");
        }
    }

    private void addToolCard(JSONObject item, boolean isPro) {
        String name = item.optString("name", "Unnamed Tool");
        String id = item.optString("id", name.toLowerCase(Locale.US).replaceAll("[^a-z0-9]", "_"));
        String desc = item.optString("desc", "");
        String category = item.optString("category", "TOOL");
        String repoUrl = item.optString("repo", "").trim();
        String shortCmd = item.optString("short_cmd", "").trim().replaceAll("[^a-zA-Z0-9_-]", "");
        String guide = item.optString("guide", "").trim();
        JSONArray commandsArr = item.optJSONArray("commands");
        String commandsStr = commandsArr == null ? item.optString("commands", "").trim() : "";

        String fallbackCmd = item.optString("cmd", "").trim();
        String rawInstallCmd = item.optString("install_cmd", "").trim();
        String rawRunCmd = item.optString("run_cmd", "").trim();
        String checkPath = item.optString("check_path", "").trim();
        boolean requiresPro = item.optBoolean("pro", false);

        String installCmd = buildInstallCommand(id, repoUrl, rawInstallCmd, fallbackCmd, rawRunCmd, shortCmd);
        String runCmd = !rawRunCmd.isEmpty() ? rawRunCmd
                : (!shortCmd.isEmpty() ? shortCmd : fallbackCmd);

        if (checkPath.isEmpty()) {
            if (!shortCmd.isEmpty()) {
                checkPath = "$PREFIX/bin/" + shortCmd;
            } else if (!repoUrl.isEmpty()) {
                checkPath = "~/tools/" + id;
            }
        }
        boolean installed = ProManager.isToolInstalled(this, id, checkPath);
        boolean hasGuide = !guide.isEmpty() || (commandsArr != null && commandsArr.length() > 0)
                || !commandsStr.isEmpty() || !shortCmd.isEmpty();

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
        String meta = category;
        if (!shortCmd.isEmpty()) meta += "  •  CMD: " + shortCmd;
        tvCat.setText(meta);
        tvCat.setTextColor(0xFF94A3B8);
        tvCat.setTextSize(11f);
        tvCat.setTypeface(Typeface.MONOSPACE);
        tvCat.setPadding(0, dp(3), 0, 0);
        card.addView(tvCat);

        if (!desc.isEmpty()) {
            TextView tvDesc = new TextView(this);
            tvDesc.setText(desc);
            tvDesc.setTextColor(0xFFE5E7EB);
            tvDesc.setTextSize(13f);
            tvDesc.setPadding(0, dp(8), 0, dp(12));
            card.addView(tvDesc);
        }

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        if (requiresPro && !isPro) {
            Button btnUnlock = makeBtn("Unlock with Pro", 0xFFD97706, 0xFFFFFFFF);
            LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            if (hasGuide) uLp.setMargins(0, 0, dp(8), 0);
            btnUnlock.setLayoutParams(uLp);
            btnUnlock.setOnClickListener(v -> startActivity(new Intent(this, GetProActivity.class)));
            btnRow.addView(btnUnlock);
        } else if (installed) {
            Button btnRun = makeBtn("Run Tool", 0xFF16A34A, 0xFFFFFFFF);
            LinearLayout.LayoutParams runLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            runLp.setMargins(0, 0, dp(8), 0);
            btnRun.setLayoutParams(runLp);
            btnRun.setOnClickListener(v -> runInTerminal(runCmd));
            btnRow.addView(btnRun);

            Button btnReinstall = makeBtn("Re-install", 0xFF334155, 0xFFE2E8F0);
            LinearLayout.LayoutParams reLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42));
            if (hasGuide) reLp.setMargins(0, 0, dp(8), 0);
            btnReinstall.setLayoutParams(reLp);
            btnReinstall.setOnClickListener(v -> runInTerminal(installCmd));
            btnRow.addView(btnReinstall);
        } else {
            Button btnInstall = makeBtn("Install", 0xFF0EA5E9, 0xFFFFFFFF);
            LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            if (hasGuide) iLp.setMargins(0, 0, dp(8), 0);
            btnInstall.setLayoutParams(iLp);
            btnInstall.setOnClickListener(v -> {
                ProManager.markToolInstalled(this, id, true);
                runInTerminal(installCmd);
            });
            btnRow.addView(btnInstall);
        }

        if (hasGuide) {
            Button btnGuide = makeBtn("Guide", 0xFF1E293B, 0xFF38BDF8);
            btnGuide.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
            btnGuide.setOnClickListener(v -> showToolGuideDialog(name, guide, shortCmd, commandsArr, commandsStr));
            btnRow.addView(btnGuide);
        }

        card.addView(btnRow);
        container.addView(card);
    }

    private String buildInstallCommand(String id, String repoUrl, String rawInstallCmd,
                                       String fallbackCmd, String rawRunCmd, String shortCmd) {
        String cmd;
        if (!rawInstallCmd.isEmpty()) {
            cmd = rawInstallCmd;
        } else if (!repoUrl.isEmpty()) {
            String dir = "$HOME/tools/" + id;
            String safeRepo = repoUrl.replace("'", "");
            cmd = "mkdir -p $HOME/tools"
                    + " && (command -v git >/dev/null 2>&1 || pkg install -y git)"
                    + " && rm -rf '" + dir + "'"
                    + " && git clone '" + safeRepo + "' '" + dir + "'"
                    + " && cd '" + dir + "'"
                    + " && (if [ -f requirements.txt ]; then (command -v pip >/dev/null 2>&1 || pkg install -y python) && pip install -r requirements.txt; fi)"
                    + " && (if [ -f install.sh ]; then chmod +x install.sh && bash install.sh; fi)"
                    + " && (if [ -f package.json ]; then (command -v npm >/dev/null 2>&1 || pkg install -y nodejs) && npm install; fi)"
                    + " && echo '=== TOOL INSTALLED ==='";
        } else {
            cmd = fallbackCmd;
        }

        if (!shortCmd.isEmpty() && !rawRunCmd.isEmpty() && !cmd.isEmpty()) {
            String safeRun = rawRunCmd.replace("'", "'\"'\"'");
            cmd = cmd + " && printf '#!%s/bin/sh\\n%s \"$@\"\\n' \"$PREFIX\" '" + safeRun
                    + "' > \"$PREFIX/bin/" + shortCmd + "\" && chmod +x \"$PREFIX/bin/" + shortCmd + "\"";
        }
        return cmd;
    }

    private void showToolGuideDialog(String name, String guide, String shortCmd,
                                     JSONArray commandsArr, String commandsStr) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        ScrollView scroll = new ScrollView(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF80B1220);
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), 0x6600E5FF);
        scroll.setBackground(bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));
        scroll.addView(root);

        TextView tvTag = new TextView(this);
        tvTag.setText("USAGE GUIDE & COMMANDS");
        tvTag.setTextColor(0xFF00E5FF);
        tvTag.setTextSize(10f);
        tvTag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        root.addView(tvTag);

        TextView tvName = new TextView(this);
        tvName.setText(name);
        tvName.setTextColor(0xFFFFFFFF);
        tvName.setTextSize(18f);
        tvName.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvName.setPadding(0, dp(4), 0, dp(10));
        root.addView(tvName);

        if (!guide.isEmpty()) {
            TextView tvGuide = new TextView(this);
            tvGuide.setText(guide);
            tvGuide.setTextColor(0xFFD1D5DB);
            tvGuide.setTextSize(13.5f);
            tvGuide.setPadding(0, 0, 0, dp(14));
            root.addView(tvGuide);
        }

        if (!shortCmd.isEmpty()) {
            addCopyableCmdBox(root, "Quick Command (Terminal mein kahin bhi likhein):", shortCmd);
        }

        if (commandsArr != null && commandsArr.length() > 0) {
            TextView tvCmdHead = new TextView(this);
            tvCmdHead.setText("Commands (Tap to Copy):");
            tvCmdHead.setTextColor(0xFF38BDF8);
            tvCmdHead.setTextSize(12f);
            tvCmdHead.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            tvCmdHead.setPadding(0, dp(4), 0, dp(6));
            root.addView(tvCmdHead);

            for (int i = 0; i < commandsArr.length(); i++) {
                String c = commandsArr.optString(i, "").trim();
                if (!c.isEmpty()) addCopyableCmdBox(root, null, c);
            }
        } else if (!commandsStr.isEmpty()) {
            addCopyableCmdBox(root, "Command (Tap to Copy):", commandsStr);
        }

        Button btnClose = makeBtn("Close", 0xFF00E5FF, 0xFF04101C);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        cLp.setMargins(0, dp(12), 0, 0);
        btnClose.setLayoutParams(cLp);
        btnClose.setOnClickListener(v -> dialog.dismiss());
        root.addView(btnClose);

        dialog.setContentView(scroll);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(getResources().getDisplayMetrics().widthPixels - dp(32), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private void addCopyableCmdBox(LinearLayout parent, String label, String cmdText) {
        if (label != null) {
            TextView tvLbl = new TextView(this);
            tvLbl.setText(label);
            tvLbl.setTextColor(0xFF38BDF8);
            tvLbl.setTextSize(12f);
            tvLbl.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            tvLbl.setPadding(0, dp(4), 0, dp(5));
            parent.addView(tvLbl);
        }
        TextView box = new TextView(this);
        box.setText("$ " + cmdText);
        box.setTextColor(0xFF3FB950);
        box.setTextSize(12.5f);
        box.setTypeface(Typeface.MONOSPACE);
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xFF161F33);
        d.setCornerRadius(dp(8));
        d.setStroke(dp(1), 0x3338BDF8);
        box.setBackground(d);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(8));
        box.setLayoutParams(lp);
        box.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Command", cmdText));
            Toast.makeText(this, "Copied: " + cmdText, Toast.LENGTH_SHORT).show();
        });
        parent.addView(box);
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
