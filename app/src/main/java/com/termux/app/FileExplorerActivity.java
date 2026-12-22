package com.termux.app;

import android.Manifest;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.termux.R;
import com.termux.rehan.FileOpenerHelper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

public class FileExplorerActivity extends AppCompatActivity {

    private static final int REQ_STORAGE_PERM = 9002;
    private static final long MAX_EDITABLE_BYTES = 1024L * 1024L;

    private ImageView bgImage;
    private View bgOverlay;
    private TextView tvCurrentPath;
    private LinearLayout filesContainer;
    private File currentDir;
    private File activeRoot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HubThemeHelper.applyDarkSystemBars(this);
        setContentView(R.layout.activity_file_explorer);

        bgImage = findViewById(R.id.bg_image);
        bgOverlay = findViewById(R.id.bg_overlay);
        tvCurrentPath = findViewById(R.id.tv_current_path);
        filesContainer = findViewById(R.id.files_container);

        renameHeaderTitle(getWindow().getDecorView());

        ImageButton btnBack = findViewById(R.id.btn_back);
        LinearLayout btnNew = findViewById(R.id.btn_new_item);
        View chipUp = findViewById(R.id.chip_up);
        View chipHome = findViewById(R.id.chip_home);
        View chipSd = findViewById(R.id.chip_sd);
        View chipOpenTerm = findViewById(R.id.chip_open_term);

        if (chipSd != null) {
            chipSd.setVisibility(View.VISIBLE);
            chipSd.setOnClickListener(v -> openPhoneStorage());
            HubThemeHelper.attachPressAnim(chipSd);
        }

        btnBack.setOnClickListener(v -> HubThemeHelper.finishWithSlide(this));
        btnNew.setOnClickListener(v -> showNewItemDialog());
        chipUp.setOnClickListener(v -> goUp());
        chipHome.setOnClickListener(v -> {
            activeRoot = getWorkspaceDir();
            loadDir(activeRoot);
        });
        chipOpenTerm.setOnClickListener(v -> {
            String safePath = currentDir.getAbsolutePath().replace("'", "'\\''");
            HubThemeHelper.openTerminal(this, "cd '" + safePath + "' && ls -la --color=auto");
        });

        HubThemeHelper.attachPressAnim(btnBack);
        HubThemeHelper.attachPressAnim(btnNew);
        HubThemeHelper.attachPressAnim(chipUp);
        HubThemeHelper.attachPressAnim(chipHome);
        HubThemeHelper.attachPressAnim(chipOpenTerm);

        HubThemeHelper.applyFontTree(getWindow().getDecorView(), this);
        HubThemeHelper.applyWallpaper(this, bgImage, bgOverlay, false);

