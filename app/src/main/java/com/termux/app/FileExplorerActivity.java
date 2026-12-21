package com.termux.app;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

public class FileExplorerActivity extends AppCompatActivity {

    private static final int MAX_EDIT_BYTES = 131072; // 128 KB safe cap

    private ImageView bgImage;
    private View bgOverlay;
    private TextView tvCurrentPath;
    private LinearLayout filesContainer;
    private File currentDir;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HubThemeHelper.applyDarkSystemBars(this);
        setContentView(R.layout.activity_file_explorer);

        bgImage = findViewById(R.id.bg_image);
        bgOverlay = findViewById(R.id.bg_overlay);
        tvCurrentPath = findViewById(R.id.tv_current_path);
        filesContainer = findViewById(R.id.files_container);

        ImageButton btnBack = findViewById(R.id.btn_back);
        LinearLayout btnNew = findViewById(R.id.btn_new_item);
        View chipUp = findViewById(R.id.chip_up);
        View chipHome = findViewById(R.id.chip_home);
        View chipSd = findViewById(R.id.chip_sd);
        View chipOpenTerm = findViewById(R.id.chip_open_term);

        btnBack.setOnClickListener(v -> HubThemeHelper.finishWithSlide(this));
        btnNew.setOnClickListener(v -> showNewItemDialog());
        chipUp.setOnClickListener(v -> goUp());
        chipHome.setOnClickListener(v -> loadDir(getHomeDir()));
        chipSd.setOnClickListener(v -> loadDir(Environment.getExternalStorageDirectory()));
        chipOpenTerm.setOnClickListener(v -> {
            String safePath = currentDir.getAbsolutePath().replace("'", "'\\''");
            HubThemeHelper.openTerminal(this, "cd '" + safePath + "' && ls -la --color=auto");
        });

        HubThemeHelper.attachPressAnim(btnBack);
        HubThemeHelper.attachPressAnim(btnNew);
        HubThemeHelper.attachPressAnim(chipUp);
        HubThemeHelper.attachPressAnim(chipHome);
        HubThemeHelper.attachPressAnim(chipSd);
        HubThemeHelper.attachPressAnim(chipOpenTerm);

