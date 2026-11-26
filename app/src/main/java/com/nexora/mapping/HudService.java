package com.nexora.mapping;

import android.app.AlertDialog;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.IBinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class HudService extends Service {
    private WindowManager wm;
    private FrameLayout rootLayout;
    private LinearLayout menuLayout;
    
    private boolean isMenuOpen = false;
    private boolean isSuspended = false;
    private float sensiX = 2.0f, sensiY = 2.0f;
    private float lastMouseX = 0, lastMouseY = 0;

    private List<MappedButton> activeButtons = new ArrayList<>();

    class MappedButton {
        View view;
        int keyCode;
        String keyName;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        setupBaseHud();
    }

    private void setupBaseHud() {
        rootLayout = new FrameLayout(this);
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        wm.addView(rootLayout, params);

        // 1. Bolinha "N" Flutuante
        TextView fab = new TextView(this);
        fab.setText("N");
        fab.setTextColor(Color.WHITE);
        fab.setTextSize(24f);
        fab.setGravity(Gravity.CENTER);
        GradientDrawable fabBg = new GradientDrawable();
        fabBg.setShape(GradientDrawable.OVAL);
        fabBg.setColor(Color.parseColor("#FF0033"));
        fabBg.setStroke(3, Color.WHITE);
        fab.setBackground(fabBg);

        FrameLayout.LayoutParams fabParams = new FrameLayout.LayoutParams(120, 120);
        fabParams.leftMargin = 100;
        fabParams.topMargin = 300;
        fab.setLayoutParams(fabParams);

        fab.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = fabParams.leftMargin;
                        initialY = fabParams.topMargin;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        fabParams.leftMargin = initialX + (int) (event.getRawX() - initialTouchX);
                        fabParams.topMargin = initialY + (int) (event.getRawY() - initialTouchY);
                        wm.updateViewLayout(fab, fabParams);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (Math.abs(event.getRawX() - initialTouchX) < 10) {
                            toggleMenu();
                        }
                        return true;
                }
                return false;
            }
        });
        rootLayout.addView(fab);

        // 2. Menu de Configurações
        menuLayout = new LinearLayout(this);
        menuLayout.setOrientation(LinearLayout.VERTICAL);
        menuLayout.setPadding(40, 40, 40, 40);
        GradientDrawable menuBg = new GradientDrawable();
        menuBg.setColor(Color.parseColor("#E60A0A0F"));
        menuBg.setCornerRadius(30f);
        menuBg.setStroke(3, Color.parseColor("#FF0033"));
        menuLayout.setBackground(menuBg);
        menuLayout.setVisibility(View.GONE);

        FrameLayout.LayoutParams menuParams = new FrameLayout.LayoutParams(700, FrameLayout.LayoutParams.WRAP_CONTENT);
        menuParams.gravity = Gravity.CENTER;
        menuLayout.setLayoutParams(menuParams);

        TextView title = new TextView(this);
        title.setText("NEXORA SETUP");
        title.setTextColor(Color.parseColor("#FF0033"));
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 30);
        menuLayout.addView(title);

        addMenuBtn("➕ Adicionar Botão", v -> showAddButtonDialog());
        addMenuBtn("🎯 Sensi X/Y: " + sensiX, v -> {
            sensiX += 0.5f; sensiY += 0.5f;
            ((Button)v).setText("🎯 Sensi X/Y: " + sensiX);
        });
        addMenuBtn(isSuspended ? "▶ Retomar Teclado" : "⏸ Suspender Teclado", v -> {
            isSuspended = !isSuspended;
            ((Button)v).setText(isSuspended ? "▶ Retomar Teclado" : "⏸ Suspender Teclado");
        });
        addMenuBtn("❌ Fechar Menu", v -> toggleMenu());

        rootLayout.addView(menuLayout);

        // 3. View Invisível para Teclado e Mouse Look
        View inputCatcher = new View(this) {
            @Override
            public boolean onKeyDown(int keyCode, KeyEvent event) {
                if (isSuspended || MapperService.instance == null) return true;
                
                for (MappedButton mb : activeButtons) {
                    if (mb.keyCode == keyCode) {
                        float cx = ((FrameLayout.LayoutParams)mb.view.getLayoutParams()).leftMargin + 60;
                        float cy = ((FrameLayout.LayoutParams)mb.view.getLayoutParams()).topMargin + 60;
                        MapperService.instance.touch(cx, cy);
                        return true;
                    }
                }
                return true;
            }

            @Override
            public boolean onGenericMotionEvent(MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_HOVER_MOVE && MapperService.instance != null && !isSuspended) {
                    float dx = event.getX() - lastMouseX;
                    float dy = event.getY() - lastMouseY;
                    
                    if (Math.abs(dx) < 100 && Math.abs(dy) < 100) {
                        MapperService.instance.swipe(540, 1200, dx * sensiX, dy * sensiY);
                    }
                    lastMouseX = event.getX();
                    lastMouseY = event.getY();
                }
                return true;
            }
        };
        
        inputCatcher.setFocusable(true);
        inputCatcher.setFocusableInTouchMode(true);
        inputCatcher.requestFocus();
        rootLayout.addView(inputCatcher, new FrameLayout.LayoutParams(1, 1));
    }

    private void addMenuBtn(String text, View.OnClickListener listener) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setBackgroundColor(Color.parseColor("#1A1A22"));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 120);
        p.setMargins(0, 10, 0, 10);
        btn.setLayoutParams(p);
        btn.setOnClickListener(listener);
        menuLayout.addView(btn);
    }

    private void toggleMenu() {
        isMenuOpen = !isMenuOpen;
        menuLayout.setVisibility(isMenuOpen ? View.VISIBLE : View.GONE);
    }

    private void showAddButtonDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle("Criar Botão");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 50, 50, 50);

        EditText input = new EditText(this);
        input.setHint("Nome da tecla (ex: J, Space)");
        input.setTextColor(Color.WHITE);
        layout.addView(input);

        builder.setView(layout);

        builder.setPositiveButton("CRIAR", (dialog, which) -> {
            String keyName = input.getText().toString().trim();
            int keyCode = getKeyCodeFromString(keyName);
            if (keyCode != -1) {
                createMappedButton(keyName, keyCode);
            } else {
                Toast.makeText(this, "Tecla inválida!", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("CANCELAR", null);
        builder.show();
    }

    private int getKeyCodeFromString(String name) {
        if (name.equalsIgnoreCase("Space") || name.equalsIgnoreCase("Espaço")) return KeyEvent.KEYCODE_SPACE;
        if (name.equalsIgnoreCase("Shift")) return KeyEvent.KEYCODE_SHIFT_LEFT;
        if (name.equalsIgnoreCase("Ctrl")) return KeyEvent.KEYCODE_CTRL_LEFT;
        if (name.length() == 1) {
            char c = name.toUpperCase().charAt(0);
            if (c >= 'A' && c <= 'Z') return KeyEvent.KEYCODE_A + (c - 'A');
        }
        return -1;
    }

    private void createMappedButton(String label, int keyCode) {
        TextView btn = new TextView(this);
        btn.setText(label);
        btn.setTextColor(Color.WHITE);
        btn.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#99000000"));
        bg.setStroke(4, Color.parseColor("#FF0033"));
        btn.setBackground(bg);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(140, 140);
        params.leftMargin = 300;
        params.topMargin = 600;
        btn.setLayoutParams(params);

        MappedButton mb = new MappedButton();
        mb.view = btn;
        mb.keyCode = keyCode;
        mb.keyName = label;
        activeButtons.add(mb);

        btn.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.leftMargin;
                        initialY = params.topMargin;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.leftMargin = initialX + (int) (event.getRawX() - initialTouchX);
                        params.topMargin = initialY + (int) (event.getRawY() - initialTouchY);
                        wm.updateViewLayout(btn, params);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (Math.abs(event.getRawX() - initialTouchX) < 10 && !isSuspended) {
                            MapperService.instance.touch(params.leftMargin + 70, params.topMargin + 70);
                        }
                        return true;
                }
                return false;
            }
        });

        rootLayout.addView(btn);
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
