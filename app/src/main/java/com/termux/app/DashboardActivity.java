package com.termux.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.termux.R;

public class DashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        ExtendedFloatingActionButton btnTerminal = findViewById(R.id.btn_open_terminal);
        LinearLayout cardCommands = findViewById(R.id.card_commands);
        LinearLayout cardFiles = findViewById(R.id.card_files);
        LinearLayout cardWallpaper = findViewById(R.id.card_wallpaper);

        // बॉटम बटन से असली टर्मिनल खोलें
        btnTerminal.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, TermuxActivity.class);
            startActivity(intent);
        });

        cardCommands.setOnClickListener(v ->
            Toast.makeText(this, "Command Hub jald aa raha hai!", Toast.LENGTH_SHORT).show()
        );

        cardFiles.setOnClickListener(v ->
            Toast.makeText(this, "File Explorer jald aa raha hai!", Toast.LENGTH_SHORT).show()
        );

        cardWallpaper.setOnClickListener(v ->
            Toast.makeText(this, "Wallpaper picker jald aa raha hai!", Toast.LENGTH_SHORT).show()
        );
    }
}
