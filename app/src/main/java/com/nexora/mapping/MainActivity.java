package com.nexora.mapping;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(Color.parseColor("#0A0A0F"));
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(50, 50, 50, 50);

        TextView title = new TextView(this);
        title.setText("NEXORA MAPPING");
        title.setTextColor(Color.parseColor("#FF0033"));
        title.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        title.setTextSize(32f);
        title.setGravity(Gravity.CENTER);
        title.setShadowLayer(10f, 0f, 0f, Color.parseColor("#FF0033"));
        layout.addView(title);

        Button btnOverlay = criarBotao("1. Permitir Overlay");
        btnOverlay.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));

        Button btnAcess = criarBotao("2. Ativar Acessibilidade");
        btnAcess.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            Toast.makeText(this, "Ative o Nexora Mapping", Toast.LENGTH_LONG).show();
        });

        Button btnStart = criarBotao("3. ABRIR HUD");
        btnStart.setOnClickListener(v -> {
            if (Settings.canDrawOverlays(this)) {
                startService(new Intent(this, HudService.class));
                finish();
            } else {
                Toast.makeText(this, "Dê a permissão de Overlay!", Toast.LENGTH_SHORT).show();
            }
        });

        layout.addView(btnOverlay);
        layout.addView(btnAcess);
        layout.addView(btnStart);
        setContentView(layout);
    }

    private Button criarBotao(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(14f);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.parseColor("#1A1A22"));
        shape.setCornerRadius(20f);
        shape.setStroke(3, Color.parseColor("#FF0033"));
        btn.setBackground(shape);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 140);
        params.setMargins(0, 15, 0, 15);
        btn.setLayoutParams(params);
        return btn;
    }
}
