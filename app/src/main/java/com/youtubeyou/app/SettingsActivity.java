package com.youtubeyou.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.webkit.CookieManager;
import android.webkit.WebStorage;
import android.widget.*;
import android.view.Gravity;

import com.youtubeyou.app.network.YouConnect;

public class SettingsActivity extends Activity {

    private ThemeManager theme;
    private LinearLayout root;
    private String screen = "Настройки";

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        theme = new ThemeManager(this);
        showSettings();
    }

    private int dp(float value) {
        return Math.round(value *
            getResources().getDisplayMetrics().density);
    }

    private void page(String title) {

        screen = title;

        getWindow().setStatusBarColor(theme.getBackground());
        getWindow().setNavigationBarColor(theme.getBackground());

        int flags = theme.isLight()
            ? android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            : 0;

        getWindow().getDecorView().setSystemUiVisibility(flags);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(theme.getBackground());

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24));

        TextView header = label("‹   " + title, 26);
        header.setTypeface(null, Typeface.BOLD);
        header.setOnClickListener(v -> onBackPressed());

        root.addView(header);
        scroll.addView(root);
        setContentView(scroll);
    }

    private TextView label(String text, int size) {

        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(theme.getText());
        view.setPadding(0, dp(12), 0, dp(12));

        return view;
    }

    private GradientDrawable surface() {

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(theme.getSurface());
        bg.setCornerRadius(dp(22));
        bg.setStroke(dp(1), theme.getAccent());

        return bg;
    }

    private void item(String title, String subtitle,
                      Runnable action) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(10), dp(16), dp(10));
        card.setBackground(surface());

        TextView name = label(title + "   ›", 17);
        name.setPadding(0, dp(4), 0, dp(4));

        TextView description = label(subtitle, 13);
        description.setTextColor(theme.getSecondary());
        description.setPadding(0, 0, 0, dp(4));

        card.addView(name);
        card.addView(description);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, dp(5), 0, dp(5));

        root.addView(card, params);
        card.setOnClickListener(v -> action.run());
    }

    private void button(String text, Runnable action) {
        item(text, "", action);
    }

    private void message(String title, String text) {
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(text)
            .setPositiveButton("OK", null)
            .show();
    }

    private void showSettings() {

        page("Настройки");

        item("Аккаунты", "Аккаунт Google",
            () -> infoPage("Аккаунты",
            "Авторизация Google пока не подключена."));

        item("You Colors", "Цвета, темы и Liquid Glass",
            this::showColors);

        item("You Connect", "Подключение и диагностика",
            this::showConnect);

        item("Воспроизведение", "Настройки видео",
            () -> infoPage("Воспроизведение",
            "Качество видео и скорость можно менять "
            + "в интерфейсе YouTube. Собственные настройки "
            + "плеера пока не подключены."));

        item("Уведомления", "Управление уведомлениями",
            () -> infoPage("Уведомления",
            "Приложение пока не отправляет уведомления."));

        item("История", "История просмотров и поиска",
            () -> infoPage("История",
            "Собственная история пока не реализована. "
            + "История YouTube управляется самим сервисом."));

        item("Конфиденциальность", "Очистка данных",
            this::showPrivacySettings);

        item("Политика конфиденциальности",
            "Обработка данных", this::showPrivacy);

        item("Условия использования", "Правила приложения",
            this::showTerms);

        item("Обновления", "Релизы GitHub",
            () -> openUrl(
            "https://github.com/vasyakim2008-rgb/YouTube-You/releases"));

        item("О приложении", "YouTube You 0.4 Alpha",
            this::showAbout);
    }

    private void showColors() {

        page("You Colors");

        root.addView(label("Тема приложения", 20));

        String[] modes = {
            "Светлая", "Тёмная", "AMOLED", "Системная"
        };

        RadioGroup group = new RadioGroup(this);

        for (String mode : modes) {

            RadioButton radio = new RadioButton(this);
            radio.setText(mode);
            radio.setTextColor(theme.getText());
            radio.setId(android.view.View.generateViewId());

            group.addView(radio);

            if (mode.equals(theme.getMode())) {
                radio.setChecked(true);
            }

            radio.setOnClickListener(v -> {
                theme.setMode(mode);
                showColors();
            });
        }

        root.addView(group);
        root.addView(label("Акцентный цвет", 20));

        String[] colors = {
            "#20B986", "#FF4545",
            "#5795ED", "#A78BFA",
            "#FF8C42", "#F472B6",
            "#FFFFFF", "#FFD700"
        };

        LinearLayout row = null;

        for (int i = 0; i < colors.length; i++) {

            if (i % 4 == 0) {
                row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER);
                root.addView(row);
            }

            final int color = Color.parseColor(colors[i]);

            TextView circle = new TextView(this);
            circle.setGravity(Gravity.CENTER);
            circle.setTextSize(24);
            circle.setTextColor(Color.BLACK);

            if (theme.getAccent() == color) {
                circle.setText("✓");
            }

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(color);

            circle.setBackground(bg);
            circle.setContentDescription(colors[i]);

            LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(dp(48), dp(48));

            params.setMargins(dp(6), dp(8), dp(6), dp(8));

            row.addView(circle, params);

            circle.setOnClickListener(v -> {
                theme.setAccent(color);
                showColors();
            });
        }

        root.addView(label("Свой HEX-цвет", 20));

        EditText hex = new EditText(this);
        hex.setSingleLine(true);
        hex.setTextColor(theme.getText());
        hex.setText(String.format("#%06X",
            theme.getAccent() & 0xFFFFFF));

        root.addView(hex);

        button("Применить цвет", () -> {

            String value = hex.getText().toString().trim();

            if (value.matches("#[0-9a-fA-F]{6}")) {
                theme.setAccent(Color.parseColor(value));
                showColors();
            } else {
                message("Ошибка", "Пример цвета: #20B986");
            }
        });

        root.addView(label("Liquid Glass", 20));

        Switch glass = new Switch(this);
        glass.setText("Стеклянное оформление");
        glass.setTextColor(theme.getText());
        glass.setChecked(theme.isGlass());

        root.addView(glass);

        glass.setOnCheckedChangeListener((v, checked) -> {
            theme.setGlass(checked);
            showColors();
        });

        if (theme.isGlass()) {

            TextView opacity = label(
                "Плотность стекла: " + theme.getOpacity() + "%", 16);

            root.addView(opacity);

            SeekBar slider = new SeekBar(this);
            slider.setMax(100);
            slider.setProgress(theme.getOpacity());

            root.addView(slider);

            slider.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

                public void onProgressChanged(
                    SeekBar bar, int progress, boolean user) {

                    theme.setOpacity(progress);
                    opacity.setText(
                        "Плотность стекла: " + progress + "%");
                }

                public void onStartTrackingTouch(SeekBar bar) {}

                public void onStopTrackingTouch(SeekBar bar) {
                    showColors();
                }
            });
        }

        item("Предпросмотр", "Оформление карточек",
            () -> message("You Colors", "Цвета сохранены."));

        button("Сбросить оформление", () -> {
            theme.reset();
            showColors();
        });
    }

    private void showConnect() {

        page("You Connect");

        root.addView(label("Диагностика подключения", 20));

        TextView result = label("Готов к проверке", 16);

        button("Прямое подключение",
            () -> test(false, result));

        button("Secure DNS",
            () -> test(true, result));

        root.addView(result);

        root.addView(label(
            "Secure DNS используется для диагностики. "
            + "WebView пока не использует этот сетевой движок. "
            + "Anti-DPI находится в разработке.", 14));
    }

    private void test(boolean secure, TextView result) {

        result.setText("Проверяем подключение...");

        new Thread(() -> {

            String response = YouConnect.test(secure);

            runOnUiThread(() -> result.setText(response));

        }).start();
    }

    private void showPrivacySettings() {

        page("Конфиденциальность");

        item("Удалить cookies",
            "Может привести к выходу из аккаунтов", () -> {

            new AlertDialog.Builder(this)
                .setTitle("Удалить cookies?")
                .setMessage("Данные входа в WebView могут быть удалены.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, w) -> {

                    CookieManager.getInstance()
                        .removeAllCookies(removed -> {
                            CookieManager.getInstance().flush();
                            message("Готово", "Очистка cookies завершена.");
                        });
                }).show();
        });

        item("Очистить хранилище сайтов",
            "Удаление данных WebView", () -> {

            new AlertDialog.Builder(this)
                .setTitle("Очистить хранилище?")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Очистить", (d, w) -> {

                    WebStorage.getInstance().deleteAllData();

                    message("Хранилище",
                        "Запрос на удаление данных отправлен.");
                }).show();
        });

        button("Политика конфиденциальности",
            this::showPrivacy);
    }

    private void showPrivacy() {

        infoPage("Политика конфиденциальности",

            "YouTube You 0.4 Alpha\n\n"

            + "1. О приложении\n"
            + "YouTube You — независимый экспериментальный "
            + "клиент для Android.\n\n"

            + "2. Локальные данные\n"
            + "Настройки оформления сохраняются на устройстве. "
            + "WebView может хранить cookies и данные сайтов.\n\n"

            + "3. Сетевые подключения\n"
            + "Приложение подключается к YouTube. "
            + "При проверке Secure DNS используется Cloudflare. "
            + "Эти сервисы могут получать IP-адрес и сетевые данные.\n\n"

            + "4. Аккаунты\n"
            + "Собственная авторизация Google пока не реализована.\n\n"

            + "5. Управление данными\n"
            + "Cookies и хранилище сайтов можно очистить "
            + "в разделе конфиденциальности. "
            + "Это не удаляет данные с серверов YouTube.\n\n"

            + "6. Сторонние сервисы\n"
            + "На использование YouTube и Cloudflare "
            + "распространяются их собственные политики.\n\n"

            + "7. Обратная связь\n"
            + "Через репозиторий проекта на GitHub.");
    }

    private void showTerms() {

        infoPage("Условия использования",

            "YouTube You является независимым "
            + "экспериментальным проектом.\n\n"

            + "Приложение не является официальным "
            + "продуктом Google или YouTube.\n\n"

            + "При использовании сторонних сервисов "
            + "необходимо соблюдать их условия использования.\n\n"

            + "Доступность видео и сетевых функций "
            + "не гарантируется.");
    }

    private void showAbout() {

        page("О приложении");

        root.addView(label("YouTube You", 30));
        root.addView(label("0.4 Alpha", 20));

        root.addView(label(
            "You Colors\n"
            + "You Connect\n"
            + "Liquid Glass UI\n\n"
            + "Независимый проект для Android.", 16));

        button("GitHub", () -> openUrl(
            "https://github.com/vasyakim2008-rgb/YouTube-You"));
    }

    private void infoPage(String title, String text) {
        page(title);
        root.addView(label(text, 16));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(
                Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            message("Ошибка", "Не удалось открыть ссылку.");
        }
    }

    @Override
    public void onBackPressed() {
        if (screen.equals("Настройки")) {
            super.onBackPressed();
        } else {
            showSettings();
        }
    }
}
