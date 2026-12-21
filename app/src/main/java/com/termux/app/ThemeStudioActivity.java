package com.termux.app;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;

import java.util.Locale;

public class ThemeStudioActivity extends AppCompatActivity {

    private static final int REQ_PICK_PHOTO = 2001;

    private ImageView bgImage;
    private View bgOverlay;
    private TextView tvAutoDetect, tvPreviewCode, tvFishStatus;
    private LinearLayout overlayModesRow, palettesContainer, btnKeysCoder, btnKeysClassic;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HubThemeHelper.applyDarkSystemBars(this);
        setContentView(R.layout.activity_theme_studio);

        bgImage = findViewById(R.id.bg_image);
        bgOverlay = findViewById(R.id.bg_overlay);
        tvAutoDetect = findViewById(R.id.tv_auto_detect);
        tvPreviewCode = findViewById(R.id.tv_preview_code);
        tvFishStatus = findViewById(R.id.tv_fish_status);
        overlayModesRow = findViewById(R.id.overlay_modes_row);
        palettesContainer = findViewById(R.id.palettes_container);
        btnKeysCoder = findViewById(R.id.btn_keys_coder);
        btnKeysClassic = findViewById(R.id.btn_keys_classic);

        ImageButton btnBack = findViewById(R.id.btn_back);
        LinearLayout btnPick = findViewById(R.id.btn_pick_wallpaper);
        LinearLayout btnReset = findViewById(R.id.btn_reset_wallpaper);
        LinearLayout btnFish = findViewById(R.id.btn_install_fish);

        btnBack.setOnClickListener(v -> HubThemeHelper.finishWithSlide(this));
        btnPick.setOnClickListener(v -> pickGalleryPhoto());
        btnReset.setOnClickListener(v -> {
            HubThemeHelper.resetWallpaper(this);
            refreshAll();
            Toast.makeText(this, "Default wallpaper restored", Toast.LENGTH_SHORT).show();
        });
        btnKeysCoder.setOnClickListener(v -> {
            CoderThemeInstaller.applyExtraKeys(this, true);
            TermuxActivity.updateTermuxActivityStyling(this, false);
            refreshKeysSelection();
            Toast.makeText(this, "Coder keys applied!", Toast.LENGTH_SHORT).show();
        });
        btnKeysClassic.setOnClickListener(v -> {
            CoderThemeInstaller.applyExtraKeys(this, false);
            TermuxActivity.updateTermuxActivityStyling(this, false);
            refreshKeysSelection();
            Toast.makeText(this, "Classic keys applied!", Toast.LENGTH_SHORT).show();
        });
        btnFish.setOnClickListener(v -> {
            if (CoderThemeInstaller.isFishInstalled(this)) {
                Toast.makeText(this, "Fish shell already installed!", Toast.LENGTH_SHORT).show();
            } else {
                HubThemeHelper.openTerminal(this, CoderThemeInstaller.getFishInstallCommand());
            }
        });

        HubThemeHelper.attachPressAnim(btnBack);
        HubThemeHelper.attachPressAnim(btnPick);
        HubThemeHelper.attachPressAnim(btnReset);
        HubThemeHelper.attachPressAnim(btnKeysCoder);
        HubThemeHelper.attachPressAnim(btnKeysClassic);
        HubThemeHelper.attachPressAnim(btnFish);

