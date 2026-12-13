package com.youtubeyou.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.Gravity;

import com.youtubeyou.app.network.YouConnect;

public class MainActivity extends Activity {

    private ThemeManager theme;
    private int accent;
    private TextView status;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        theme = new ThemeManager(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildUI();
    }

    private void buildUI() {

        accent = theme.getAccent();

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.getBackground());
        root.setPadding(dp(16), dp(16), dp(16), dp(16));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("▶ YouTube You");
        title.setTextSize(26);
        title.setTextColor(accent);
        title.setTypeface(null, Typeface.BOLD);

        header.addView(title,
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView settings = new TextView(this);
        settings.setText("⚙");
        settings.setTextSize(30);
        settings.setTextColor(accent);
        settings.setGravity(Gravity.CENTER);
        settings.setContentDescription("Настройки");

        header.addView(settings,
                new LinearLayout.LayoutParams(dp(48), dp(48)));

        settings.setOnClickListener(v ->
                startActivity(new Intent(
                        this, SettingsActivity.class)));

        root.addView(header);

        TextView subtitle = new TextView(this);
        subtitle.setText("YouTube You 0.3 Alpha");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(14);
        subtitle.setPadding(0, dp(8), 0, dp(24));

        root.addView(subtitle);

        Button watch = createButton("▶ Смотреть YouTube");
        Button direct = createButton("Прямое подключение");
        Button dns = createButton("Secure DNS");

        root.addView(watch);
        root.addView(direct);
        root.addView(dns);

        status = new TextView(this);
        status.setText("You Connect готов");
        status.setTextColor(Color.WHITE);
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(24), 0, dp(24));

        root.addView(status);

        watch.setOnClickListener(v ->
                startActivity(new Intent(
                        this, PlayerActivity.class)));

        direct.setOnClickListener(v ->
                testConnection(false));

        dns.setOnClickListener(v ->
                testConnection(true));

        setContentView(root);
    }

    private Button createButton(String text) {

        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setTextSize(16);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#25252D"));
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), accent);

        button.setBackground(bg);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(56));

        params.setMargins(0, dp(5), 0, dp(5));
        button.setLayoutParams(params);

        return button;
    }

    private void testConnection(boolean secureDns) {

        TextView currentStatus = status;
        currentStatus.setText("Проверяем подключение...");

        new Thread(() -> {

            String result = YouConnect.test(secureDns);

            runOnUiThread(() ->
                    currentStatus.setText(result));

        }).start();
    }

    private int dp(float value) {
        return Math.round(value *
                getResources().getDisplayMetrics().density);
    }
    }
