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

    private final int accent = Color.parseColor("#20B986");
    private TextView status;

    @Override
    public void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(24, 24, 24, 24);

        TextView title = new TextView(this);
        title.setText("▶ YouTube You");
        title.setTextSize(28);
        title.setTextColor(accent);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("You Connect Engine 0.2");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(16);
        subtitle.setPadding(0, 12, 0, 32);
        root.addView(subtitle);

        Button watch = createButton("▶ Смотреть YouTube");
        Button direct = createButton("Прямое подключение");
        Button dns = createButton("Secure DNS");

        root.addView(watch);
        root.addView(direct);
        root.addView(dns);

        status = new TextView(this);
        status.setText("You Connect готов к проверке");
        status.setTextColor(Color.WHITE);
        status.setTextSize(17);
        status.setPadding(24, 32, 24, 32);
        status.setGravity(Gravity.CENTER);

        root.addView(status);

        watch.setOnClickListener(v -> {
            Intent intent = new Intent(
                MainActivity.this,
                PlayerActivity.class
            );
            startActivity(intent);
        });

        direct.setOnClickListener(v -> testConnection(false));
        dns.setOnClickListener(v -> testConnection(true));

        setContentView(root);
    }

    private Button createButton(String text) {

        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#16372E"));
        background.setCornerRadius(32);
        background.setStroke(2, accent);

        button.setBackground(background);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, 120);

        params.setMargins(0, 8, 0, 8);
        button.setLayoutParams(params);

        return button;
    }

    private void testConnection(boolean secureDns) {

        status.setText("Проверяем подключение...");

        new Thread(() -> {

            String result = YouConnect.test(secureDns);

            runOnUiThread(() -> status.setText(result));

        }).start();
    }
}
