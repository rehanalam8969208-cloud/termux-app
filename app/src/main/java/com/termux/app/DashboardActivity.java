package com.termux.app;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;
import com.termux.rehan.AdminPanelHelper;
import com.termux.rehan.GetProActivity;
import com.termux.rehan.ProManager;
import com.termux.rehan.ToolsStoreActivity;

import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private ImageView bgImage;
    private View bgOverlay;
    private LinearLayout hubContent;
    private TextView tvRamValue, tvDiskValue, tvShellBadge;
    private TextView tvProCardTitle, tvProCardSubtitle;
    private ProgressBar pbRam, pbDisk;
    private LinearLayout quickRunStrip;
    private long lastWallpaperTs = -1L;

    private int adminTapCount = 0;
    private long lastAdminTapTime = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CoderThemeInstaller.ensureInstalled(this);
        HubThemeHelper.applyDarkSystemBars(this);
        setContentView(R.layout.activity_dashboard);

        bgImage = findViewById(R.id.bg_image);
        bgOverlay = findViewById(R.id.bg_overlay);
        hubContent = findViewById(R.id.hub_content);
        tvRamValue = findViewById(R.id.tv_ram_value);
        tvDiskValue = findViewById(R.id.tv_disk_value);
        tvShellBadge = findViewById(R.id.tv_shell_badge);
        tvProCardTitle = findViewById(R.id.tv_pro_card_title);
        tvProCardSubtitle = findViewById(R.id.tv_pro_card_subtitle);
        pbRam = findViewById(R.id.pb_ram);
        pbDisk = findViewById(R.id.pb_disk);
        quickRunStrip = findViewById(R.id.quick_run_strip);

        TextView tvTitle = findViewById(R.id.tv_title);
        if (tvTitle != null) {
            tvTitle.setOnClickListener(v -> {
                long now = System.currentTimeMillis();
                if (now - lastAdminTapTime > 2000L) {
                    adminTapCount = 0;
                }
                lastAdminTapTime = now;
                adminTapCount++;
                if (adminTapCount >= 5) {
                    adminTapCount = 0;
                    AdminPanelHelper.showPasswordDialog(this);
                }
            });
        }

        ImageButton btnMenu = findViewById(R.id.btn_menu);
        ImageButton btnThemeQuick = findViewById(R.id.btn_theme_quick);
        LinearLayout cardToolsStore = findViewById(R.id.card_tools_store);
        LinearLayout cardCommands = findViewById(R.id.card_commands);
        LinearLayout cardFiles = findViewById(R.id.card_files);
        LinearLayout cardTheme = findViewById(R.id.card_theme);
        LinearLayout cardGetPro = findViewById(R.id.card_get_pro);
        LinearLayout btnTerminal = findViewById(R.id.btn_open_terminal);

        btnMenu.setOnClickListener(v -> HubThemeHelper.openSubActivity(this, CommandHubActivity.class));
        btnThemeQuick.setOnClickListener(v -> HubThemeHelper.openSubActivity(this, ThemeStudioActivity.class));
        cardToolsStore.setOnClickListener(v -> HubThemeHelper.openSubActivity(this, ToolsStoreActivity.class));
        cardCommands.setOnClickListener(v -> HubThemeHelper.openSubActivity(this, CommandHubActivity.class));
        cardFiles.setOnClickListener(v -> HubThemeHelper.openSubActivity(this, FileExplorerActivity.class));
        cardTheme.setOnClickListener(v -> HubThemeHelper.openSubActivity(this, ThemeStudioActivity.class));
        cardGetPro.setOnClickListener(v -> HubThemeHelper.openSubActivity(this, GetProActivity.class));
        btnTerminal.setOnClickListener(v -> HubThemeHelper.openTerminal(this, null));

        HubThemeHelper.attachPressAnim(btnMenu);
        HubThemeHelper.attachPressAnim(btnThemeQuick);
        HubThemeHelper.attachPressAnim(cardToolsStore);
        HubThemeHelper.attachPressAnim(cardCommands);
        HubThemeHelper.attachPressAnim(cardFiles);
        HubThemeHelper.attachPressAnim(cardTheme);
        HubThemeHelper.attachPressAnim(cardGetPro);
        HubThemeHelper.attachPressAnim(btnTerminal);

        buildQuickRunPills();
        HubThemeHelper.applyFontTree(findViewById(R.id.hub_root), this);
        refreshWallpaper();
        updateSystemStatus();
        updateProStatus();
        HubThemeHelper.animateStaggeredChildren(hubContent, this);

        // Track live user count & check for admin broadcast pop-up
        ProManager.registerUserPing(this);
        ProManager.checkBroadcastPopup(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshWallpaper();
        updateSystemStatus();
        updateProStatus();
    }

    private void updateProStatus() {
        if (tvProCardTitle == null || tvProCardSubtitle == null) return;
        if (ProManager.isProActive(this)) {
            tvProCardTitle.setText("Rehan Hub Pro • ACTIVE");
            tvProCardTitle.setTextColor(0xFF3FB950);
            tvProCardSubtitle.setText("Plan: " + ProManager.getPlanName(this) + " — All Pro tools unlocked");
        } else {
            tvProCardTitle.setText("Rehan Hub Pro");
            tvProCardTitle.setTextColor(0xFFF59E0B);
            tvProCardSubtitle.setText("Unlock all Pro tools or start 3-day free trial");
        }
    }

    private void refreshWallpaper() {
        long currentTs = HubThemeHelper.prefs(this).getLong(HubThemeHelper.KEY_WALLPAPER_TS, 0L);
        if (currentTs != lastWallpaperTs) {
            HubThemeHelper.applyWallpaper(this, bgImage, bgOverlay, false);
            lastWallpaperTs = currentTs;
        }
    }

    private void buildQuickRunPills() {
        quickRunStrip.removeAllViews();
        for (final CommandStore.Item item : CommandStore.getQuickRunItems()) {
            LinearLayout pill = new LinearLayout(this);
            pill.setOrientation(LinearLayout.HORIZONTAL);
            pill.setGravity(Gravity.CENTER_VERTICAL);
            pill.setBackgroundResource(R.drawable.glass_chip);
            pill.setClickable(true);
            pill.setFocusable(true);
            pill.setPadding(
                HubThemeHelper.dp(this, 12),
                HubThemeHelper.dp(this, 7),
                HubThemeHelper.dp(this, 14),
                HubThemeHelper.dp(this, 7)
            );
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, HubThemeHelper.dp(this, 8), 0);
            pill.setLayoutParams(lp);

            ImageView play = new ImageView(this);
            play.setImageResource(R.drawable.ic_hub_play);
            play.setColorFilter(0xFF00E5FF);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                HubThemeHelper.dp(this, 12),
                HubThemeHelper.dp(this, 12)
            );
            ilp.setMargins(0, 0, HubThemeHelper.dp(this, 6), 0);
            play.setLayoutParams(ilp);
            pill.addView(play);

            TextView tv = new TextView(this);
            tv.setText(item.title);
            tv.setTag("font_mono_bold");
            tv.setTextColor(0xFFE6EDF3);
            tv.setTextSize(11);
            pill.addView(tv);

            pill.setOnClickListener(v -> HubThemeHelper.openTerminal(this, item.cmd));
            HubThemeHelper.attachPressAnim(pill);
            quickRunStrip.addView(pill);
        }
    }

    private void updateSystemStatus() {
        try {
            boolean fish = CoderThemeInstaller.isFishInstalled(this);
            tvShellBadge.setText(fish ? "FISH" : "BASH");
            tvShellBadge.setTextColor(fish ? 0xFF00E5FF : 0xFF3FB950);
            tvShellBadge.setBackgroundResource(fish ? R.drawable.icon_badge_cyan : R.drawable.icon_badge_green);

            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                double avail = mi.availMem / (1024.0 * 1024.0 * 1024.0);
                double total = mi.totalMem / (1024.0 * 1024.0 * 1024.0);
                int pctFree = total > 0 ? (int) Math.round((avail / total) * 100.0) : 0;
                tvRamValue.setText(String.format(Locale.US, "%.1f / %.1f GB", avail, total));
                pbRam.setProgress(Math.max(4, Math.min(100, pctFree)));
            }

            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            double availDisk = stat.getAvailableBytes() / (1024.0 * 1024.0 * 1024.0);
            double totalDisk = stat.getTotalBytes() / (1024.0 * 1024.0 * 1024.0);
            int pctDisk = totalDisk > 0 ? (int) Math.round((availDisk / totalDisk) * 100.0) : 0;
            tvDiskValue.setText(String.format(Locale.US, "%.1f / %.0f GB", availDisk, totalDisk));
            pbDisk.setProgress(Math.max(4, Math.min(100, pctDisk)));
        } catch (Exception ignored) {
        }
    }
}
