package com.termux.app;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;

public class CommandHubActivity extends AppCompatActivity {

    private ImageView bgImage;
    private View bgOverlay;
    private LinearLayout commandsContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HubThemeHelper.applyDarkSystemBars(this);
        setContentView(R.layout.activity_command_hub);

        bgImage = findViewById(R.id.bg_image);
        bgOverlay = findViewById(R.id.bg_overlay);
        commandsContainer = findViewById(R.id.commands_container);

        ImageButton btnBack = findViewById(R.id.btn_back);
        LinearLayout btnAdd = findViewById(R.id.btn_add_cmd);

        btnBack.setOnClickListener(v -> HubThemeHelper.finishWithSlide(this));
        btnAdd.setOnClickListener(v -> showCommandDialog(null));
        HubThemeHelper.attachPressAnim(btnBack);
        HubThemeHelper.attachPressAnim(btnAdd);

        HubThemeHelper.applyFontTree(getWindow().getDecorView(), this);
        HubThemeHelper.applyWallpaper(this, bgImage, bgOverlay, false);
        renderCommands();
    }

    @Override
    protected void onResume() {
        super.onResume();
        HubThemeHelper.applyWallpaper(this, bgImage, bgOverlay, false);
    }

    @Override
    public void onBackPressed() {
        HubThemeHelper.finishWithSlide(this);
    }

    private void renderCommands() {
        commandsContainer.removeAllViews();
        for (final CommandStore.Item item : CommandStore.getAll(this)) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.glass_card);
            card.setClickable(true);
            card.setFocusable(true);
            int pad = HubThemeHelper.dp(this, 14);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 0, HubThemeHelper.dp(this, 10));
            card.setLayoutParams(lp);

            // Top row: Tag badge + title + actions
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView badge = new TextView(this);
            badge.setText(item.tag);
            badge.setTag("font_mono_bold");
            badge.setTextSize(9.5f);
            badge.setPadding(HubThemeHelper.dp(this, 7), HubThemeHelper.dp(this, 3), HubThemeHelper.dp(this, 7), HubThemeHelper.dp(this, 3));
            if ("NET".equals(item.tag) || "DEV".equals(item.tag)) {
                badge.setBackgroundResource(R.drawable.icon_badge_cyan);
                badge.setTextColor(0xFF00E5FF);
            } else if ("FS".equals(item.tag) || "PKG".equals(item.tag)) {
                badge.setBackgroundResource(R.drawable.icon_badge_green);
                badge.setTextColor(0xFF3FB950);
            } else {
                badge.setBackgroundResource(R.drawable.icon_badge_purple);
                badge.setTextColor(0xFFC084FC);
            }
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            blp.setMargins(0, 0, HubThemeHelper.dp(this, 8), 0);
            badge.setLayoutParams(blp);
            topRow.addView(badge);

            TextView title = new TextView(this);
            title.setText(item.title);
            title.setTag("font_sans_bold");
            title.setTextColor(0xFFE6EDF3);
            title.setTextSize(15);
            title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            topRow.addView(title);

            ImageButton btnRun = makeMiniIcon(R.drawable.ic_hub_play, 0xFF00E5FF, R.drawable.icon_badge_cyan);
            btnRun.setOnClickListener(v -> HubThemeHelper.openTerminal(this, item.cmd));
            topRow.addView(btnRun);

            card.addView(topRow);

            if (!TextUtils.isEmpty(item.desc)) {
                TextView desc = new TextView(this);
                desc.setText(item.desc);
                desc.setTag("font_sans");
                desc.setTextColor(0xFF94A3B8);
                desc.setTextSize(12);
                desc.setPadding(0, HubThemeHelper.dp(this, 6), 0, HubThemeHelper.dp(this, 6));
                card.addView(desc);
            }

            // Code preview box
            TextView code = new TextView(this);
            code.setText("$ " + item.cmd);
            code.setTag("font_mono");
            code.setTextColor(0xFF38BDF8);
            code.setTextSize(11);
            code.setBackgroundResource(R.drawable.glass_input_bg);
            code.setPadding(HubThemeHelper.dp(this, 10), HubThemeHelper.dp(this, 7), HubThemeHelper.dp(this, 10), HubThemeHelper.dp(this, 7));
            card.addView(code);

            // Bottom utility row: Copy (+ Edit / Delete for custom)
            LinearLayout utilRow = new LinearLayout(this);
            utilRow.setOrientation(LinearLayout.HORIZONTAL);
            utilRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            utilRow.setPadding(0, HubThemeHelper.dp(this, 8), 0, 0);

            TextView btnCopy = makeUtilText("COPY", 0xFF94A3B8);
            btnCopy.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(item.title, item.cmd));
                Toast.makeText(this, "Command copied", Toast.LENGTH_SHORT).show();
            });
            utilRow.addView(btnCopy);

            if (item.isCustom) {
                TextView btnEdit = makeUtilText("EDIT", 0xFFFBBF24);
                btnEdit.setOnClickListener(v -> showCommandDialog(item));
                utilRow.addView(btnEdit);

                TextView btnDel = makeUtilText("DELETE", 0xFFFF6B6B);
                btnDel.setOnClickListener(v -> showConfirmDelete(item));
                utilRow.addView(btnDel);
            }

            card.addView(utilRow);

            // Clicking the entire card runs the command directly!
            card.setOnClickListener(v -> HubThemeHelper.openTerminal(this, item.cmd));
            HubThemeHelper.attachPressAnim(card);
            commandsContainer.addView(card);
        }

        HubThemeHelper.applyFontTree(commandsContainer, this);
        HubThemeHelper.animateStaggeredChildren(commandsContainer, this);
    }

    private ImageButton makeMiniIcon(int iconRes, int tint, int bgRes) {
        ImageButton btn = new ImageButton(this);
        btn.setImageResource(iconRes);
        btn.setColorFilter(tint);
        btn.setBackgroundResource(bgRes);
        int size = HubThemeHelper.dp(this, 34);
        btn.setPadding(HubThemeHelper.dp(this, 9), HubThemeHelper.dp(this, 9), HubThemeHelper.dp(this, 9), HubThemeHelper.dp(this, 9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.setMargins(HubThemeHelper.dp(this, 6), 0, 0, 0);
        btn.setLayoutParams(lp);
        HubThemeHelper.attachPressAnim(btn);
        return btn;
    }

    private TextView makeUtilText(String label, int color) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTag("font_mono_bold");
        tv.setTextColor(color);
        tv.setTextSize(10.5f);
        tv.setPadding(HubThemeHelper.dp(this, 10), HubThemeHelper.dp(this, 4), HubThemeHelper.dp(this, 2), HubThemeHelper.dp(this, 2));
        return tv;
    }

    private void showCommandDialog(final CommandStore.Item existing) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_command, null);
        dialog.setContentView(view);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(getResources().getDisplayMetrics().widthPixels - HubThemeHelper.dp(this, 28), ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }

        TextView titleView = view.findViewById(R.id.tv_dialog_title);
        final EditText etTitle = view.findViewById(R.id.et_cmd_title);
        final EditText etDesc = view.findViewById(R.id.et_cmd_desc);
        final EditText etCmd = view.findViewById(R.id.et_cmd_value);
        TextView btnCancel = view.findViewById(R.id.btn_cancel);
        TextView btnSave = view.findViewById(R.id.btn_save);

        if (existing != null) {
            titleView.setText("Edit Command");
            etTitle.setText(existing.title);
            etDesc.setText(existing.desc);
            etCmd.setText(existing.cmd);
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String t = etTitle.getText().toString().trim();
            String d = etDesc.getText().toString().trim();
            String c = etCmd.getText().toString().trim();
            if (t.isEmpty() || c.isEmpty()) {
                Toast.makeText(this, "Title aur command dono zaroori hain", Toast.LENGTH_SHORT).show();
                return;
            }
            if (existing != null) {
                CommandStore.updateCustom(this, existing.customIndex, t, d, c);
            } else {
                CommandStore.addCustom(this, t, d, c);
            }
            dialog.dismiss();
            renderCommands();
        });

        HubThemeHelper.applyFontTree(view, this);
        dialog.show();
    }

    private void showConfirmDelete(final CommandStore.Item item) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_hub_confirm, null);
        dialog.setContentView(view);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(getResources().getDisplayMetrics().widthPixels - HubThemeHelper.dp(this, 28), ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        TextView t = view.findViewById(R.id.tv_confirm_title);
        TextView m = view.findViewById(R.id.tv_confirm_msg);
        t.setText("Delete Command?");
        m.setText("'" + item.title + "' shortcut remove ho jayega.");

        view.findViewById(R.id.btn_confirm_cancel).setOnClickListener(v -> dialog.dismiss());
        view.findViewById(R.id.btn_confirm_ok).setOnClickListener(v -> {
            CommandStore.deleteCustom(this, item.customIndex);
            dialog.dismiss();
            renderCommands();
        });

        HubThemeHelper.applyFontTree(view, this);
        dialog.show();
    }
}
