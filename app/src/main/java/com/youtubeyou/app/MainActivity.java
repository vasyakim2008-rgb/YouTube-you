package com.youtubeyou.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.*;
import android.net.Uri;
import android.util.LruCache;

import com.youtubeyou.app.network.YouTubeApi;

import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private ThemeManager theme;
    private LinearLayout root;
    private LinearLayout feed;
    private ScrollView scroll;

    private final YouTubeApi api = new YouTubeApi();

    private final ExecutorService network =
            Executors.newSingleThreadExecutor();

    private final ExecutorService images =
            Executors.newFixedThreadPool(4);

    private final LruCache<String, Bitmap> cache =
            new LruCache<String, Bitmap>(24 * 1024 * 1024) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };

    private YouTubeApi.Feed popular;
    private YouTubeApi.Feed shorts;

    private String nextPage = "";
    private String currentQuery = "";
    private String currentTab = "home";
    private int generation = 0;
    private boolean loading = false;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);String crash = getSharedPreferences("you_debug", 0)
    .getString("crash", "");

if (!crash.isEmpty()) {
    new android.app.AlertDialog.Builder(this)
        .setTitle("You Debug 2.0")
        .setMessage(crash)
        .setPositiveButton("OK", null)
        .show();

    getSharedPreferences("you_debug", 0)
        .edit().remove("crash").apply();
}
        theme = new ThemeManager(this);
        showHome();
    }

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable surface(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView text(String value, int size, boolean medium) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(theme.getText());

        view.setTypeface(Typeface.create(
                medium ? "sans-serif-medium" : "sans-serif",
                Typeface.NORMAL
        ));

        return view;
    }

    private TextView action(String value, Runnable task) {
        TextView view = text(value, 16, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(12), dp(12), dp(12));
        view.setOnClickListener(v -> task.run());
        return view;
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void buildLayout() {

        root = vertical();
        root.setBackgroundColor(theme.getBackground());

        getWindow().setStatusBarColor(theme.getBackground());
        getWindow().setNavigationBarColor(theme.getBackground());

        getWindow().getDecorView().setSystemUiVisibility(
                theme.isLight()
                        ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                        : 0
        );

        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(6), dp(8), dp(6));

        TextView logo = text("▶", 25, true);
        logo.setTextColor(theme.getAccent());
        header.addView(logo);

        TextView title = text(" YouTube You", 22, true);

        header.addView(title,
                new LinearLayout.LayoutParams(
                        0, dp(52), 1));

        title.setGravity(Gravity.CENTER_VERTICAL);

        header.addView(action("⌕", this::showSearch));
        header.addView(action("↻", this::refresh));
        header.addView(action("⚙", () ->
                startActivity(new Intent(
                        this, SettingsActivity.class))));

        root.addView(header);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);

        feed = vertical();
        feed.setPadding(dp(12), dp(8), dp(12), dp(16));

        scroll.addView(feed);

        root.addView(scroll,
                new LinearLayout.LayoutParams( -1, 0, 1));

        buildNavigation();
    }

    private void buildNavigation() {

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(4), dp(6), dp(4), dp(6));

        nav.setBackground(surface(theme.getSurface(), 28));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(72));

        params.setMargins(dp(10), dp(4), dp(10), dp(8));

        root.addView(nav, params);

        navItem(nav, "⌂", "Главная", "home",
                this::showHome);

        navItem(nav, "▶", "Shorts", "shorts",
                this::showShorts);

        navItem(nav, "▣", "Подписки", "subscriptions",
                () -> openPlayer(
                    "https://m.youtube.com/feed/subscriptions"));

        navItem(nav, "◉", "Вы", "profile",
                () -> openPlayer(
                    "https://m.youtube.com/feed/you"));
    }

    private void navItem(LinearLayout nav,
                         String icon,
                         String name,
                         String tab,
                         Runnable task) {

        LinearLayout item = vertical();
        item.setGravity(Gravity.CENTER);

        TextView symbol = text(icon, 24, true);
        TextView label = text(name, 11, false);

        if (currentTab.equals(tab)) {
            symbol.setTextColor(theme.getAccent());
            label.setTextColor(theme.getAccent());
        }

        item.addView(symbol);
        item.addView(label);

        nav.addView(item,
                new LinearLayout.LayoutParams(0, -1, 1));

        item.setOnClickListener(v -> task.run());
    }

    private void categories() {

        HorizontalScrollView horizontal =
                new HorizontalScrollView(this);

        horizontal.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(this);

        String[] names = {
                "Все", "Музыка", "Игры",
                "Новости", "Технологии", "Спорт"
        };

        for (String name : names) {

            TextView chip = action(name, () -> {
                if (name.equals("Все")) {
                    showHome();
                } else {
                    loadSearch(name);
                }
            });

            chip.setTextSize(14);
            chip.setBackground(surface(
                    name.equals("Все")
                            ? theme.getAccent()
                            : theme.getSurface(), 18));

            if (name.equals("Все")) {
                chip.setTextColor(Color.WHITE);
            }

            LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(-2, dp(44));

            p.setMargins(0, 0, dp(8), 0);
            row.addView(chip, p);
        }

        horizontal.addView(row);
        feed.addView(horizontal);
        space(16);
    }

    private void space(int height) {
        feed.addView(new View(this),
                new LinearLayout.LayoutParams(-1, dp(height)));
    }

    private void status(String message) {
        TextView view = text(message, 15, false);
        view.setPadding(dp(12), dp(24), dp(12), dp(24));
        view.setGravity(Gravity.CENTER);
        feed.addView(view);
    }

    private void showHome() {

        currentTab = "home";
        currentQuery = "";
        int requestId = ++generation;

        buildLayout();
        categories();

        if (popular != null) {
            renderHome();
            return;
        }

        status("Загрузка видео…");

        network.execute(() -> {
            try {
                YouTubeApi.Feed result = api.popular("");

                runOnUiThread(() -> {
                    if (requestId != generation || isDestroyed())
                        return;

                    popular = result;
                    renderHome();
                });

                if (shorts == null) {
                    try {
                        YouTubeApi.Feed shortResult =
                                api.shortVideos("");

                        runOnUiThread(() -> {
                            if (isDestroyed()) return;

                            shorts = shortResult;

                            if (requestId == generation) {
                                renderHome();
                            }
                        });

                    } catch (Exception ignored) {
                        // Основная лента продолжает работать.
                    }
                }

            } catch (Exception e) {
                showError(requestId, e);
            }
        });
    }

    private void renderHome() {

        feed.removeAllViews();
        categories();

        if (popular.videos.isEmpty()) {
            status("Видео не найдены");
        }

        for (int i = 0; i < popular.videos.size(); i++) {

            if (i == 2 && shorts != null) {
                addShortsShelf();
            }

            addVideo(popular.videos.get(i));
        }

        if (popular.videos.size() < 3 && shorts != null) {
            addShortsShelf();
        }

        nextPage = popular.nextPageToken;
        addMore();
    }

    private void addVideo(YouTubeApi.Video video) {

        LinearLayout card = vertical();

        card.setBackground(surface(theme.getSurface(), 20));
        card.setClipToOutline(true);

        FrameLayout preview = new FrameLayout(this);

        int width = getResources()
                .getDisplayMetrics().widthPixels - dp(24);

        int height = width * 9 / 16;

        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackgroundColor(theme.getSurface());

        preview.addView(image,
                new FrameLayout.LayoutParams(-1, -1));

        loadImage(video.thumbnail, image);

        String duration = formatDuration(video.duration);

        if (!duration.isEmpty()) {

            TextView time = text(duration, 12, true);
            time.setTextColor(Color.WHITE);
            time.setPadding(dp(6), dp(3), dp(6), dp(3));
            time.setBackground(surface(0xDD000000, 6));

            FrameLayout.LayoutParams timeParams =
                    new FrameLayout.LayoutParams(-2, -2,
                            Gravity.BOTTOM | Gravity.RIGHT);

            timeParams.setMargins(0, 0, dp(8), dp(8));
            preview.addView(time, timeParams);
        }

        card.addView(preview,
                new LinearLayout.LayoutParams(-1, height));

        TextView title = text(video.title, 16, true);
        title.setMaxLines(3);
        title.setPadding(dp(12), dp(12), dp(12), dp(4));
        card.addView(title);

        String info = video.channel;

        if (!video.views.isEmpty()) {
            info += " • " + formatViews(video.views);
        }

        TextView details = text(info, 13, false);
        details.setTextColor(theme.getSecondary());
        details.setPadding(dp(12), 0, dp(12), dp(14));
        card.addView(details);

        card.setOnClickListener(v ->
                openPlayer("https://m.youtube.com/watch?v="
                        + Uri.encode(video.id)));

        feed.addView(card);
        space(16);
    }

    private void addShortsShelf() {

        TextView title = text("▶  Короткие видео", 22, true);
        title.setTextColor(theme.getAccent());
        feed.addView(title);

        space(12);

        HorizontalScrollView horizontal =
                new HorizontalScrollView(this);

        horizontal.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(this);

        for (YouTubeApi.Video video : shorts.videos) {

            LinearLayout card = vertical();
            card.setBackground(surface(theme.getSurface(), 20));
            card.setClipToOutline(true);

            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);

            card.addView(image,
                    new LinearLayout.LayoutParams(-1, dp(240)));

            loadImage(video.thumbnail, image);

            TextView name = text(video.title, 13, true);
            name.setMaxLines(3);
            name.setPadding(dp(8), dp(8), dp(8), dp(8));

            card.addView(name);

            LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(dp(145), -2);

            p.setMargins(0, 0, dp(10), 0);

            row.addView(card, p);

            card.setOnClickListener(v ->
                    openPlayer("https://m.youtube.com/watch?v="
                            + Uri.encode(video.id)));
        }

        horizontal.addView(row);
        feed.addView(horizontal);

        space(20);
    }

    private void showShorts() {

        currentTab = "shorts";
        int requestId = ++generation;

        buildLayout();

        if (shorts != null) {
            addShortsShelf();
            return;
        }

        status("Загрузка коротких видео…");

        network.execute(() -> {
            try {
                YouTubeApi.Feed result = api.shortVideos("");

                runOnUiThread(() -> {
                    if (requestId != generation || isDestroyed())
                        return;

                    shorts = result;
                    feed.removeAllViews();
                    addShortsShelf();
                });

            } catch (Exception e) {
                showError(requestId, e);
            }
        });
    }

    private void showSearch() {

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Поиск видео");

        new AlertDialog.Builder(this)
                .setTitle("Поиск YouTube")
                .setView(input)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Найти", (dialog, which) -> {

                    String query = input.getText()
                            .toString().trim();

                    if (!query.isEmpty()) {
                        loadSearch(query);
                    }
                })
                .show();
    }

    private void loadSearch(String query) {

        currentTab = "search";
        currentQuery = query;
        int requestId = ++generation;

        buildLayout();
        status("Поиск: " + query);

        network.execute(() -> {
            try {
                YouTubeApi.Feed result = api.search(query, "");

                runOnUiThread(() -> {
                    if (requestId != generation || isDestroyed())
                        return;

                    feed.removeAllViews();

                    if (result.videos.isEmpty()) {
                        status("Ничего не найдено");
                    }

                    for (YouTubeApi.Video video : result.videos) {
                        addVideo(video);
                    }

                    nextPage = result.nextPageToken;
                    addMore();
                });

            } catch (Exception e) {
                showError(requestId, e);
            }
        });
    }

    private void addMore() {

        if (nextPage.isEmpty()) return;

        TextView more = action("Загрузить ещё", () -> {});

        more.setBackground(surface(theme.getSurface(), 20));

        feed.addView(more);

        more.setOnClickListener(v -> {

            if (loading) return;

            loading = true;
            more.setText("Загрузка…");

            String token = nextPage;
            String query = currentQuery;
            int requestId = generation;

            network.execute(() -> {
                try {

                    YouTubeApi.Feed result = query.isEmpty()
                            ? api.popular(token)
                            : api.search(query, token);

                    runOnUiThread(() -> {

                        loading = false;

                        if (requestId != generation || isDestroyed())
                            return;

                        feed.removeView(more);

                        for (YouTubeApi.Video video : result.videos) {
                            addVideo(video);
                        }

                        if (query.isEmpty() && popular != null) {
                            popular.videos.addAll(result.videos);
                            popular.nextPageToken =
                                    result.nextPageToken;
                        }

                        nextPage = result.nextPageToken;
                        addMore();
                    });

                } catch (Exception e) {
                    runOnUiThread(() -> {
                        loading = false;
                        more.setText("Повторить загрузку");
                    });
                }
            });
        });
    }

    private void loadImage(String url, ImageView image) {

        if (url == null || url.isEmpty()) return;

        Bitmap saved = cache.get(url);

        if (saved != null) {
            image.setImageBitmap(saved);
            return;
        }

        images.execute(() -> {
            try {
                java.net.URLConnection connection =
                        new URL(url).openConnection();

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                Bitmap bitmap;

                try (java.io.InputStream stream =
                             connection.getInputStream()) {
                    bitmap = BitmapFactory.decodeStream(stream);
                }

                if (bitmap != null) {
                    cache.put(url, bitmap);

                    runOnUiThread(() -> {
                        if (!isDestroyed()) {
                            image.setImageBitmap(bitmap);
                        }
                    });
                }

            } catch (Exception ignored) {
            }
        });
    }

    private String formatViews(String value) {

        try {
            long count = Long.parseLong(value);

            if (count >= 1000000) {
                return String.format(
                        java.util.Locale.US,
                        "%.1f млн просмотров",
                        count / 1000000.0);
            }

            if (count >= 1000) {
                return count / 1000 + " тыс. просмотров";
            }

            return count + " просмотров";

        } catch (Exception e) {
            return value;
        }
    }

    private String formatDuration(String value) {

        try {
            long seconds =
                    java.time.Duration.parse(value).getSeconds();

            long hours = seconds / 3600;
            long minutes = seconds % 3600 / 60;
            long remainder = seconds % 60;

            if (hours > 0) {
                return String.format(
                        java.util.Locale.US,
                        "%d:%02d:%02d",
                        hours, minutes, remainder);
            }

            return String.format(
                    java.util.Locale.US,
                    "%d:%02d", minutes, remainder);

        } catch (Exception e) {
            return "";
        }
    }

    private void showError(int requestId, Exception e) {

        runOnUiThread(() -> {

            if (requestId != generation || isDestroyed())
                                return;

            feed.removeAllViews();

            status("Не удалось загрузить видео\n"
                    + e.getMessage());

            feed.addView(action("Повторить", this::refresh));
        });
    }

    private void refresh() {

        if (currentTab.equals("search")) {
            loadSearch(currentQuery);

        } else if (currentTab.equals("shorts")) {
            shorts = null;
            showShorts();

        } else {
            popular = null;
            shorts = null;
            showHome();
        }
    }

    private void openPlayer(String url) {

        Intent intent = new Intent(this, PlayerActivity.class);
        intent.putExtra("url", url);
        startActivity(intent);
    }

    @Override
protected void onResume() {
    super.onResume();

    if (root == null) return;

    theme = new ThemeManager(this);

    if ("shorts".equals(currentTab)) {
        showShorts();
    } else if ("search".equals(currentTab)) {
        loadSearch(currentQuery);
    } else {
        showHome();
    }
}
    

    @Override
    public void onBackPressed() {
        if (!currentTab.equals("home")) {
            showHome();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        network.shutdownNow();
        images.shutdownNow();
        super.onDestroy();
    }
}
