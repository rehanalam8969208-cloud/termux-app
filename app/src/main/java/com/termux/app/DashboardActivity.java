package com.termux.app;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.termux.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private static final int REQ_PICK_WALLPAPER = 1001;
    private static final String PREFS_NAME = "rehan_hub_prefs";
    private static final String KEY_LIGHT_THEME = "light_theme";
    private static final String KEY_OVERLAY_LEVEL = "overlay_level";
    private static final String KEY_CUSTOM_CMDS = "custom_commands_json";
    private static final String WALLPAPER_FILE = "custom_bg.img";

    private SharedPreferences prefs;
    private ImageView bgImage;
    private View bgOverlay;
    private LinearLayout btnMenu, cardStatus, cardLinux, cardCommands, cardFiles, cardWallpaper;
    private TextView tvTitle, tvSubtitle, btnThemeToggle;
    private TextView tvStatusLabel, tvStatusValue;
    private TextView tvLinuxTitle, tvLinuxDesc;
    private TextView tvCmdTitle, tvCmdDesc;
    private TextView tvFilesTitle, tvFilesDesc;
    private TextView tvWallTitle, tvWallDesc;
    private ExtendedFloatingActionButton btnTerminal;

    private static class CommandItem {
        final String title;
        final String desc;
        final String cmd;
        final boolean isCustom;
        final int customIndex;

        CommandItem(String title, String desc, String cmd, boolean isCustom, int customIndex) {
            this.title = title;
            this.desc = desc;
            this.cmd = cmd;
            this.isCustom = isCustom;
            this.customIndex = customIndex;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        bgImage = findViewById(R.id.bg_image);
        bgOverlay = findViewById(R.id.bg_overlay);
        btnMenu = findViewById(R.id.btn_menu);
        tvTitle = findViewById(R.id.tv_title);
        tvSubtitle = findViewById(R.id.tv_subtitle);
        btnThemeToggle = findViewById(R.id.btn_theme_toggle);

        cardStatus = findViewById(R.id.card_status);
        tvStatusLabel = findViewById(R.id.tv_status_label);
        tvStatusValue = findViewById(R.id.tv_status_value);

        cardLinux = findViewById(R.id.card_linux);
        tvLinuxTitle = findViewById(R.id.tv_linux_title);
        tvLinuxDesc = findViewById(R.id.tv_linux_desc);

        cardCommands = findViewById(R.id.card_commands);
        tvCmdTitle = findViewById(R.id.tv_cmd_title);
        tvCmdDesc = findViewById(R.id.tv_cmd_desc);

        cardFiles = findViewById(R.id.card_files);
        tvFilesTitle = findViewById(R.id.tv_files_title);
        tvFilesDesc = findViewById(R.id.tv_files_desc);

        cardWallpaper = findViewById(R.id.card_wallpaper);
        tvWallTitle = findViewById(R.id.tv_wall_title);
        tvWallDesc = findViewById(R.id.tv_wall_desc);

        btnTerminal = findViewById(R.id.btn_open_terminal);

        btnTerminal.setOnClickListener(v -> openTermux());
        btnMenu.setOnClickListener(v -> showCommandHub());
        cardCommands.setOnClickListener(v -> showCommandHub());
        cardFiles.setOnClickListener(v -> openFileExplorer(getTermuxHomeDir()));
        cardWallpaper.setOnClickListener(v -> showWallpaperDialog());
        cardLinux.setOnClickListener(v -> showLinuxSetupDialog());

        btnThemeToggle.setOnClickListener(v -> {
            boolean isLight = prefs.getBoolean(KEY_LIGHT_THEME, false);
            prefs.edit().putBoolean(KEY_LIGHT_THEME, !isLight).apply();
            applyTheme();
        });

        loadWallpaper();
        applyTheme();
        updateSystemStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWallpaper();
        applyTheme();
        updateSystemStatus();
    }

    private boolean isLightTheme() {
        return prefs.getBoolean(KEY_LIGHT_THEME, false);
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()
        ));
    }

    private GradientDrawable makeGlassDrawable(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(radiusDp));
        gd.setStroke(dp(1), strokeColor);
        return gd;
    }

    private void applyTheme() {
        boolean light = isLightTheme();
        int overlayLevel = prefs.getInt(KEY_OVERLAY_LEVEL, 1);

        int overlayColor;
        if (light) {
            overlayColor = overlayLevel == 0 ? 0x44FFFFFF : (overlayLevel == 2 ? 0xB8FFFFFF : 0x80FFFFFF);
        } else {
            overlayColor = overlayLevel == 0 ? 0x44000000 : (overlayLevel == 2 ? 0xB8000000 : 0x77000000);
        }
        bgOverlay.setBackgroundColor(overlayColor);

        int cardFill = light ? 0xCCFFFFFF : 0x990D1117;
        int cardStroke = light ? 0x33000000 : 0x44FFFFFF;
        int primaryText = light ? 0xFF0D1117 : 0xFFFFFFFF;
        int secondaryText = light ? 0xFF37474F : 0xFFB0BEC5;

        cardStatus.setBackground(makeGlassDrawable(cardFill, cardStroke, 16));
        cardLinux.setBackground(makeGlassDrawable(cardFill, cardStroke, 18));
        cardCommands.setBackground(makeGlassDrawable(cardFill, cardStroke, 18));
        cardFiles.setBackground(makeGlassDrawable(cardFill, cardStroke, 18));
        cardWallpaper.setBackground(makeGlassDrawable(cardFill, cardStroke, 18));
        btnMenu.setBackground(makeGlassDrawable(cardFill, cardStroke, 12));
        btnThemeToggle.setBackground(makeGlassDrawable(cardFill, cardStroke, 12));

        for (int i = 0; i < btnMenu.getChildCount(); i++) {
            btnMenu.getChildAt(i).setBackgroundColor(primaryText);
        }

        tvTitle.setTextColor(primaryText);
        tvSubtitle.setTextColor(secondaryText);
        btnThemeToggle.setText(light ? "Dark" : "Light");
        btnThemeToggle.setTextColor(primaryText);

        tvStatusLabel.setTextColor(secondaryText);
        tvStatusValue.setTextColor(primaryText);

        tvLinuxTitle.setTextColor(primaryText);
        tvLinuxDesc.setTextColor(secondaryText);
        tvCmdTitle.setTextColor(primaryText);
        tvCmdDesc.setTextColor(secondaryText);
        tvFilesTitle.setTextColor(primaryText);
        tvFilesDesc.setTextColor(secondaryText);
        tvWallTitle.setTextColor(primaryText);
        tvWallDesc.setTextColor(secondaryText);

        btnTerminal.setBackgroundTintList(ColorStateList.valueOf(light ? 0xFF0D1117 : 0xFFFFFFFF));
        btnTerminal.setTextColor(light ? 0xFFFFFFFF : 0xFF000000);
    }

    private void updateSystemStatus() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            String ramText = "N/A";
            if (am != null) {
                am.getMemoryInfo(mi);
                double availRam = mi.availMem / (1024.0 * 1024.0 * 1024.0);
                double totalRam = mi.totalMem / (1024.0 * 1024.0 * 1024.0);
                ramText = String.format(Locale.US, "%.1f / %.1f GB free", availRam, totalRam);
            }

            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            double availGb = stat.getAvailableBytes() / (1024.0 * 1024.0 * 1024.0);
            String storageText = String.format(Locale.US, "%.1f GB free", availGb);

            tvStatusValue.setText("RAM: " + ramText + "  |  Disk: " + storageText);
        } catch (Exception e) {
            tvStatusValue.setText("Status ready");
        }
    }

    private File getCustomWallpaperFile() {
        return new File(getFilesDir(), WALLPAPER_FILE);
    }

    private void loadWallpaper() {
        File customFile = getCustomWallpaperFile();
        if (customFile.exists() && customFile.length() > 0) {
            Bitmap bmp = decodeSampledBitmap(customFile, 1080, 2400);
            if (bmp != null) {
                bgImage.setImageBitmap(bmp);
                return;
            }
        }
        bgImage.setImageResource(R.drawable.rehan);
    }

    private Bitmap decodeSampledBitmap(File file, int reqWidth, int reqHeight) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), options);

            int inSampleSize = 1;
            if (options.outHeight > reqHeight || options.outWidth > reqWidth) {
                int halfHeight = options.outHeight / 2;
                int halfWidth = options.outWidth / 2;
                while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2;
                }
            }
            options.inJustDecodeBounds = false;
            options.inSampleSize = inSampleSize;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean copyUriToFile(Uri uri, File destFile) {
        try (InputStream in = getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(destFile)) {
            if (in == null) return false;
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.flush();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_WALLPAPER && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            if (copyUriToFile(uri, getCustomWallpaperFile())) {
                loadWallpaper();
                Toast.makeText(this, "Dashboard wallpaper update ho gaya!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Photo load nahi ho paayi, dusri photo try karein", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showWallpaperDialog() {
        String[] options = new String[]{
            "Gallery se photo chunein",
            "Overlay Darkness: Light",
            "Overlay Darkness: Medium",
            "Overlay Darkness: Dark",
            "Default wallpaper (rehan.webp) wapas laayein"
        };

        new AlertDialog.Builder(this)
            .setTitle("Wallpaper & Theme")
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("image/*");
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        startActivityForResult(intent, REQ_PICK_WALLPAPER);
                    } catch (Exception e) {
                        Toast.makeText(this, "Gallery open nahi ho paayi", Toast.LENGTH_SHORT).show();
                    }
                } else if (which == 1) {
                    prefs.edit().putInt(KEY_OVERLAY_LEVEL, 0).apply();
                    applyTheme();
                } else if (which == 2) {
                    prefs.edit().putInt(KEY_OVERLAY_LEVEL, 1).apply();
                    applyTheme();
                } else if (which == 3) {
                    prefs.edit().putInt(KEY_OVERLAY_LEVEL, 2).apply();
                    applyTheme();
                } else if (which == 4) {
                    File f = getCustomWallpaperFile();
                    if (f.exists()) f.delete();
                    loadWallpaper();
                    Toast.makeText(this, "Default wallpaper set ho gaya", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private String getLinuxSetupCommand() {
        return "mkdir -p ~/.termux && printf '"
            + "foreground=#E6EDF3\\n"
            + "cursor=#00FFCC\\n"
            + "color0=#161B22\\n"
            + "color1=#FF7B72\\n"
            + "color2=#3FB950\\n"
            + "color3=#D29922\\n"
            + "color4=#58A6FF\\n"
            + "color5=#BC8CFF\\n"
            + "color6=#39C5CF\\n"
            + "color7=#B1BAC4\\n"
            + "color8=#6E7681\\n"
            + "color9=#FFA198\\n"
            + "color10=#56D364\\n"
            + "color11=#E3B341\\n"
            + "color12=#79C0FF\\n"
            + "color13=#D2A8FF\\n"
            + "color14=#56D4DD\\n"
            + "color15=#FFFFFF\\n"
            + "' > ~/.termux/colors.properties && termux-reload-settings && pkg install -y fish && chsh -s fish && echo 'Done! Termux restart karein'";
    }

    private void showLinuxSetupDialog() {
        String cmd = getLinuxSetupCommand();
        new AlertDialog.Builder(this)
            .setTitle("Linux Colorful Terminal Setup")
            .setMessage("Isse Termux mein:\n\n"
                + "1. Neon Dark color palette (green, cyan, red, yellow) lagega\n"
                + "2. Fish shell install hokar default ban jayega\n"
                + "3. Type karte hi sahi commands green, typo red aur auto-suggestions grey dikhengi\n\n"
                + "Button dabane par command copy hoga aur Terminal khul jayega — wahan Paste karke Enter dabayein.")
            .setPositiveButton("Copy & Open Terminal", (d, w) -> copyAndOpenTermux("Linux setup command", cmd))
            .setNeutralButton("Only Solid Dark BG", (d, w) -> {
                String solidCmd = cmd.replace("foreground=#E6EDF3", "background=#0D1117\\nforeground=#E6EDF3");
                copyAndOpenTermux("Dark Linux setup", solidCmd);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void openTermux() {
        Intent intent = new Intent(DashboardActivity.this, TermuxActivity.class);
        startActivity(intent);
    }

    private void copyToClipboard(String label, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
        }
    }

    private void copyAndOpenTermux(String label, String command) {
        copyToClipboard(label, command);
        Toast.makeText(this, label + " copied! Terminal mein Paste karke Enter dabayein", Toast.LENGTH_LONG).show();
        openTermux();
    }

    private List<CommandItem> getAllCommands() {
        List<CommandItem> list = new ArrayList<>();
        list.add(new CommandItem(
            "Linux Colorful Terminal",
            "Fish shell + syntax highlighting + neon colors.properties",
            getLinuxSetupCommand(),
            false, -1
        ));
        list.add(new CommandItem(
            "Start Local Proxy",
            "python ~/proxy.py chalakar local server start karein",
            "python ~/proxy.py",
            false, -1
        ));
        list.add(new CommandItem(
            "Update Termux Packages",
            "Sabhi installed tools aur packages ko update karein",
            "pkg update -y && pkg upgrade -y",
            false, -1
        ));
        list.add(new CommandItem(
            "Setup Phone Storage",
            "Gallery aur Download folder ko ~/storage mein link karein",
            "termux-setup-storage",
            false, -1
        ));
        list.add(new CommandItem(
            "Check Disk & RAM",
            "Termux mein free storage aur memory report dekhein",
            "df -h && free -h",
            false, -1
        ));
        list.add(new CommandItem(
            "Colored File List",
            "Hidden files samet sabhi folders rangin dekhein",
            "ls -la --color=auto",
            false, -1
        ));

        JSONArray customArr = loadCustomCommandsArray();
        for (int i = 0; i < customArr.length(); i++) {
            JSONObject obj = customArr.optJSONObject(i);
            if (obj != null) {
                list.add(new CommandItem(
                    obj.optString("title", "Custom Command"),
                    obj.optString("desc", ""),
                    obj.optString("cmd", ""),
                    true, i
                ));
            }
        }
        return list;
    }

    private JSONArray loadCustomCommandsArray() {
        String raw = prefs.getString(KEY_CUSTOM_CMDS, "[]");
        try {
            return new JSONArray(raw);
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void saveCustomCommand(String title, String desc, String cmd) {
        JSONArray arr = loadCustomCommandsArray();
        JSONObject obj = new JSONObject();
        try {
            obj.put("title", title);
            obj.put("desc", desc);
            obj.put("cmd", cmd);
            arr.put(obj);
            prefs.edit().putString(KEY_CUSTOM_CMDS, arr.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    private void deleteCustomCommand(int index) {
        JSONArray arr = loadCustomCommandsArray();
        if (index >= 0 && index < arr.length()) {
            arr.remove(index);
            prefs.edit().putString(KEY_CUSTOM_CMDS, arr.toString()).apply();
        }
    }

    private void showCommandHub() {
        boolean light = isLightTheme();
        int bgColor = light ? 0xFFF5F7FA : 0xFF0D1117;
        int cardBg = light ? 0xFFFFFFFF : 0xFF161B22;
        int strokeColor = light ? 0x22000000 : 0x33FFFFFF;
        int textPrimary = light ? 0xFF0D1117 : 0xFFE6EDF3;
        int textSecondary = light ? 0xFF546E7A : 0xFF8B949E;
        int accent = light ? 0xFF0D47A1 : 0xFF58A6FF;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bgColor);
        root.setPadding(dp(16), dp(14), dp(16), dp(12));

        TextView header = new TextView(this);
        header.setText("Command Hub");
        header.setTextColor(textPrimary);
        header.setTextSize(19);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(header);

        TextView sub = new TextView(this);
        sub.setText("Tap karke command copy karein aur Terminal mein Paste karein");
        sub.setTextColor(textSecondary);
        sub.setTextSize(12);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        subLp.setMargins(0, dp(2), 0, dp(10));
        sub.setLayoutParams(subLp);
        root.addView(sub);

        ScrollView scroll = new ScrollView(this);
        LinearLayout listLayout = new LinearLayout(this);
        listLayout.setOrientation(LinearLayout.VERTICAL);

        final AlertDialog[] dialogHolder = new AlertDialog[1];

        for (final CommandItem item : getAllCommands()) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(makeGlassDrawable(cardBg, strokeColor, 12));
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 0, dp(10));
            card.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText(item.isCustom ? item.title + " [Custom]" : item.title);
            t.setTextColor(textPrimary);
            t.setTextSize(15);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(t);

            if (!TextUtils.isEmpty(item.desc)) {
                TextView d = new TextView(this);
                d.setText(item.desc);
                d.setTextColor(textSecondary);
                d.setTextSize(12);
                d.setPadding(0, dp(3), 0, dp(4));
                card.addView(d);
            }

            TextView c = new TextView(this);
            c.setText(item.cmd.length() > 80 ? item.cmd.substring(0, 80) + "..." : item.cmd);
            c.setTextColor(accent);
            c.setTextSize(11);
            c.setTypeface(Typeface.MONOSPACE);
            card.addView(c);

            card.setOnClickListener(v -> {
                if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                copyAndOpenTermux(item.title, item.cmd);
            });

            if (item.isCustom) {
                TextView del = new TextView(this);
                del.setText("Delete");
                del.setTextColor(0xFFFF6B6B);
                del.setTextSize(12);
                del.setPadding(0, dp(6), 0, 0);
                del.setOnClickListener(v -> {
                    deleteCustomCommand(item.customIndex);
                    if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                    showCommandHub();
                });
                card.addView(del);
            }

            listLayout.addView(card);
        }

        scroll.addView(listLayout);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(340)
        );
        scroll.setLayoutParams(scrollLp);
        root.addView(scroll);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(root)
            .setPositiveButton("+ Add Command", (d, w) -> showAddCommandDialog())
            .setNegativeButton("Close", null)
            .create();
        dialogHolder[0] = dialog;
        dialog.show();
    }

    private void showAddCommandDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(12), dp(20), dp(6));

        final EditText etTitle = new EditText(this);
        etTitle.setHint("Command ka naam (e.g. Run Server)");
        layout.addView(etTitle);

        final EditText etDesc = new EditText(this);
        etDesc.setHint("Yeh command kya kaam karega?");
        layout.addView(etDesc);

        final EditText etCmd = new EditText(this);
        etCmd.setHint("Exact command (e.g. python ~/app.py)");
        etCmd.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etCmd.setTypeface(Typeface.MONOSPACE);
        layout.addView(etCmd);

        new AlertDialog.Builder(this)
            .setTitle("Naya Command Jodein")
            .setView(layout)
            .setPositiveButton("Save", (d, w) -> {
                String title = etTitle.getText().toString().trim();
                String desc = etDesc.getText().toString().trim();
                String cmd = etCmd.getText().toString().trim();
                if (title.isEmpty() || cmd.isEmpty()) {
                    Toast.makeText(this, "Naam aur command dono zaroori hain", Toast.LENGTH_SHORT).show();
                    return;
                }
                saveCustomCommand(title, desc, cmd);
                Toast.makeText(this, "Command save ho gaya!", Toast.LENGTH_SHORT).show();
                showCommandHub();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private File getTermuxHomeDir() {
        File home = new File(getFilesDir(), "home");
        if (home.exists() && home.isDirectory()) return home;
        return getFilesDir();
    }

    private void openFileExplorer(final File currentDir) {
        boolean light = isLightTheme();
        int bgColor = light ? 0xFFF5F7FA : 0xFF0D1117;
        int rowBg = light ? 0xFFFFFFFF : 0xFF161B22;
        int strokeColor = light ? 0x22000000 : 0x33FFFFFF;
        int textPrimary = light ? 0xFF0D1117 : 0xFFE6EDF3;
        int textSecondary = light ? 0xFF546E7A : 0xFF8B949E;
        int dirColor = light ? 0xFF1565C0 : 0xFF58A6FF;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bgColor);
        root.setPadding(dp(14), dp(14), dp(14), dp(10));

        TextView pathView = new TextView(this);
        pathView.setText(currentDir.getAbsolutePath());
        pathView.setTextColor(dirColor);
        pathView.setTextSize(12);
        pathView.setTypeface(Typeface.MONOSPACE);
        pathView.setPadding(0, 0, 0, dp(8));
        root.addView(pathView);

        final AlertDialog[] dialogHolder = new AlertDialog[1];

        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setPadding(0, 0, 0, dp(10));

        navRow.addView(makeSmallChip("Up", rowBg, strokeColor, textPrimary, v -> {
            File parent = currentDir.getParentFile();
            if (parent != null && parent.canRead()) {
                if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                openFileExplorer(parent);
            } else {
                Toast.makeText(this, "Upar folder readable nahi hai", Toast.LENGTH_SHORT).show();
            }
        }));
        navRow.addView(makeSmallChip("Home", rowBg, strokeColor, textPrimary, v -> {
            if (dialogHolder[0] != null) dialogHolder[0].dismiss();
            openFileExplorer(getTermuxHomeDir());
        }));
        navRow.addView(makeSmallChip("SD", rowBg, strokeColor, textPrimary, v -> {
            File sd = Environment.getExternalStorageDirectory();
            if (sd != null && sd.exists()) {
                if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                openFileExplorer(sd);
            }
        }));
        navRow.addView(makeSmallChip("+ File", rowBg, strokeColor, dirColor, v -> {
            if (dialogHolder[0] != null) dialogHolder[0].dismiss();
            showCreateFileDialog(currentDir);
        }));
        root.addView(navRow);

        ScrollView scroll = new ScrollView(this);
        LinearLayout listLayout = new LinearLayout(this);
        listLayout.setOrientation(LinearLayout.VERTICAL);

        File[] files = currentDir.listFiles();
        if (files == null) {
            TextView msg = new TextView(this);
            msg.setText("Folder open nahi hua (Permission check karein: Command Hub se 'Setup Phone Storage' chalayein).");
            msg.setTextColor(textSecondary);
            msg.setTextSize(13);
            msg.setPadding(dp(4), dp(12), dp(4), dp(12));
            listLayout.addView(msg);
        } else if (files.length == 0) {
            TextView msg = new TextView(this);
            msg.setText("Yeh folder khali hai.");
            msg.setTextColor(textSecondary);
            msg.setTextSize(13);
            msg.setPadding(dp(4), dp(12), dp(4), dp(12));
            listLayout.addView(msg);
        } else {
            Arrays.sort(files, (a, b) -> {
                if (a.isDirectory() && !b.isDirectory()) return -1;
                if (!a.isDirectory() && b.isDirectory()) return 1;
                return a.getName().compareToIgnoreCase(b.getName());
            });

            for (final File f : files) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(makeGlassDrawable(rowBg, strokeColor, 10));
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                );
                rlp.setMargins(0, 0, 0, dp(6));
                row.setLayoutParams(rlp);

                TextView tag = new TextView(this);
                tag.setText(f.isDirectory() ? "[DIR]" : "[FILE]");
                tag.setTextColor(f.isDirectory() ? dirColor : textSecondary);
                tag.setTextSize(10);
                tag.setTypeface(Typeface.MONOSPACE);
                tag.setPadding(0, 0, dp(8), 0);
                row.addView(tag);

                TextView name = new TextView(this);
                String label = f.isDirectory() ? f.getName() : f.getName() + " (" + formatSize(f.length()) + ")";
                name.setText(label);
                name.setTextColor(textPrimary);
                name.setTextSize(13);
                row.addView(name);

                row.setOnClickListener(v -> {
                    if (f.isDirectory()) {
                        if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                        openFileExplorer(f);
                    } else {
                        showFileActionDialog(f, currentDir, dialogHolder[0]);
                    }
                });

                listLayout.addView(row);
            }
        }

        scroll.addView(listLayout);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(340)
        ));
        root.addView(scroll);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("File Explorer")
            .setView(root)
            .setPositiveButton("Open in Termux", (d, w) ->
                copyAndOpenTermux("cd command", "cd '" + currentDir.getAbsolutePath() + "'")
            )
            .setNegativeButton("Close", null)
            .create();
        dialogHolder[0] = dialog;
        dialog.show();
    }

    private TextView makeSmallChip(String text, int bg, int stroke, int textColor, View.OnClickListener listener) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(textColor);
        tv.setTextSize(12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setBackground(makeGlassDrawable(bg, stroke, 8));
        tv.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, dp(8), 0);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(listener);
        return tv;
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private void showFileActionDialog(final File file, final File currentDir, final AlertDialog parentDialog) {
        String[] actions = new String[]{"Preview Content", "Copy Full Path", "Delete File"};
        new AlertDialog.Builder(this)
            .setTitle(file.getName())
            .setItems(actions, (d, which) -> {
                if (which == 0) {
                    showFilePreview(file);
                } else if (which == 1) {
                    copyToClipboard("File path", file.getAbsolutePath());
                    Toast.makeText(this, "Path copy ho gaya!", Toast.LENGTH_SHORT).show();
                } else if (which == 2) {
                    new AlertDialog.Builder(this)
                        .setTitle("Delete karein?")
                        .setMessage(file.getName() + " hamesha ke liye delete ho jayegi.")
                        .setPositiveButton("Delete", (d2, w2) -> {
                            boolean ok = file.delete();
                            Toast.makeText(this, ok ? "Delete ho gaya" : "Delete nahi ho paaya", Toast.LENGTH_SHORT).show();
                            if (parentDialog != null) parentDialog.dismiss();
                            openFileExplorer(currentDir);
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                }
            })
            .show();
    }

    private void showFilePreview(File file) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file)))) {
            char[] buf = new char[1024];
            int read;
            int total = 0;
            while ((read = br.read(buf)) != -1 && total < 32768) {
                sb.append(buf, 0, read);
                total += read;
            }
            if (total >= 32768) {
                sb.append("\n\n... (Preview truncated at 32 KB)");
            }
        } catch (Exception e) {
            sb.append("File read nahi ho paayi: ").append(e.getMessage());
        }

        ScrollView sv = new ScrollView(this);
        sv.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView tv = new TextView(this);
        tv.setText(sb.toString());
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(12);
        tv.setTextColor(isLightTheme() ? Color.BLACK : Color.parseColor("#E6EDF3"));
        tv.setTextIsSelectable(true);
        sv.setBackgroundColor(isLightTheme() ? Color.WHITE : Color.parseColor("#0D1117"));
        sv.addView(tv);

        final String content = sb.toString();
        new AlertDialog.Builder(this)
            .setTitle(file.getName())
            .setView(sv)
            .setPositiveButton("Copy Text", (d, w) -> {
                copyToClipboard(file.getName(), content);
                Toast.makeText(this, "Text copy ho gaya", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void showCreateFileDialog(final File currentDir) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(12), dp(20), dp(6));

        final EditText etName = new EditText(this);
        etName.setHint("File name (e.g. script.py)");
        layout.addView(etName);

        final EditText etBody = new EditText(this);
        etBody.setHint("Initial code/text (optional)");
        etBody.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etBody.setTypeface(Typeface.MONOSPACE);
        layout.addView(etBody);

        new AlertDialog.Builder(this)
            .setTitle("New File Banayein")
            .setView(layout)
            .setPositiveButton("Create", (d, w) -> {
                String name = etName.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(this, "File name daalein", Toast.LENGTH_SHORT).show();
                    return;
                }
                File out = new File(currentDir, name);
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(etBody.getText().toString().getBytes());
                    Toast.makeText(this, name + " ban gayi!", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
                openFileExplorer(currentDir);
            })
            .setNegativeButton("Cancel", (d, w) -> openFileExplorer(currentDir))
            .show();
    }
}
