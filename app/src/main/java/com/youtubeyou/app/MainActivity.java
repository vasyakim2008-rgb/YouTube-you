package com.youtubeyou.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.Gravity;
import android.view.View;

public class MainActivity extends Activity {

    private ThemeManager theme;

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

        getWindow().setStatusBarColor(theme.getBackground());
        getWindow().setNavigationBarColor(theme.getBackground());

        getWindow().getDecorView().setSystemUiVisibility(
            theme.isLight()
            ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            : 0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.getBackground());
        root.setPadding(dp(16), dp(16), dp(16), dp(16));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("▶ YouTube You");
        title.setTextSize(25);
        title.setTextColor(theme.getAccent());
        title.setTypeface(null, Typeface.BOLD);

        header.addView(title,
            new LinearLayout.LayoutParams(0, -2, 1));

        TextView settings = new TextView(this);
        settings.setText("⚙");
        settings.setTextSize(30);
        settings.setTextColor(theme.getText());
        settings.setGravity(Gravity.CENTER);
        settings.setContentDescription("Настройки");

        header.addView(settings,
            new LinearLayout.LayoutParams(dp(48), dp(48)));

        settings.setOnClickListener(v ->
            startActivity(new Intent(
                this, SettingsActivity.class)));

        root.addView(header);

        TextView subtitle = new TextView(this);
        subtitle.setText("YouTube You 0.4 Alpha");
        subtitle.setTextColor(theme.getSecondary());
        subtitle.setPadding(0, dp(8), 0, dp(24));

        root.addView(subtitle);

        Button watch = new Button(this);
        watch.setText("▶ Смотреть YouTube");
        watch.setTextColor(theme.getText());
        watch.setTextSize(17);
        watch.setAllCaps(false);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(theme.getSurface());
        bg.setCornerRadius(dp(24));
        bg.setStroke(dp(1), theme.getAccent());

        watch.setBackground(bg);

        root.addView(watch,
            new LinearLayout.LayoutParams(-1, dp(64)));

        watch.setOnClickListener(v ->
            startActivity(new Intent(
                this, PlayerActivity.class)));

        TextView info = new TextView(this);
        info.setText("Добро пожаловать в YouTube You");
        info.setTextColor(theme.getSecondary());
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, dp(24), 0, dp(24));

        root.addView(info);

        setContentView(root);
    }

    private int dp(float value) {
        return Math.round(value *
            getResources().getDisplayMetrics().density);
    }
                          }