        activeRoot = getWorkspaceDir();
        loadDir(activeRoot);
    }

    private void renameHeaderTitle(View root) {
        if (root instanceof TextView) {
            TextView tv = (TextView) root;
            CharSequence txt = tv.getText();
            if (txt != null && txt.toString().toLowerCase(Locale.US).contains("file explorer")) {
                tv.setText("Code Editor");
            }
        } else if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                renameHeaderTitle(vg.getChildAt(i));
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        HubThemeHelper.applyWallpaper(this, bgImage, bgOverlay, false);
        if (hasStorageAccess()) {
            new Thread(() -> {
                try {
                    TermuxInstaller.setupStorageSymlinks(FileExplorerActivity.this);
                } catch (Throwable ignored) {
                }
            }).start();
        }
        if (currentDir != null) loadDir(currentDir);
    }

    @Override
    public void onBackPressed() {
        if (currentDir != null && activeRoot != null && !currentDir.equals(activeRoot) && currentDir.getParentFile() != null) {
            loadDir(currentDir.getParentFile());
        } else {
            HubThemeHelper.finishWithSlide(this);
        }
    }

    private boolean hasStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                } catch (Exception ignored) {
                    Toast.makeText(this, "Settings se Storage permission allow karein", Toast.LENGTH_LONG).show();
                }
            }
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    REQ_STORAGE_PERM);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE_PERM && hasStorageAccess()) {
            Toast.makeText(this, "File Access Allowed!", Toast.LENGTH_SHORT).show();
            openPhoneStorage();
        }
    }

    private void openPhoneStorage() {
        if (!hasStorageAccess()) {
            Toast.makeText(this, "Phone files browse karne ke liye File Access allow karein", Toast.LENGTH_SHORT).show();
            requestAllFilesAccess();
            return;
        }
        File sd = Environment.getExternalStorageDirectory();
        if (sd != null && sd.exists()) {
            activeRoot = sd;
            loadDir(sd);
        } else {
            Toast.makeText(this, "Phone storage access nahi mila", Toast.LENGTH_SHORT).show();
        }
    }

    private File getWorkspaceDir() {
        File home = CoderThemeInstaller.getHomeDir(this);
        File ws = new File(home, "Workspace");
        if (!ws.exists()) {
            //noinspection ResultOfMethodCallIgnored
            ws.mkdirs();
        }
        return ws;
    }

    private void goUp() {
        if (currentDir == null) return;
        File home = CoderThemeInstaller.getHomeDir(this);
        File sd = Environment.getExternalStorageDirectory();

        if ((activeRoot != null && currentDir.equals(activeRoot))
                || currentDir.equals(home)
                || (sd != null && currentDir.equals(sd))) {
            Toast.makeText(this, "Aap root folder mein hain", Toast.LENGTH_SHORT).show();
            return;
        }
        File parent = currentDir.getParentFile();
        if (parent != null && parent.canRead()) {
            loadDir(parent);
        } else {
            loadDir(activeRoot != null ? activeRoot : getWorkspaceDir());
        }
    }

    private void loadDir(File dir) {
        if (dir == null) return;
        currentDir = dir;

        File ws = getWorkspaceDir();
        File sd = Environment.getExternalStorageDirectory();
        String abs = dir.getAbsolutePath();
        if (abs.startsWith(ws.getAbsolutePath())) {
            tvCurrentPath.setText("~/Workspace" + abs.substring(ws.getAbsolutePath().length()));
        } else if (sd != null && abs.startsWith(sd.getAbsolutePath())) {
            tvCurrentPath.setText("/sdcard" + abs.substring(sd.getAbsolutePath().length()));
        } else {
            tvCurrentPath.setText(abs);
        }

        filesContainer.removeAllViews();

        if (!hasStorageAccess()) {
            addPermissionBannerCard();
        }

        File[] files = dir.listFiles();

        if (files == null || files.length == 0) {
            TextView empty = new TextView(this);
            empty.setText("// Folder khaali hai — upar '+ New' se nayi code file ya folder banayein.\n// Phone ki files ke liye SD / Storage button dabayein.");
            empty.setTag("font_mono");
            empty.setTextColor(0xFF94A3B8);
            empty.setTextSize(12);
            empty.setPadding(HubThemeHelper.dp(this, 8), HubThemeHelper.dp(this, 24), HubThemeHelper.dp(this, 8), HubThemeHelper.dp(this, 24));
            filesContainer.addView(empty);
            HubThemeHelper.applyFontTree(filesContainer, this);
            return;
        }

        Arrays.sort(files, (a, b) -> {
            if (a.isDirectory() && !b.isDirectory()) return -1;
            if (!a.isDirectory() && b.isDirectory()) return 1;
            return a.getName().compareToIgnoreCase(b.getName());
        });

        for (final File f : files) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.glass_card);
            row.setClickable(true);
            row.setFocusable(true);
            row.setLongClickable(true);
            row.setPadding(HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 14), HubThemeHelper.dp(this, 12));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rlp.setMargins(0, 0, 0, HubThemeHelper.dp(this, 8));
            row.setLayoutParams(rlp);

            FrameLayout badge = new FrameLayout(this);
            int bSize = HubThemeHelper.dp(this, 38);
            badge.setLayoutParams(new LinearLayout.LayoutParams(bSize, bSize));

            ImageView icon = new ImageView(this);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(
                HubThemeHelper.dp(this, 18), HubThemeHelper.dp(this, 18), Gravity.CENTER
            );
            icon.setLayoutParams(ilp);
            if (f.isDirectory()) {
                badge.setBackgroundResource(R.drawable.icon_badge_cyan);
                icon.setImageResource(R.drawable.ic_hub_folder);
                icon.setColorFilter(0xFF00E5FF);
            } else {
                int fileTint = getFileTint(f.getName());
                badge.setBackgroundResource(fileTint == 0xFF3FB950 ? R.drawable.icon_badge_green :
                    (fileTint == 0xFFC084FC ? R.drawable.icon_badge_purple : R.drawable.icon_badge_cyan));
                icon.setImageResource(R.drawable.ic_hub_file);
                icon.setColorFilter(fileTint);
            }
            badge.addView(icon);
            row.addView(badge);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            infoLp.setMargins(HubThemeHelper.dp(this, 12), 0, HubThemeHelper.dp(this, 6), 0);
            info.setLayoutParams(infoLp);

            TextView tvName = new TextView(this);
            tvName.setText(f.getName());
            tvName.setTag("font_mono_bold");
            tvName.setTextColor(0xFFE6EDF3);
            tvName.setTextSize(13f);
            tvName.setSingleLine(true);
            info.addView(tvName);

            TextView tvMeta = new TextView(this);
            tvMeta.setTag("font_mono");
            tvMeta.setTextColor(0xFF64748B);
            tvMeta.setTextSize(10f);
            String actionHint = f.isDirectory() ? "FOLDER  •  Tap to open"
                    : (isCodeOrTextFile(f) ? formatSize(f.length()) + "  •  Tap to Edit Code"
                    : formatSize(f.length()) + "  •  Long press for options");
            tvMeta.setText(actionHint);
            info.addView(tvMeta);
            row.addView(info);

            row.setOnClickListener(v -> {
                if (f.isDirectory()) {
                    loadDir(f);
                } else if (isCodeOrTextFile(f)) {
                    openCodeEditorDialog(f);
                } else {
                    FileOpenerHelper.openFile(this, f);
                }
            });

            row.setOnLongClickListener(v -> {
                showLongPressMenu(f);
                return true;
            });

            HubThemeHelper.attachPressAnim(row);
            filesContainer.addView(row);
        }

        HubThemeHelper.applyFontTree(filesContainer, this);
        HubThemeHelper.animateStaggeredChildren(filesContainer, this);
    }

    private void addPermissionBannerCard() {
        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xDD111C2E);
        bg.setCornerRadius(HubThemeHelper.dp(this, 14));
        bg.setStroke(HubThemeHelper.dp(this, 1), 0x883FB950);
        banner.setBackground(bg);
        banner.setPadding(HubThemeHelper.dp(this, 14), HubThemeHelper.dp(this, 12),
                HubThemeHelper.dp(this, 14), HubThemeHelper.dp(this, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, HubThemeHelper.dp(this, 12));
        banner.setLayoutParams(lp);

        TextView tvHead = new TextView(this);
        tvHead.setText("Allow File Access (Phone & Termux)");
        tvHead.setTextColor(0xFF3FB950);
        tvHead.setTextSize(13.5f);
        tvHead.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        banner.addView(tvHead);

        TextView tvSub = new TextView(this);
        tvSub.setText("Downloads, /sdcard aur sabhi code files ko browse aur edit karne ke liye access allow karein.");
        tvSub.setTextColor(0xFFCBD5E1);
        tvSub.setTextSize(12f);
        tvSub.setPadding(0, HubThemeHelper.dp(this, 4), 0, HubThemeHelper.dp(this, 10));
        banner.addView(tvSub);

        Button btnAllow = makeMenuBtn("Allow File Access Now", 0xFF16A34A);
        btnAllow.setOnClickListener(v -> requestAllFilesAccess());
        banner.addView(btnAllow);

        filesContainer.addView(banner);
    }

    private boolean isCodeOrTextFile(File f) {
        if (f == null || f.isDirectory()) return false;
        String lower = f.getName().toLowerCase(Locale.US);
        String[] exts = {
            ".py", ".java", ".kt", ".js", ".ts", ".jsx", ".tsx", ".json",
            ".xml", ".html", ".htm", ".css", ".scss", ".sh", ".bash", ".zsh",
            ".txt", ".md", ".lua", ".c", ".cpp", ".cc", ".h", ".hpp",
            ".yml", ".yaml", ".toml", ".ini", ".cfg", ".conf", ".env",
            ".gradle", ".properties", ".sql", ".csv", ".log", ".php", ".rb",
            ".go", ".rs", ".dart", ".gitignore", ".ovpn"
        };
        for (String ext : exts) {
            if (lower.endsWith(ext)) return true;
        }
        return !lower.contains(".") && f.length() <= 128 * 1024;
    }

    private void openCodeEditorDialog(final File file) {
        if (file.length() > MAX_EDITABLE_BYTES) {
            Toast.makeText(this, "File 1 MB se badi hai — editor mein open nahi ho sakti.", Toast.LENGTH_LONG).show();
            return;
        }
        final String originalContent = readTextFile(file);
        if (originalContent == null) {
            Toast.makeText(this, "File read nahi ho paayi (permission check karein).", Toast.LENGTH_SHORT).show();
            return;
        }

        final Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF070B14);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(0xFF0F172A);
        topBar.setPadding(HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 10),
                HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 10));

        Button btnClose = makeCompactBtn("Close", 0xFF334155, 0xFFE2E8F0);
        topBar.addView(btnClose);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tLp.setMargins(HubThemeHelper.dp(this, 10), 0, HubThemeHelper.dp(this, 10), 0);
        titleBox.setLayoutParams(tLp);

        TextView tvFileName = new TextView(this);
        tvFileName.setText(file.getName());
        tvFileName.setTextColor(0xFF00E5FF);
        tvFileName.setTextSize(14f);
        tvFileName.setSingleLine(true);
        tvFileName.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        titleBox.addView(tvFileName);

        final TextView tvStats = new TextView(this);
        tvStats.setTextColor(0xFF94A3B8);
        tvStats.setTextSize(10f);
        tvStats.setTypeface(Typeface.MONOSPACE);
        titleBox.addView(tvStats);
        topBar.addView(titleBox);

        String lower = file.getName().toLowerCase(Locale.US);
        boolean runnable = lower.endsWith(".py") || lower.endsWith(".sh") || lower.endsWith(".js");
        Button btnRun = null;
        if (runnable) {
            btnRun = makeCompactBtn("Run", 0xFF0284C7, 0xFFFFFFFF);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, HubThemeHelper.dp(this, 36));
            rLp.setMargins(0, 0, HubThemeHelper.dp(this, 6), 0);
            btnRun.setLayoutParams(rLp);
            topBar.addView(btnRun);
        }

        Button btnSave = makeCompactBtn("Save", 0xFF16A34A, 0xFFFFFFFF);
        topBar.addView(btnSave);
        root.addView(topBar);

        View divider = new View(this);
        divider.setBackgroundColor(0x3300E5FF);
        divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, HubThemeHelper.dp(this, 1)));
        root.addView(divider);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scroll.setLayoutParams(sLp);

        final EditText etCode = new EditText(this);
        etCode.setText(originalContent);
        etCode.setTextColor(0xFFE6EDF3);
        etCode.setHintTextColor(0xFF475569);
        etCode.setHint("// Start typing code here...");
        etCode.setTextSize(13f);
        etCode.setTypeface(Typeface.MONOSPACE);
        etCode.setGravity(Gravity.TOP | Gravity.START);
        etCode.setBackgroundColor(0xFF070B14);
        etCode.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etCode.setPadding(HubThemeHelper.dp(this, 14), HubThemeHelper.dp(this, 14),
                HubThemeHelper.dp(this, 14), HubThemeHelper.dp(this, 120));
        etCode.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        scroll.addView(etCode);
        root.addView(scroll);

        final boolean[] isDirty = new boolean[]{false};
        Runnable updateStats = () -> {
            String txt = etCode.getText().toString();
            int lines = txt.isEmpty() ? 1 : txt.split("\n", -1).length;
            tvStats.setText(lines + " lines  •  " + txt.length() + " chars" + (isDirty[0] ? "  •  UNSAVED" : "  •  SAVED"));
            tvStats.setTextColor(isDirty[0] ? 0xFFF59E0B : 0xFF3FB950);
        };
        updateStats.run();

        etCode.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                isDirty[0] = true;
                updateStats.run();
            }
        });

        btnSave.setOnClickListener(v -> {
            if (saveTextFile(file, etCode.getText().toString(), true)) {
                isDirty[0] = false;
                updateStats.run();
                loadDir(currentDir);
            }
        });

        if (btnRun != null) {
            btnRun.setOnClickListener(v -> {
                if (saveTextFile(file, etCode.getText().toString(), false)) {
                    isDirty[0] = false;
                    dialog.dismiss();
                    runFileInTerminal(file);
                }
            });
        }

        btnClose.setOnClickListener(v -> dialog.dismiss());

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        dialog.show();
    }

    private Button makeCompactBtn(String text, int bgColor, int txtColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(txtColor);
        b.setTextSize(12.5f);
        b.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bgColor);
        d.setCornerRadius(HubThemeHelper.dp(this, 8));
        b.setBackground(d);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 6),
                HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 6));
        b.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, HubThemeHelper.dp(this, 36)));
        return b;
    }

    private String readTextFile(File file) {
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(file);
            byte[] data = new byte[(int) file.length()];
            int offset = 0;
            while (offset < data.length) {
                int read = fis.read(data, offset, data.length - offset);
                if (read == -1) break;
                offset += read;
            }
            return new String(data, 0, offset, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        } finally {
            if (fis != null) try { fis.close(); } catch (Exception ignored) {}
        }
    }

    private void runFileInTerminal(File target) {
        String safePath = target.getAbsolutePath().replace("'", "'\\''");
        String lower = target.getName().toLowerCase(Locale.US);
        String cmd;
        if (lower.endsWith(".py")) cmd = "python '" + safePath + "'";
        else if (lower.endsWith(".sh")) cmd = "bash '" + safePath + "'";
        else if (lower.endsWith(".js")) cmd = "node '" + safePath + "'";
        else cmd = "cat '" + safePath + "'";
        HubThemeHelper.openTerminal(this, cmd);
    }

    private void showLongPressMenu(final File target) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = HubThemeHelper.dp(this, 18);
        root.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF50B1220);
        bg.setCornerRadius(HubThemeHelper.dp(this, 16));
        bg.setStroke(HubThemeHelper.dp(this, 1), 0x5500E5FF);
        root.setBackground(bg);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(target.getName());
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvTitle.setPadding(0, 0, 0, HubThemeHelper.dp(this, 14));
        root.addView(tvTitle);

        if (!target.isDirectory()) {
            Button btnEdit = makeMenuBtn("Edit in Code Editor", 0xFF0284C7);
            btnEdit.setOnClickListener(v -> {
                dialog.dismiss();
                openCodeEditorDialog(target);
            });
            root.addView(btnEdit);

            Button btnRun = makeMenuBtn("Run in Terminal", 0xFF16A34A);
            btnRun.setOnClickListener(v -> {
                dialog.dismiss();
                runFileInTerminal(target);
            });
            root.addView(btnRun);
        }

        Button btnRename = makeMenuBtn("Rename", 0xFF0EA5E9);
        btnRename.setOnClickListener(v -> {
            dialog.dismiss();
            showRenameDialog(target);
        });
        root.addView(btnRename);

        Button btnDelete = makeMenuBtn("Delete", 0xFFDC2626);
        btnDelete.setOnClickListener(v -> {
            dialog.dismiss();
            showConfirmDelete(target);
        });
        root.addView(btnDelete);

        Button btnCancel = makeMenuBtn("Cancel", 0xFF334155);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        root.addView(btnCancel);

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(getResources().getDisplayMetrics().widthPixels - HubThemeHelper.dp(this, 48), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private Button makeMenuBtn(String text, int bgColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(13.5f);
        b.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bgColor);
        d.setCornerRadius(HubThemeHelper.dp(this, 10));
        b.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, HubThemeHelper.dp(this, 42));
        lp.setMargins(0, 0, 0, HubThemeHelper.dp(this, 8));
        b.setLayoutParams(lp);
        return b;
    }

    private void showRenameDialog(final File target) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = HubThemeHelper.dp(this, 18);
        root.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF50B1220);
        bg.setCornerRadius(HubThemeHelper.dp(this, 16));
        bg.setStroke(HubThemeHelper.dp(this, 1), 0x5500E5FF);
        root.setBackground(bg);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Rename");
        tvTitle.setTextColor(0xFF00E5FF);
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        root.addView(tvTitle);

        EditText et = new EditText(this);
        et.setText(target.getName());
        et.setTextColor(0xFFFFFFFF);
        et.setTextSize(14f);
        GradientDrawable etBg = new GradientDrawable();
        etBg.setColor(0xFF161F33);
        etBg.setCornerRadius(HubThemeHelper.dp(this, 10));
        et.setBackground(etBg);
        et.setPadding(HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 10), HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 10));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etLp.setMargins(0, HubThemeHelper.dp(this, 12), 0, HubThemeHelper.dp(this, 14));
        et.setLayoutParams(etLp);
        root.addView(et);

        Button btnSave = makeMenuBtn("Save New Name", 0xFF16A34A);
        btnSave.setOnClickListener(v -> {
            String newName = et.getText().toString().trim();
            if (newName.isEmpty()) return;
            File dest = new File(target.getParentFile(), newName);
            boolean ok = target.renameTo(dest);
            Toast.makeText(this, ok ? "Renamed" : "Rename failed", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            loadDir(currentDir);
        });
        root.addView(btnSave);

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(getResources().getDisplayMetrics().widthPixels - HubThemeHelper.dp(this, 48), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private int getFileTint(String name) {
        String lower = name.toLowerCase(Locale.US);
        if (lower.endsWith(".py") || lower.endsWith(".sh")) return 0xFF3FB950;
        if (lower.endsWith(".xml") || lower.endsWith(".html") || lower.endsWith(".css")) return 0xFFC084FC;
        if (lower.endsWith(".java") || lower.endsWith(".kt") || lower.endsWith(".json")) return 0xFF00E5FF;
        return 0xFF94A3B8;
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private boolean saveTextFile(File file, String text, boolean showToast) {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(file, false);
            fos.write(text.getBytes(StandardCharsets.UTF_8));
            fos.flush();
            if (showToast) Toast.makeText(this, "Saved: " + file.getName(), Toast.LENGTH_SHORT).show();
            return true;
        } catch (Exception e) {
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return false;
        } finally {
            if (fos != null) try { fos.close(); } catch (Exception ignored) {}
        }
    }

    private void showNewItemDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_new_item, null);
        dialog.setContentView(view);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(getResources().getDisplayMetrics().widthPixels - HubThemeHelper.dp(this, 28), ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        final boolean[] isFolder = new boolean[]{false};
        final TextView chipFile = view.findViewById(R.id.chip_type_file);
        final TextView chipFolder = view.findViewById(R.id.chip_type_folder);
        final EditText etName = view.findViewById(R.id.et_new_name);
        final EditText etBody = view.findViewById(R.id.et_new_body);

        chipFile.setOnClickListener(v -> {
            isFolder[0] = false;
            chipFile.setBackgroundResource(R.drawable.glass_chip_active);
            chipFile.setTextColor(0xFF00E5FF);
            chipFolder.setBackgroundResource(R.drawable.glass_chip);
            chipFolder.setTextColor(0xFF94A3B8);
            etName.setHint("Name (e.g. main.py)");
            etBody.setVisibility(View.VISIBLE);
        });
        chipFolder.setOnClickListener(v -> {
            isFolder[0] = true;
            chipFolder.setBackgroundResource(R.drawable.glass_chip_active);
            chipFolder.setTextColor(0xFF00E5FF);
            chipFile.setBackgroundResource(R.drawable.glass_chip);
            chipFile.setTextColor(0xFF94A3B8);
            etName.setHint("Folder name (e.g. projects)");
            etBody.setVisibility(View.GONE);
        });

        view.findViewById(R.id.btn_new_cancel).setOnClickListener(v -> dialog.dismiss());
        view.findViewById(R.id.btn_new_create).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "Naam daalein", Toast.LENGTH_SHORT).show();
                return;
            }
            File target = new File(currentDir, name);
            if (isFolder[0]) {
                if (target.mkdirs()) {
                    Toast.makeText(this, "Folder created", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Folder nahi ban paaya", Toast.LENGTH_SHORT).show();
                }
            } else {
                saveTextFile(target, etBody.getText().toString(), true);
            }
            dialog.dismiss();
            loadDir(currentDir);
        });

        HubThemeHelper.applyFontTree(view, this);
        dialog.show();
    }

    private void showConfirmDelete(final File target) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_hub_confirm, null);
        dialog.setContentView(view);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(getResources().getDisplayMetrics().widthPixels - HubThemeHelper.dp(this, 28), ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        ((TextView) view.findViewById(R.id.tv_confirm_title)).setText("Delete " + (target.isDirectory() ? "Folder?" : "File?"));
        ((TextView) view.findViewById(R.id.tv_confirm_msg)).setText("'" + target.getName() + "' permanently delete ho jayegi.");

        view.findViewById(R.id.btn_confirm_cancel).setOnClickListener(v -> dialog.dismiss());
        view.findViewById(R.id.btn_confirm_ok).setOnClickListener(v -> {
            boolean ok = deleteRecursive(target);
            Toast.makeText(this, ok ? "Deleted" : "Delete failed", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            loadDir(currentDir);
        });

        HubThemeHelper.applyFontTree(view, this);
        dialog.show();
    }

    private boolean deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) deleteRecursive(c);
            }
        }
        return f.delete();
    }
}
