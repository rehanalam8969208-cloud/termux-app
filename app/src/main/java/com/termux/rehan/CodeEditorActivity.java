package com.termux.rehan;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;
import com.termux.app.HubThemeHelper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class CodeEditorActivity extends AppCompatActivity {

    public static final String EXTRA_FILE_PATH = "file_path";
    private static final long MAX_EDIT_BYTES = 1024 * 1024; // 1 MB

    private File targetFile;
    private EditText etCode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HubThemeHelper.applyDarkSystemBars(this);
        setContentView(R.layout.activity_code_editor);

        TextView tvTitle = findViewById(R.id.tv_editor_filename);
        etCode = findViewById(R.id.et_full_code);
        Button btnBack = findViewById(R.id.btn_editor_back);
        Button btnSave = findViewById(R.id.btn_editor_save);
        Button btnCopy = findViewById(R.id.btn_editor_copy);
        Button btnRun = findViewById(R.id.btn_editor_run);

        String path = getIntent().getStringExtra(EXTRA_FILE_PATH);
        if (path == null || path.isEmpty()) {
            Toast.makeText(this, "No file selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        targetFile = new File(path);
        tvTitle.setText(targetFile.getName());

        if (targetFile.length() > MAX_EDIT_BYTES) {
            Toast.makeText(this, "File exceeds 1 MB editor limit", Toast.LENGTH_LONG).show();
        } else {
            loadFile();
        }

        btnBack.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveFile());
        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("code", etCode.getText().toString()));
            Toast.makeText(this, "Code copied", Toast.LENGTH_SHORT).show();
        });
        btnRun.setOnClickListener(v -> {
            saveFile();
            String safePath = targetFile.getAbsolutePath().replace("'", "'\\''");
            String name = targetFile.getName().toLowerCase(Locale.US);
            String cmd;
            if (name.endsWith(".py")) {
                cmd = "python '" + safePath + "'";
            } else if (name.endsWith(".sh")) {
                cmd = "bash '" + safePath + "'";
            } else if (name.endsWith(".js")) {
                cmd = "node '" + safePath + "'";
            } else {
                cmd = "cat '" + safePath + "'";
            }
            HubThemeHelper.openTerminal(this, cmd);
        });
    }

    private void loadFile() {
        try (FileInputStream fis = new FileInputStream(targetFile)) {
            byte[] buf = new byte[(int) targetFile.length()];
            int read = fis.read(buf);
            if (read > 0) etCode.setText(new String(buf, 0, read, StandardCharsets.UTF_8));
        } catch (Exception e) {
            Toast.makeText(this, "Read error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void saveFile() {
        try (FileOutputStream fos = new FileOutputStream(targetFile, false)) {
            fos.write(etCode.getText().toString().getBytes(StandardCharsets.UTF_8));
            Toast.makeText(this, "Saved: " + targetFile.getName(), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Save error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