        HubThemeHelper.applyFontTree(getWindow().getDecorView(), this);
        refreshAll();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAll();
    }

    @Override
    public void onBackPressed() {
        HubThemeHelper.finishWithSlide(this);
    }

    private void pickGalleryPhoto() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQ_PICK_PHOTO);
        } catch (Exception e) {
            Toast.makeText(this, "Gallery open nahi ho paayi", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_PHOTO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            if (HubThemeHelper.saveWallpaperFromUri(this, uri)) {
                refreshAll();
                Toast.makeText(this, "Wallpaper synced across Home & Terminal!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Photo load failed", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void refreshAll() {
        float lum = HubThemeHelper.applyWallpaper(this, bgImage, bgOverlay, false);
        int pct = Math.round(lum * 100f);
        String tone = lum >= 0.62f ? "BRIGHT" : (lum >= 0.42f ? "BALANCED" : "DARK");
        tvAutoDetect.setText(String.format(Locale.US, "PHOTO %s (%d%%) // AUTO-GLASS ACTIVE", tone, pct));

        renderOverlayModes();
        renderPalettes();
        refreshKeysSelection();
        refreshFishBadge();
    }

    private void renderOverlayModes() {
        overlayModesRow.removeAllViews();
        int current = HubThemeHelper.prefs(this).getInt(HubThemeHelper.KEY_OVERLAY_MODE, HubThemeHelper.OVERLAY_AUTO);
        int[] modes = new int[]{
            HubThemeHelper.OVERLAY_AUTO,
            HubThemeHelper.OVERLAY_SUBTLE,
            HubThemeHelper.OVERLAY_BALANCED,
            HubThemeHelper.OVERLAY_DEEP,
            HubThemeHelper.OVERLAY_SOLID
        };
        for (final int m : modes) {
            boolean active = (m == current);
            TextView chip = new TextView(this);
            chip.setText(HubThemeHelper.getOverlayModeLabel(m));
            chip.setTag("font_mono_bold");
            chip.setTextSize(10.5f);
            chip.setTextColor(active ? 0xFF00E5FF : 0xFF94A3B8);
            chip.setBackgroundResource(active ? R.drawable.glass_chip_active : R.drawable.glass_chip);
            chip.setPadding(HubThemeHelper.dp(this, 14), HubThemeHelper.dp(this, 8), HubThemeHelper.dp(this, 14), HubThemeHelper.dp(this, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, HubThemeHelper.dp(this, 8), 0);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                HubThemeHelper.prefs(this).edit()
                    .putInt(HubThemeHelper.KEY_OVERLAY_MODE, m)
                    .putLong(HubThemeHelper.KEY_WALLPAPER_TS, System.currentTimeMillis())
                    .apply();
                refreshAll();
            });
            HubThemeHelper.attachPressAnim(chip);
            overlayModesRow.addView(chip);
        }
        HubThemeHelper.applyFontTree(overlayModesRow, this);
    }

    private void renderPalettes() {
        palettesContainer.removeAllViews();
        String current = HubThemeHelper.prefs(this).getString(HubThemeHelper.KEY_PALETTE_ID, CoderThemeInstaller.PALETTE_CYBER_CYAN);

        String[][] defs = new String[][]{
            {CoderThemeInstaller.PALETTE_CYBER_CYAN, "Cyber Cyan", "#00E5FF", "#3FB950", "#FF6B6B", "#C084FC"},
            {CoderThemeInstaller.PALETTE_DRACULA, "Dracula Pro", "#BD93F9", "#50FA7B", "#FF5555", "#FF79C6"},
            {CoderThemeInstaller.PALETTE_MATRIX, "Matrix Emerald", "#00FF9C", "#4ADE80", "#FF5F56", "#5EEAD4"},
            {CoderThemeInstaller.PALETTE_MONOKAI, "Monokai Dark", "#78DCE8", "#A9DC76", "#FF6188", "#FFD866"}
        };

        for (final String[] def : defs) {
            boolean active = def[0].equals(current);
            if (active) {
                String html =
                    "<font color='" + def[2] + "'>rehan</font>@<font color='" + def[5] + "'>termux</font>:<font color='" + def[3] + "'>~/hub</font><br/>" +
                    "<font color='" + def[2] + "'>></font> <font color='" + def[3] + "'>python</font> <font color='#E6EDF3'>proxy.py --port 8080</font><br/>" +
                    "<font color='" + def[4] + "'>[err:1]</font> <font color='#94A3B8'>demo typo highlight</font>";
                tvPreviewCode.setText(Html.fromHtml(html));
            }

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(active ? R.drawable.glass_chip_active : R.drawable.glass_card);
            row.setPadding(HubThemeHelper.dp(this, 14), HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 14), HubThemeHelper.dp(this, 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 0, HubThemeHelper.dp(this, 8));
            row.setLayoutParams(lp);

            TextView name = new TextView(this);
            name.setText(def[1]);
            name.setTag("font_mono_bold");
            name.setTextSize(12.5f);
            name.setTextColor(active ? 0xFF00E5FF : 0xFFE6EDF3);
            name.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(name);

            for (int i = 2; i <= 5; i++) {
                View dot = new View(this);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(Color.parseColor(def[i]));
                dot.setBackground(gd);
                int s = HubThemeHelper.dp(this, 12);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(s, s);
                dlp.setMargins(HubThemeHelper.dp(this, 5), 0, 0, 0);
                dot.setLayoutParams(dlp);
                row.addView(dot);
            }

            row.setOnClickListener(v -> {
                CoderThemeInstaller.writeColorsPreset(this, def[0]);
                TermuxActivity.updateTermuxActivityStyling(this, false);
                renderPalettes();
                Toast.makeText(this, def[1] + " theme applied!", Toast.LENGTH_SHORT).show();
            });
            HubThemeHelper.attachPressAnim(row);
            palettesContainer.addView(row);
        }
        HubThemeHelper.applyFontTree(palettesContainer, this);
    }

    private void refreshKeysSelection() {
        boolean coder = HubThemeHelper.prefs(this).getBoolean(HubThemeHelper.KEY_CODER_KEYS, true);
        btnKeysCoder.setBackgroundResource(coder ? R.drawable.glass_chip_active : R.drawable.glass_card);
        btnKeysClassic.setBackgroundResource(!coder ? R.drawable.glass_chip_active : R.drawable.glass_card);
    }

    private void refreshFishBadge() {
        boolean installed = CoderThemeInstaller.isFishInstalled(this);
        tvFishStatus.setText(installed ? "READY" : "INSTALL");
        tvFishStatus.setTextColor(installed ? 0xFF3FB950 : 0xFF00E5FF);
        tvFishStatus.setBackgroundResource(installed ? R.drawable.icon_badge_green : R.drawable.icon_badge_cyan);
    }
}
