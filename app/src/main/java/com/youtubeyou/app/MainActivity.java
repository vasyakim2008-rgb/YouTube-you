package com.youtubeyou.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.Gravity;
import android.view.View;
import android.net.Uri;

public class MainActivity extends Activity {

    private ThemeManager theme;
    private LinearLayout root;
    private LinearLayout content;
    private String currentTab = "Главная";
    private String category = "Все";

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

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.getBackground());
        root.setPadding(dp(12), dp(8), dp(12), dp(8));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("▶ YouTube You", 23);
        title.setTextColor(theme.getAccent());
        title.setTypeface(null, Typeface.BOLD);

        header.addView(title,
            new LinearLayout.LayoutParams(0, -2, 1));

        TextView search = text("⌕", 32);
        search.setGravity(Gravity.CENTER);
        search.setContentDescription("Поиск");

        header.addView(search,
            new LinearLayout.LayoutParams(dp(44), dp(48)));

        search.setOnClickListener(v -> showSearch());

        TextView settings = text("⚙", 27);
        settings.setGravity(Gravity.CENTER);
        settings.setContentDescription("Настройки");

        header.addView(settings,
            new LinearLayout.LayoutParams(dp(44), dp(48)));

        settings.setOnClickListener(v ->
            startActivity(new Intent(
                this, SettingsActivity.class)));

        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(content);

        root.addView(scroll,
            new LinearLayout.LayoutParams(-1, 0, 1));

        if (currentTab.equals("Главная")) {
            showHome();
        } else if (currentTab.equals("Shorts")) {
            showShorts();
        } else if (currentTab.equals("Подписки")) {
            showSubscriptions();
        } else {
            showProfile();
        }

        addNavigation();

        setContentView(root);
    }

    private void showHome() {

        HorizontalScrollView scroll =
            new HorizontalScrollView(this);

        scroll.setHorizontalScrollBarEnabled(false);

        LinearLayout categories = new LinearLayout(this);

        String[] names = {
            "Все", "Музыка", "Игры",
            "Новости", "Технологии", "Спорт"
        };

        for (String name : names) {

            TextView chip = text(name, 14);
            chip.setPadding(dp(16), dp(10),
                dp(16), dp(10));

            chip.setBackground(surface(
                name.equals(category)));

            if (name.equals(category)) {
                chip.setTextColor(
                    android.graphics.Color.BLACK);
            }

            LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-2, -2);

            p.setMargins(0, dp(8), dp(8), dp(12));

            categories.addView(chip, p);

            chip.setOnClickListener(v -> {
                category = name;
                buildUI();
            });
        }

        scroll.addView(categories);
        content.addView(scroll);

        TextView heading = text(
            category.equals("Все")
            ? "Рекомендации"
            : category, 22);

        heading.setTypeface(null, Typeface.BOLD);
        content.addView(heading);

        addCard(
            "▶",
            "Смотреть видео",
            "Открыть YouTube",
            () -> openPlayer(
                category.equals("Все")
                ? "https://m.youtube.com/"
                : searchUrl(category)));

        addCard(
            "♫",
            "Музыка",
            "Музыкальные видео",
            () -> openPlayer(searchUrl("Музыка")));

        addCard(
            "▶",
            "Популярные видео",
            "Смотреть на YouTube",
            () -> openPlayer(
                "https://m.youtube.com/feed/trending"));

        TextView note = text(
            "Собственная лента видео будет подключена "
            + "через YouTube Data API.", 13);

        note.setTextColor(theme.getSecondary());
        note.setPadding(dp(8), dp(16), dp(8), dp(16));

        content.addView(note);
    }

    private void showShorts() {

        content.addView(text("Shorts", 26));

        addCard(
            "▶",
            "Короткие видео",
            "Открыть YouTube Shorts",
            () -> openPlayer(
                "https://m.youtube.com/shorts/"));
    }

    private void showSubscriptions() {

        content.addView(text("Подписки", 26));

        addCard(
            "▤",
            "Мои подписки",
            "Открыть подписки YouTube",
            () -> openPlayer(
                "https://m.youtube.com/feed/subscriptions"));

        content.addView(text(
            "Собственная синхронизация аккаунта "
            + "пока не подключена.", 14));
    }

    private void showProfile() {

        content.addView(text("Вы", 26));

        addCard(
            "●",
            "Аккаунт YouTube",
            "Открыть профиль",
            () -> openPlayer(
                "https://m.youtube.com/feed/you"));

        addCard(
            "◷",
            "История",
            "История просмотров YouTube",
            () -> openPlayer(
                "https://m.youtube.com/feed/history"));

        addCard(
            "⚙",
            "Настройки",
            "You Colors и You Connect",
            () -> startActivity(new Intent(
                this, SettingsActivity.class)));
    }

    private void addCard(String symbol,
                         String title,
                         String subtitle,
                         Runnable action) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(surface(false));

        TextView preview = text(symbol, 48);
        preview.setGravity(Gravity.CENTER);
        preview.setTextColor(theme.getAccent());

        card.addView(preview,
            new LinearLayout.LayoutParams(-1, dp(130)));

        TextView name = text(title, 18);
        name.setTypeface(null, Typeface.BOLD);
        card.addView(name);

        TextView desc = text(subtitle, 14);
        desc.setTextColor(theme.getSecondary());
        card.addView(desc);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);

        p.setMargins(0, dp(8), 0, dp(8));

        content.addView(card, p);

        card.setOnClickListener(v -> action.run());
    }

    private void addNavigation() {

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(4), dp(8), dp(4), dp(8));
        nav.setBackground(surface(false));

        String[] icons = {"⌂", "▶", "▤", "●"};

        String[] tabs = {
            "Главная", "Shorts", "Подписки", "Вы"
        };

        for (int i = 0; i < tabs.length; i++) {

            final String tab = tabs[i];

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);

            TextView icon = text(icons[i], 26);
            icon.setGravity(Gravity.CENTER);

            TextView name = text(tab, 11);
            name.setGravity(Gravity.CENTER);

            if (currentTab.equals(tab)) {
                icon.setTextColor(theme.getAccent());
                name.setTextColor(theme.getAccent());
            }

            item.addView(icon);
            item.addView(name);

            nav.addView(item,
                new LinearLayout.LayoutParams(0, dp(52), 1));

            item.setOnClickListener(v -> {
                currentTab = tab;
                buildUI();
            });
        }

        root.addView(nav);
    }

    private void showSearch() {

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Поиск видео");

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Поиск YouTube")
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Найти", (d, w) -> {

                String query =
                    input.getText().toString().trim();

                if (!query.isEmpty()) {
                    openPlayer(searchUrl(query));
                }
            }).create();

        dialog.show();
    }

    private String searchUrl(String query) {
        return "https://m.youtube.com/results?search_query="
            + Uri.encode(query);
    }

    private void openPlayer(String url) {

        Intent intent = new Intent(
            this, PlayerActivity.class);

        intent.putExtra("url", url);
        startActivity(intent);
    }

    private GradientDrawable surface(boolean selected) {

        GradientDrawable bg = new GradientDrawable();

        bg.setColor(selected
            ? theme.getAccent()
            : theme.getSurface());

        bg.setCornerRadius(dp(22));

        return bg;
    }

    private TextView text(String value, int size) {

        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(theme.getText());

        return view;
    }

    private int dp(float value) {
        return Math.round(value *
            getResources().getDisplayMetrics().density);
    }
            }
