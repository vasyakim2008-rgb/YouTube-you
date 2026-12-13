package com.youtubeyou.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.Gravity;

public class SettingsActivity extends Activity {

    private LinearLayout root;
    private ThemeManager theme;
    private int accent;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        theme = new ThemeManager(this);
        accent = theme.getAccent();

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        ScrollView scroll = new ScrollView(this);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.getBackground());
        root.setPadding(dp(16), dp(16), dp(16), dp(24));

        TextView title = new TextView(this);
        title.setText("‹   Настройки");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(0, 0, 0, dp(24));
        title.setOnClickListener(v -> finish());

        root.addView(title);

        addItem("Аккаунты",
                "Управление аккаунтами Google");

        addItem("You Colors",
                "Персонализация интерфейса");

        addItem("You Connect",
                "Настройки подключения");

        addItem("Воспроизведение",
                "Качество видео и автоплей");

        addItem("Уведомления",
                "Управление уведомлениями");

        addItem("История",
                "Просмотры и поиск");

        addItem("Конфиденциальность",
                "Управление личными данными");

        addItem("Политика конфиденциальности",
                "Обработка и хранение данных");

        addItem("Условия использования",
                "Правила использования");

        addItem("Обновления",
                "Проверка новых версий");

        addItem("О приложении",
                "YouTube You 0.3 Alpha");

        scroll.addView(root);
        setContentView(scroll);
    }

    private void addItem(String name, String description) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#25252D"));
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), Color.parseColor("#404048"));
        card.setBackground(bg);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, 0, 0, dp(10));
        card.setLayoutParams(params);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(this);
        title.setText(name);
        title.setTextSize(17);
        title.setTextColor(Color.WHITE);

        TextView subtitle = new TextView(this);
        subtitle.setText(description);
        subtitle.setTextSize(13);
        subtitle.setTextColor(Color.LTGRAY);

        labels.addView(title);
        labels.addView(subtitle);

        card.addView(labels,
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextSize(26);
        arrow.setTextColor(accent);

        card.addView(arrow);

        card.setOnClickListener(v -> {
            String message = "Раздел находится в разработке.";

            if (name.equals("О приложении")) {
                message = "YouTube You 0.3 Alpha\n"
                        + "Независимый проект.\n"
                        + "Не является официальным приложением YouTube.";
            }

            new AlertDialog.Builder(this)
                    .setTitle(name)
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .show();
        });

        root.addView(card);
    }

    private int dp(float value) {
        return Math.round(value *
                getResources().getDisplayMetrics().density);
    }
          }
