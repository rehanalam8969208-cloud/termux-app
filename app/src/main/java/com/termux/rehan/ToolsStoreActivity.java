package com.termux.rehan;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;

import org.json.JSONArray;
import org.json.JSONObject;

public class ToolsStoreActivity extends AppCompatActivity {

    private LinearLayout container;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tools_store);

        container = findViewById(R.id.tools_container);
        tvStatus = findViewById(R.id.tv_store_status);
        Button btnBack = findViewById(R.id.btn_back);
        Button btnRefresh = findViewById(R.id.btn_refresh);
        Button btnPro = findViewById(R.id.btn_get_pro);

        btnBack.setOnClickListener(v -> finish());
        btnPro.setOnClickListener(v -> startActivity(new Intent(this, GetProActivity.class)));
        btnRefresh.setOnClickListener(v -> loadTools());

        loadTools();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTools();
    }

    private void loadTools() {
        tvStatus.setText("Loading tools from GitHub...");
        container.removeAllViews();
        new Thread(() -> {
            try {
                String json = ProManager.httpGet(ProManager.GITHUB_TOOLS_JSON_URL);
                if (json == null || json.trim().isEmpty()) {
                    runOnUiThread(() -> tvStatus.setText("Could not load tools.json. Check repo visibility."));
                    return;
                }
                JSONArray arr = new JSONArray(json);
                runOnUiThread(() -> {
                    tvStatus.setText(arr.length() + " tools available");
                    boolean isPro = ProManager.isProActive(this);
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject item = arr.optJSONObject(i);
                        if (item != null) addToolCard(item, isPro);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> tvStatus.setText("Error: " + e.getMessage()));
            }
        }).start();
    }

    private void addToolCard(JSONObject item, boolean isPro) {
        String name = item.optString("name", "Unnamed Tool");
        String desc = item.optString("desc", "");
        String category = item.optString("category", "TOOL");
        String cmd = item.optString("cmd", "");
        boolean requiresPro = item.optBoolean("pro", false);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(0xFF161B22);
        card.setPadding(36, 30, 36, 30);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 24);
        card.setLayoutParams(lp);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(name + (requiresPro ? "  [PRO]" : "  [FREE]"));
        tvTitle.setTextColor(requiresPro ? 0xFFF59E0B : 0xFF22D3EE);
        tvTitle.setTextSize(16f);
        card.addView(tvTitle);

        TextView tvCat = new TextView(this);
        tvCat.setText(category);
        tvCat.setTextColor(0xFF9CA3AF);
        tvCat.setTextSize(11f);
        card.addView(tvCat);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc);
        tvDesc.setTextColor(0xFFE5E7EB);
        tvDesc.setTextSize(13f);
        tvDesc.setPadding(0, 10, 0, 18);
        card.addView(tvDesc);

        Button btn = new Button(this);
        btn.setGravity(Gravity.CENTER);
        if (requiresPro && !isPro) {
            btn.setText("Unlock with Pro");
            btn.setBackgroundColor(0xFFD97706);
            btn.setTextColor(0xFFFFFFFF);
            btn.setOnClickListener(v -> startActivity(new Intent(this, GetProActivity.class)));
        } else {
            btn.setText("Install & Run");
            btn.setBackgroundColor(0xFF0EA5E9);
            btn.setTextColor(0xFFFFFFFF);
            btn.setOnClickListener(v -> runInTerminal(cmd));
        }
        card.addView(btn);
        container.addView(card);
    }

    private void runInTerminal(String cmd) {
        if (cmd == null || cmd.trim().isEmpty()) {
            Toast.makeText(this, "No command configured for this tool.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent();
        intent.setAction("com.termux.RUN_COMMAND");
        intent.setClassName(getPackageName(), "com.termux.app.TermuxActivity");
        intent.putExtra("rehan_auto_cmd", cmd);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Command: " + cmd, Toast.LENGTH_LONG).show();
        }
    }
}
