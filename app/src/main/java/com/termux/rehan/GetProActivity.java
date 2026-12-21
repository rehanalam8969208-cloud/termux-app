package com.termux.rehan;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.termux.R;

import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class GetProActivity extends AppCompatActivity {

    private String selectedPlan = "Monthly (₹49)";
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_get_pro);

        tvStatus = findViewById(R.id.tv_pro_status);
        Button btnBack = findViewById(R.id.btn_back);
        Button btnTrial = findViewById(R.id.btn_start_trial);
        Button btnPlanMonthly = findViewById(R.id.btn_plan_monthly);
        Button btnPlanQuarterly = findViewById(R.id.btn_plan_quarterly);
        Button btnPlanYearly = findViewById(R.id.btn_plan_yearly);
        Button btnCopyUpi = findViewById(R.id.btn_copy_upi);
        Button btnWhatsApp = findViewById(R.id.btn_whatsapp_support);
        Button btnActivateKey = findViewById(R.id.btn_activate_key);
        EditText etKey = findViewById(R.id.et_unlock_key);
        TextView tvUpi = findViewById(R.id.tv_upi_id);

        tvUpi.setText(ProManager.UPI_ID + " (" + ProManager.PAYEE_NAME + ")");
        refreshStatus();

        btnBack.setOnClickListener(v -> finish());

        btnPlanMonthly.setOnClickListener(v -> {
            selectedPlan = "Monthly (₹49)";
            Toast.makeText(this, "Selected: " + selectedPlan, Toast.LENGTH_SHORT).show();
        });
        btnPlanQuarterly.setOnClickListener(v -> {
            selectedPlan = "3 Months (₹119)";
            Toast.makeText(this, "Selected: " + selectedPlan, Toast.LENGTH_SHORT).show();
        });
        btnPlanYearly.setOnClickListener(v -> {
            selectedPlan = "1 Year (₹349)";
            Toast.makeText(this, "Selected: " + selectedPlan, Toast.LENGTH_SHORT).show();
        });

        btnTrial.setOnClickListener(v -> {
            btnTrial.setEnabled(false);
            btnTrial.setText("Checking...");
            ProManager.activateFreeTrial(this, (ok, msg) -> runOnUiThread(() -> {
                btnTrial.setEnabled(true);
                btnTrial.setText("Start 3-Day Free Trial");
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                refreshStatus();
            }));
        });

        btnCopyUpi.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("UPI ID", ProManager.UPI_ID));
            Toast.makeText(this, "UPI ID copied: " + ProManager.UPI_ID, Toast.LENGTH_SHORT).show();
        });

        btnWhatsApp.setOnClickListener(v -> {
            try {
                String message = "Hi Rehan, I want to activate Rehan Hub Pro. Selected plan: " + selectedPlan
                        + ". Device ID: " + ProManager.getDeviceId(this);
                String url = "https://wa.me/" + ProManager.WHATSAPP_NUMBER + "?text=" + URLEncoder.encode(message, "UTF-8");
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e) {
                Toast.makeText(this, "Unable to open WhatsApp", Toast.LENGTH_SHORT).show();
            }
        });

        btnActivateKey.setOnClickListener(v -> {
            String key = etKey.getText().toString().trim();
            btnActivateKey.setEnabled(false);
            btnActivateKey.setText("Verifying...");
            ProManager.verifyUnlockKey(this, key, (ok, msg) -> runOnUiThread(() -> {
                btnActivateKey.setEnabled(true);
                btnActivateKey.setText("Activate Key");
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                refreshStatus();
            }));
        });
    }

    private void refreshStatus() {
        if (ProManager.isProActive(this)) {
            String date = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    .format(new Date(ProManager.getExpiryTime(this)));
            tvStatus.setText("ACTIVE: " + ProManager.getPlanName(this) + " (Valid until " + date + ")");
        } else {
            tvStatus.setText("Current Plan: Free");
        }
    }
}
