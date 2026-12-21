package com.termux.app;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;
import com.termux.rehan.FileOpenerHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

public class FileExplorerActivity extends AppCompatActivity {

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

        // Hide SD Card button — keep workspace strictly inside Termux ~/Workspace
        if (chipSd != null) chipSd.setVisibility(View.GONE);

        btnBack.setOnClickListener(v -> HubThemeHelper.finishWithSlide(this));
        btnNew.setOnClickListener(v -> showNewItemDialog());
        chipUp.setOnClickListener(v -> goUp());
        chipHome.setOnClickListener(v -> loadDir(getWorkspaceDir()));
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
        loadDir(getWorkspaceDir());
    }

    @Override
    protected void onResume() {
        super.onResume();
        HubThemeHelper.applyWallpaper(this, bgImage, bgOverlay, false);
        if (currentDir != null) loadDir(currentDir);
    }

    @Override
    public void onBackPressed() {
        File ws = getWorkspaceDir();
        if (currentDir != null && !currentDir.equals(ws) && currentDir.getParentFile() != null) {
            loadDir(currentDir.getParentFile());
        } else {
            HubThemeHelper.finishWithSlide(this);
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
        File ws = getWorkspaceDir();
        if (currentDir == null || currentDir.equals(ws)) {
            Toast.makeText(this, "Aap Workspace ke main folder mein hain", Toast.LENGTH_SHORT).show();
            return;
        }
        File parent = currentDir.getParentFile();
        if (parent != null && parent.getAbsolutePath().startsWith(ws.getAbsolutePath())) {
            loadDir(parent);
        } else {
            loadDir(ws);
        }
    }

    private void loadDir(File dir) {
        if (dir == null) return;
        File ws = getWorkspaceDir();
        if (!dir.getAbsolutePath().startsWith(ws.getAbsolutePath())) {
            dir = ws;
        }
        currentDir = dir;
        String wsPath = ws.getAbsolutePath();
        String abs = dir.getAbsolutePath();
        tvCurrentPath.setText("~/Workspace" + abs.substring(wsPath.length()));

        filesContainer.removeAllViews();
        File[] files = dir.listFiles();

        if (files == null || files.length == 0) {
            TextView empty = new TextView(this);
            empty.setText("// Workspace khaali hai — upar '+ New' se file ya folder banayein.\n// Kisi bhi file par Long Press karke Rename ya Delete kar sakte hain.");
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
            tvMeta.setText(f.isDirectory() ? "FOLDER  •  Long press for options" : formatSize(f.length()) + "  •  Long press for options");
            info.addView(tvMeta);
            row.addView(info);

            row.setOnClickListener(v -> {
                if (f.isDirectory()) {
                    loadDir(f);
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
            Button btnRun = makeMenuBtn("Run in Terminal", 0xFF16A34A);
            btnRun.setOnClickListener(v -> {
                dialog.dismiss();
                String safePath = target.getAbsolutePath().replace("'", "'\\''");
                String lower = target.getName().toLowerCase(Locale.US);
                String cmd;
                if (lower.endsWith(".py")) cmd = "python '" + safePath + "'";
                else if (lower.endsWith(".sh")) cmd = "bash '" + safePath + "'";
                else if (lower.endsWith(".js")) cmd = "node '" + safePath + "'";
                else cmd = "cat '" + safePath + "'";
                HubThemeHelper.openTerminal(this, cmd);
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