        HubThemeHelper.applyFontTree(getWindow().getDecorView(), this);
        HubThemeHelper.applyWallpaper(this, bgImage, bgOverlay, false);
        loadDir(getHomeDir());
    }

    @Override
    protected void onResume() {
        super.onResume();
        HubThemeHelper.applyWallpaper(this, bgImage, bgOverlay, false);
        if (currentDir != null) loadDir(currentDir);
    }

    @Override
    public void onBackPressed() {
        File home = getHomeDir();
        if (currentDir != null && !currentDir.equals(home) && currentDir.getParentFile() != null && currentDir.getParentFile().canRead()) {
            loadDir(currentDir.getParentFile());
        } else {
            HubThemeHelper.finishWithSlide(this);
        }
    }

    private File getHomeDir() {
        File home = CoderThemeInstaller.getHomeDir(this);
        if (!home.exists()) {
            //noinspection ResultOfMethodCallIgnored
            home.mkdirs();
        }
        return home;
    }

    private void goUp() {
        if (currentDir == null) return;
        File parent = currentDir.getParentFile();
        if (parent != null && parent.canRead()) {
            loadDir(parent);
        } else {
            Toast.makeText(this, "Parent folder accessible nahi hai", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadDir(File dir) {
        if (dir == null) return;
        currentDir = dir;
        String homePath = getHomeDir().getAbsolutePath();
        String abs = dir.getAbsolutePath();
        tvCurrentPath.setText(abs.startsWith(homePath) ? "~" + abs.substring(homePath.length()) : abs);

        filesContainer.removeAllViews();
        File[] files = dir.listFiles();

        if (files == null) {
            LinearLayout warn = new LinearLayout(this);
            warn.setOrientation(LinearLayout.VERTICAL);
            warn.setBackgroundResource(R.drawable.glass_card_subtle);
            warn.setPadding(HubThemeHelper.dp(this, 16), HubThemeHelper.dp(this, 16), HubThemeHelper.dp(this, 16), HubThemeHelper.dp(this, 16));

            TextView msg = new TextView(this);
            msg.setText("Storage access abhi allow nahi hai. Niche button se permission dein.");
            msg.setTag("font_sans");
            msg.setTextColor(0xFFE6EDF3);
            msg.setTextSize(13);
            warn.addView(msg);

            TextView btnPerm = new TextView(this);
            btnPerm.setText("GRANT STORAGE ACCESS");
            btnPerm.setTag("font_mono_bold");
            btnPerm.setTextColor(0xFF04101C);
            btnPerm.setTextSize(11);
            btnPerm.setGravity(Gravity.CENTER);
            btnPerm.setBackgroundResource(R.drawable.glass_pill_primary);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, HubThemeHelper.dp(this, 40)
            );
            lp.setMargins(0, HubThemeHelper.dp(this, 12), 0, 0);
            btnPerm.setLayoutParams(lp);
            btnPerm.setPadding(HubThemeHelper.dp(this, 16), 0, HubThemeHelper.dp(this, 16), 0);
            btnPerm.setOnClickListener(v -> requestAllFilesOrTermuxStorage());
            warn.addView(btnPerm);

            filesContainer.addView(warn);
            HubThemeHelper.applyFontTree(filesContainer, this);
            return;
        }

        if (files.length == 0) {
            TextView empty = new TextView(this);
            empty.setText("// This folder is empty");
            empty.setTag("font_mono");
            empty.setTextColor(0xFF64748B);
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
            row.setPadding(HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 12), HubThemeHelper.dp(this, 10), HubThemeHelper.dp(this, 12));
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
            tvName.setTextSize(12.5f);
            tvName.setSingleLine(true);
            info.addView(tvName);

            TextView tvMeta = new TextView(this);
            tvMeta.setTag("font_mono");
            tvMeta.setTextColor(0xFF64748B);
            tvMeta.setTextSize(10f);
            tvMeta.setText(f.isDirectory() ? "FOLDER" : formatSize(f.length()));
            info.addView(tvMeta);
            row.addView(info);

            ImageButton btnDel = new ImageButton(this);
            btnDel.setImageResource(R.drawable.ic_hub_delete);
            btnDel.setColorFilter(0xFFFF6B6B);
            btnDel.setBackgroundResource(R.drawable.icon_badge_danger);
            int dSize = HubThemeHelper.dp(this, 32);
            btnDel.setLayoutParams(new LinearLayout.LayoutParams(dSize, dSize));
            btnDel.setPadding(HubThemeHelper.dp(this, 8), HubThemeHelper.dp(this, 8), HubThemeHelper.dp(this, 8), HubThemeHelper.dp(this, 8));
            btnDel.setOnClickListener(v -> showConfirmDelete(f));
            row.addView(btnDel);

            row.setOnClickListener(v -> {
                if (f.isDirectory()) {
                    loadDir(f);
                } else {
                    openCodeEditor(f);
                }
            });

            HubThemeHelper.attachPressAnim(row);
            filesContainer.addView(row);
        }

        HubThemeHelper.applyFontTree(filesContainer, this);
        HubThemeHelper.animateStaggeredChildren(filesContainer, this);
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

    private void requestAllFilesOrTermuxStorage() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivity(i);
                return;
            } catch (Exception ignored) {}
        }
        HubThemeHelper.openTerminal(this, "termux-setup-storage");
    }

    private boolean isBinaryFile(File f) {
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(f);
            byte[] buf = new byte[512];
            int n = fis.read(buf);
            if (n <= 0) return false;
            int nulls = 0;
            for (int i = 0; i < n; i++) {
                if (buf[i] == 0) nulls++;
            }
            return nulls > 2;
        } catch (Exception e) {
            return false;
        } finally {
            if (fis != null) try { fis.close(); } catch (Exception ignored) {}
        }
    }

    private void openCodeEditor(final File file) {
        if (isBinaryFile(file)) {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Path", file.getAbsolutePath()));
            Toast.makeText(this, "Binary file (" + formatSize(file.length()) + ") — path copied!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (file.length() > MAX_EDIT_BYTES) {
            Toast.makeText(this, "File 128 KB se badi hai — Terminal mein open karein", Toast.LENGTH_SHORT).show();
            return;
        }

        String content = "";
        FileInputStream fis = null;
        try {
            byte[] data = new byte[(int) file.length()];
            fis = new FileInputStream(file);
            int total = 0;
            while (total < data.length) {
                int r = fis.read(data, total, data.length - total);
                if (r < 0) break;
                total += r;
            }
            content = new String(data, 0, total, StandardCharsets.UTF_8);
        } catch (Exception e) {
            Toast.makeText(this, "Read error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        } finally {
            if (fis != null) try { fis.close(); } catch (Exception ignored) {}
        }

        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_code_editor, null);
        dialog.setContentView(view);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(getResources().getDisplayMetrics().widthPixels - HubThemeHelper.dp(this, 28), ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }

        TextView tvTitle = view.findViewById(R.id.tv_editor_title);
        final EditText etBody = view.findViewById(R.id.et_editor_body);
        TextView btnCopy = view.findViewById(R.id.btn_editor_copy);
        TextView btnRun = view.findViewById(R.id.btn_editor_run);
        TextView btnSave = view.findViewById(R.id.btn_editor_save);

        tvTitle.setText(file.getName());
        etBody.setText(content);

        String lower = file.getName().toLowerCase(Locale.US);
        if (lower.endsWith(".py") || lower.endsWith(".sh")) {
            btnRun.setVisibility(View.VISIBLE);
            final String cmd = (lower.endsWith(".py") ? "python '" : "bash '")
                + file.getAbsolutePath().replace("'", "'\\''") + "'";
            btnRun.setOnClickListener(v -> {
                saveTextFile(file, etBody.getText().toString(), false);
                dialog.dismiss();
                HubThemeHelper.openTerminal(this, cmd);
            });
        }

        view.findViewById(R.id.btn_editor_close).setOnClickListener(v -> dialog.dismiss());
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(file.getName(), etBody.getText().toString()));
            Toast.makeText(this, "Code copied", Toast.LENGTH_SHORT).show();
        });
        btnSave.setOnClickListener(v -> {
            if (saveTextFile(file, etBody.getText().toString(), true)) {
                dialog.dismiss();
                loadDir(currentDir);
            }
        });

        HubThemeHelper.applyFontTree(view, this);
        dialog.show();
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
