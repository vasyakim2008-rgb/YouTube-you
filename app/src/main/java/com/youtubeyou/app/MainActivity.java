
package com.youtubeyou.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.*;
import android.net.Uri;
import android.util.LruCache;

import com.youtubeyou.app.network.YouTubeApi;

import java.net.URL;
import java.util.Locale;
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
    private YouTubeApi.Feed searchResults;

    private String nextPage = "";
    private String currentQuery = "";
    private String currentTab = "home";

    private int generation = 0;
    private boolean loading = false;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        theme = new ThemeManager(this);

        String crash = getSharedPreferences("you_debug", 0)
                .getString("crash", "");

        if (!crash.isEmpty()) {

            new AlertDialog.Builder(this)
                    .setTitle("You Debug 2.0")
                    .setMessage(crash)
                    .setPositiveButton("OK", null)
                    .show();

            getSharedPreferences("you_debug", 0)
                    .edit().remove("crash").apply();
        }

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

    private LinearLayout vertical() {

        LinearLayout layout = new LinearLayout(this);

        layout.setOrientation(LinearLayout.VERTICAL);

        return layout;
    }

    private TextView text(String value, int size, boolean medium) {

        TextView view = new TextView(this);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(theme.getText());

        try {
    view.setTypeface(Typeface.createFromFile(
        medium
            ? "/system/fonts/Roboto-Medium.ttf"
            : "/system/fonts/Roboto-Regular.ttf"));
} catch (Exception e) {
    view.setTypeface(Typeface.create(
        "sans-serif", Typeface.NORMAL));
        }
        view.setIncludeFontPadding(false);

        return view;
    }

    private TextView action(String value, Runnable task) {

        TextView view = text(value, 15, true);

        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(14), dp(12), dp(14), dp(12));

        view.setOnClickListener(v -> task.run());

        return view;
    }

    // ========================================
    // YOU ICONS 2.0
    // ========================================

    private class YouIcon extends View {

        private final String type;
        private final boolean selected;

        private final Paint p =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        YouIcon(String type, boolean selected) {

            super(MainActivity.this);

            this.type = type;
            this.selected = selected;
        }

        @Override
        protected void onDraw(Canvas c) {

            super.onDraw(c);

            float size = Math.min(
                    dp(24),
                    Math.min(getWidth(), getHeight()));

            c.save();

            c.translate(
                    (getWidth() - size) / 2f,
                    (getHeight() - size) / 2f);

            c.scale(size / 24f, size / 24f);

            p.setColor(selected
                    ? theme.getAccent()
                    : theme.getText());

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.8f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);

            Path path = new Path();

            switch (type) {

                case "search":

                    c.drawCircle(10, 10, 6, p);
                    c.drawLine(14.5f, 14.5f, 21, 21, p);

                    break;

                case "refresh":

                    c.drawArc(4, 4, 20, 20,
                            40, 300, false, p);

                    c.drawLine(20, 3, 20, 9, p);
                    c.drawLine(14, 9, 20, 9, p);

                    break;

                case "settings":

                    c.drawCircle(12, 12, 7, p);
                    c.drawCircle(12, 12, 3, p);

                    for (int i = 0; i < 8; i++) {

                        c.save();
                        c.rotate(i * 45, 12, 12);
                        c.drawLine(12, 2, 12, 5, p);
                        c.restore();
                    }

                    break;

                case "home":

                    path.moveTo(3, 10);
                    path.lineTo(12, 3);
                    path.lineTo(21, 10);
                    path.lineTo(19, 10);
                    path.lineTo(19, 21);
                    path.lineTo(14, 21);
                    path.lineTo(14, 15);
                    path.lineTo(10, 15);
                    path.lineTo(10, 21);
                    path.lineTo(5, 21);
                    path.lineTo(5, 10);
                    path.close();

                    if (selected) {
                        p.setStyle(Paint.Style.FILL);
                    }

                    c.drawPath(path, p);

                    break;

                case "shorts":

                    path.moveTo(14, 3);
                    path.cubicTo(19, 0, 23, 7, 18, 10);
                    path.lineTo(15, 12);
                    path.cubicTo(22, 14, 21, 19, 16, 21);
                    path.lineTo(10, 23);
                    path.cubicTo(4, 25, 1, 18, 6, 15);
                    path.lineTo(9, 12);
                    path.cubicTo(2, 10, 3, 7, 8, 5);
                    path.close();

                    c.drawPath(path, p);

                    Path play = new Path();

                    play.moveTo(10, 8);
                    play.lineTo(16, 12);
                    play.lineTo(10, 16);
                    play.close();

                    p.setStyle(Paint.Style.FILL);

                    c.drawPath(play, p);

                    break;

                case "subscriptions":

                    c.drawLine(7, 3, 17, 3, p);
                    c.drawLine(4, 6, 20, 6, p);

                    c.drawRoundRect(
                            3, 9, 21, 22,
                            3, 3, p);

                    path.moveTo(10, 12);
                    path.lineTo(16, 15.5f);
                    path.lineTo(10, 19);
                    path.close();

                    p.setStyle(Paint.Style.FILL);

                    c.drawPath(path, p);

                    break;

                case "profile":

                    c.drawCircle(12, 12, 10, p);
                    c.drawCircle(12, 9, 3, p);

                    c.drawArc(6, 13, 18, 23,
                            180, 180, false, p);

                    break;
            }

            c.restore();
        }
    }

    private View iconButton(String type, Runnable task) {

        YouIcon icon = new YouIcon(type, false);

        icon.setLayoutParams(
                new LinearLayout.LayoutParams(
                        dp(40), dp(48)));

        icon.setContentDescription(
                type.equals("search") ? "Поиск"
                : type.equals("refresh") ? "Обновить"
                : "Настройки");

        icon.setOnClickListener(v -> {

            v.animate().cancel();

            v.setScaleX(0.85f);
            v.setScaleY(0.85f);

            v.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(180)
                    .start();

            task.run();
        });

        return icon;
    }

    // ========================================
    // MAIN INTERFACE 2.0
    // ========================================

    private void buildLayout() {

        root = vertical();

        root.setBackgroundColor(theme.getBackground());

        getWindow().setStatusBarColor(
                theme.getBackground());

        getWindow().setNavigationBarColor(
                theme.getBackground());

        getWindow().getDecorView().setSystemUiVisibility(
                theme.isLight()
                        ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                        : 0);

        setContentView(root);

        buildHeader();

        scroll = new ScrollView(this);

        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

        feed = vertical();

        feed.setPadding(
                dp(12), dp(8), dp(12), dp(16));

        scroll.addView(feed);

        root.addView(scroll,
                new LinearLayout.LayoutParams(-1, 0, 1));

        buildNavigation();
    }

    private void buildHeader() {

        LinearLayout header = new LinearLayout(this);

        header.setGravity(Gravity.CENTER_VERTICAL);

        header.setPadding(
                dp(12), dp(6), dp(6), dp(6));

        ImageView logo = new ImageView(this);

        logo.setImageResource(R.drawable.you_logo);
logo.setColorFilter(theme.getAccent());
        logo.setScaleType(
                ImageView.ScaleType.FIT_CENTER);

        logo.setContentDescription("YouTube You");

        header.addView(logo,
                new LinearLayout.LayoutParams(
                        dp(54), dp(37)));

        logo.setOnClickListener(v -> showHome());

        TextView title = text("YouTube You", 21, true);

        try {
    title.setTypeface(Typeface.createFromFile(
        "/system/fonts/Roboto-Bold.ttf"));
} catch (Exception e) {
    title.setTypeface(Typeface.DEFAULT_BOLD);
        }

        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setSingleLine(true);

        title.setAutoSizeTextTypeUniformWithConfiguration(
                13, 21, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);

        title.setPadding(dp(7), 0, 0, 0);

        header.addView(title,
                new LinearLayout.LayoutParams(
                        0, dp(52), 1));

        header.addView(
                iconButton("search", this::showSearch));

        header.addView(
                iconButton("refresh", this::refresh));

        header.addView(
                iconButton("settings", () ->
                        startActivity(new Intent(
                                this, SettingsActivity.class))));

        root.addView(header);
    }

    // ========================================
    // FLAT NAVIGATION
    // ========================================

    private void buildNavigation() {

        View line = new View(this);

        line.setBackgroundColor(theme.getSurface());

        root.addView(line,
                new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout nav = new LinearLayout(this);

        nav.setGravity(Gravity.CENTER);

        nav.setPadding(dp(2), dp(5), dp(2), dp(5));

        nav.setBackgroundColor(theme.getBackground());

        root.addView(nav,
                new LinearLayout.LayoutParams(-1, dp(64)));

        navItem(nav, "home", "Главная",
                this::showHome);

        navItem(nav, "shorts", "Shorts",
                this::showShorts);

        navItem(nav, "subscriptions", "Подписки",
                this::showSubscriptions);

        navItem(nav, "profile", "Вы",
                this::showProfile);
    }

    private void navItem(
            LinearLayout nav,
            String tab,
            String name,
            Runnable task) {

        boolean selected = currentTab.equals(tab)
                || (tab.equals("home")
                && currentTab.equals("search"));

        LinearLayout item = vertical();

        item.setGravity(Gravity.CENTER);

        YouIcon symbol = new YouIcon(tab, selected);

        item.addView(symbol,
                new LinearLayout.LayoutParams(
                        dp(28), dp(28)));

        TextView label = text(name, 11, selected);

        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setPadding(0, dp(4), 0, 0);

        label.setTextColor(selected
                ? theme.getAccent()
                : theme.getText());

        item.addView(label);

        nav.addView(item,
                new LinearLayout.LayoutParams(0, -1, 1));

        item.setContentDescription(name);

        item.setOnClickListener(v -> task.run());
    }

    // ========================================
    // CATEGORIES
    // ========================================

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

            boolean selected = name.equals("Все")
                    ? currentQuery.isEmpty()
                    : name.equals(currentQuery);

            TextView chip = action(name, () -> {

                if (name.equals("Все")) {
                    showHome();
                } else {
                    loadSearch(name);
                }
            });

            chip.setTextSize(14);

            chip.setBackground(surface(
                    selected
                            ? theme.getAccent()
                            : theme.getSurface(), 9));

            if (selected) {

                int color = theme.getAccent();

                double brightness =
                        Color.red(color) * 0.299
                        + Color.green(color) * 0.587
                        + Color.blue(color) * 0.114;

                chip.setTextColor(brightness > 170
                        ? Color.BLACK : Color.WHITE);
            }

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            -2, dp(38));

            params.setMargins(0, 0, dp(8), 0);

            row.addView(chip, params);
        }

        horizontal.addView(row);

        feed.addView(horizontal);

        space(16);
    }

    private void space(int height) {

        feed.addView(new View(this),
                new LinearLayout.LayoutParams(
                        -1, dp(height)));
    }

    private void status(String message) {

        TextView view = text(message, 15, false);

        view.setGravity(Gravity.CENTER);

        view.setTextColor(theme.getSecondary());

        view.setPadding(
                dp(12), dp(24), dp(12), dp(24));

        feed.addView(view);
    }

    // ========================================
    // YOU LOADING
    // ========================================

    private void showLoading(String message) {

        LinearLayout box = vertical();

        box.setGravity(Gravity.CENTER);

        box.setPadding(
                dp(16), dp(64), dp(16), dp(64));

        ProgressBar spinner = new ProgressBar(this);

        spinner.setIndeterminate(true);

        spinner.setIndeterminateTintList(
                android.content.res.ColorStateList.valueOf(
                        theme.getAccent()));

        box.addView(spinner,
                new LinearLayout.LayoutParams(
                        dp(38), dp(38)));

        TextView label = text(message, 14, false);

        label.setGravity(Gravity.CENTER);
        label.setTextColor(theme.getSecondary());
        label.setPadding(0, dp(16), 0, 0);

        box.addView(label);

        feed.addView(box);
    }

    private boolean active(int requestId) {

        return requestId == generation
                && !isDestroyed()
                && !isFinishing();
    }

    private void beginScreen() {

        generation++;
        loading = false;
        nextPage = "";

        buildLayout();
    }

    // ========================================
    // HOME FEED
    // ========================================

    private void showHome() {

        currentTab = "home";
        currentQuery = "";

        beginScreen();

        int requestId = generation;

        categories();

        if (popular != null) {

            renderHome();
            return;
        }

        showLoading("Загрузка видео…");

        network.execute(() -> {

            try {

                YouTubeApi.Feed result = api.popular("");

                runOnUiThread(() -> {

                    if (!active(requestId)) return;

                    popular = result;

                    renderHome();
                });

                if (shorts == null) {

                    try {

                        YouTubeApi.Feed shortResult =
                                api.shortVideos("");

                        runOnUiThread(() -> {

                            if (!active(requestId)) return;

                            shorts = shortResult;

                            renderHome();
                        });

                    } catch (Exception ignored) {
                    }
                }

            } catch (Exception e) {

                showError(requestId, e);
            }
        });
    }

    private void renderHome() {

        if (popular == null) return;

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

    // ========================================
    // VIDEO CARDS
    // ========================================

    private void addVideo(YouTubeApi.Video video) {

        LinearLayout card = vertical();

        FrameLayout preview = new FrameLayout(this);

        preview.setBackground(
                surface(theme.getSurface(), 14));

        preview.setClipToOutline(true);

        int width = getResources()
                .getDisplayMetrics().widthPixels - dp(24);

        int height = width * 9 / 16;

        ImageView image = new ImageView(this);

        image.setScaleType(
                ImageView.ScaleType.CENTER_CROP);

        preview.addView(image,
                new FrameLayout.LayoutParams(-1, -1));

        loadImage(video.thumbnail, image);

        String duration = formatDuration(video.duration);

        if (!duration.isEmpty()) {

            TextView time = text(duration, 12, true);

            time.setTextColor(Color.WHITE);

            time.setPadding(
                    dp(6), dp(4), dp(6), dp(4));

            time.setBackground(
                    surface(0xDD000000, 5));

            FrameLayout.LayoutParams timeParams =
                    new FrameLayout.LayoutParams(
                            -2, -2,
                            Gravity.BOTTOM | Gravity.RIGHT);

         
            timeParams.setMargins(
                    0, 0, dp(8), dp(8));

            preview.addView(time, timeParams);
        }

        card.addView(preview,
                new LinearLayout.LayoutParams(-1, height));

        TextView title = text(video.title, 16, true);
        title.setMaxLines(3);
        title.setEllipsize(
                android.text.TextUtils.TruncateAt.END);
        title.setPadding(dp(2), dp(12), dp(2), dp(6));
        card.addView(title);

        String info = video.channel;

        if (video.views != null && !video.views.isEmpty()) {
            info += " • " + formatViews(video.views);
        }

        TextView details = text(info, 13, false);
        details.setTextColor(theme.getSecondary());
        details.setPadding(dp(2), 0, dp(2), dp(8));
        card.addView(details);

        card.setOnClickListener(v ->
                openPlayer("https://m.youtube.com/watch?v="
                        + Uri.encode(video.id)));

        feed.addView(card);
        space(18);
    }

    // SHORTS

    private void addShortsShelf() {
        if (shorts == null || shorts.videos.isEmpty()) return;

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);

        YouIcon icon = new YouIcon("shorts", true);

        heading.addView(icon,
                new LinearLayout.LayoutParams(dp(30), dp(30)));

        TextView title = text("Shorts", 23, true);
        title.setPadding(dp(8), 0, 0, 0);
        heading.addView(title);

        feed.addView(heading);
        space(12);

        HorizontalScrollView horizontal =
                new HorizontalScrollView(this);

        horizontal.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(this);

        for (YouTubeApi.Video video : shorts.videos) {
            row.addView(shortCard(video, dp(150), dp(267)));
        }

        horizontal.addView(row);
        feed.addView(horizontal);
        space(22);
    }

    private View shortCard(
            YouTubeApi.Video video, int width, int height) {

        FrameLayout card = new FrameLayout(this);
        card.setBackground(surface(theme.getSurface(), 14));
        card.setClipToOutline(true);

        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);

        card.addView(image,
                new FrameLayout.LayoutParams(-1, -1));

        loadImage(video.thumbnail, image);

        View shade = new View(this);

        GradientDrawable gradient = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.TRANSPARENT, 0xDD000000});

        shade.setBackground(gradient);

        card.addView(shade,
                new FrameLayout.LayoutParams(
                        -1, dp(110), Gravity.BOTTOM));

        TextView name = text(video.title, 14, true);
        name.setTextColor(Color.WHITE);
        name.setMaxLines(3);
        name.setEllipsize(
                android.text.TextUtils.TruncateAt.END);
        name.setPadding(dp(10), dp(10), dp(10), dp(12));

        card.addView(name,
                new FrameLayout.LayoutParams(
                        -1, -2, Gravity.BOTTOM));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(width, height);

        params.setMargins(0, 0, dp(10), dp(12));
        card.setLayoutParams(params);
        
        card.setOnClickListener(v ->
                openShortsPlayer(video.id));

        return card;
    }

    private void openShortsPlayer(String id) {

        java.util.ArrayList<String> ids =
                new java.util.ArrayList<>();

        if (shorts != null) {
            for (YouTubeApi.Video item : shorts.videos) {
                ids.add(item.id);
            }
        }

        if (!ids.contains(id)) {
            ids.add(id);
        }

        Intent intent = new Intent(
                this, PlayerActivity.class);

        intent.putExtra("url",
                "https://m.youtube.com/shorts/" + id);

        intent.putExtra("shorts", true);
        intent.putStringArrayListExtra("shorts_ids", ids);
        intent.putExtra("shorts_index", ids.indexOf(id));

        startActivity(intent);
    }

    private void showShorts() {
        currentTab = "shorts";
        currentQuery = "";

        beginScreen();

        int requestId = generation;

        if (shorts != null) {
            renderShorts();
            return;
        }

        showLoading("Загрузка Shorts…");

        network.execute(() -> {
            try {
                YouTubeApi.Feed result = api.shortVideos("");

                runOnUiThread(() -> {
                    if (!active(requestId)) return;
                    shorts = result;
                    renderShorts();
                });

            } catch (Exception e) {
                showError(requestId, e);
            }
        });
    }

    private void renderShorts() {
        feed.removeAllViews();

        feed.addView(text("Shorts", 28, true));
        space(16);

        if (shorts == null || shorts.videos.isEmpty()) {
            status("Короткие видео не найдены");
            return;
        }

        int width = getResources()
                .getDisplayMetrics().widthPixels;

        int cardWidth = (width - dp(44)) / 2;

        LinearLayout row = null;

        for (int i = 0; i < shorts.videos.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                feed.addView(row);
            }

            row.addView(shortCard(
                    shorts.videos.get(i),
                    cardWidth,
                    cardWidth * 16 / 9));
        }
    }

    // SEARCH

    
private void showSearch() {

    beginScreen();

    LinearLayout header = (LinearLayout) root.getChildAt(0);
    header.removeAllViews();

    TextView back = action("←", this::showHome);
    back.setTextSize(25);
    header.addView(back);

    EditText input = new EditText(this);

    input.setSingleLine(true);
    input.setHint("Поиск YouTube");
    input.setText(currentQuery);
    input.setTextSize(16);
    input.setTextColor(theme.getText());
    input.setHintTextColor(theme.getSecondary());

    input.setPadding(dp(16), 0, dp(12), 0);
    input.setBackground(surface(theme.getSurface(), 24));

    input.setImeOptions(
        android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);

    header.addView(input,
        new LinearLayout.LayoutParams(0, dp(44), 1));

    Runnable search = () -> {

        String query = input.getText().toString().trim();

        if (query.isEmpty()) return;

        android.view.inputmethod.InputMethodManager keyboard =
            (android.view.inputmethod.InputMethodManager)
            getSystemService(INPUT_METHOD_SERVICE);

        keyboard.hideSoftInputFromWindow(
            input.getWindowToken(), 0);

        loadSearch(query);
    };

    header.addView(iconButton("search", search));

    input.setOnEditorActionListener((v, id, event) -> {
        if (id == android.view.inputmethod.EditorInfo
                .IME_ACTION_SEARCH) {
            search.run();
            return true;
        }
        return false;
    });

    input.requestFocus();

    input.postDelayed(() -> {
        android.view.inputmethod.InputMethodManager keyboard =
            (android.view.inputmethod.InputMethodManager)
            getSystemService(INPUT_METHOD_SERVICE);

        keyboard.showSoftInput(input,
            android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
    }, 200);
}



    private void loadSearch(String query) {
        currentTab = "search";
        currentQuery = query;
        searchResults = null;

        beginScreen();

        int requestId = generation;

        categories();
        showLoading("Поиск: " + query);

        network.execute(() -> {
            try {
                YouTubeApi.Feed result = api.search(query, "");

                runOnUiThread(() -> {
                    if (!active(requestId)) return;
                    searchResults = result;
                    renderSearch();
                });

            } catch (Exception e) {
                showError(requestId, e);
            }
        });
    }
private String compactCount(String value) {
    try {
        long n = Long.parseLong(value);

        if (n >= 1000000) {
            return String.format(Locale.US,
                "%.1f млн", n / 1000000.0);
        }

        if (n >= 1000) {
            return String.format(Locale.US,
                "%.1f тыс.", n / 1000.0);
        }

        return String.valueOf(n);

    } catch (Exception e) {
        return "—";
    }
}

private void addChannel(YouTubeApi.Channel channel) {

    LinearLayout card = vertical();
    card.setPadding(dp(12), dp(18), dp(12), dp(18));

    LinearLayout row = new LinearLayout(this);
    row.setGravity(Gravity.CENTER_VERTICAL);

    ImageView avatar = new ImageView(this);
    avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
    avatar.setBackground(surface(theme.getSurface(), 100));
    avatar.setClipToOutline(true);

    row.addView(avatar,
        new LinearLayout.LayoutParams(dp(88), dp(88)));

    loadImage(channel.avatar, avatar);

    LinearLayout info = vertical();
    info.setPadding(dp(16), 0, 0, 0);

    TextView name = text(channel.title, 22, true);
    info.addView(name);

    if (!channel.username.isEmpty()) {
        TextView username = text(channel.username, 13, false);
        username.setTextColor(theme.getSecondary());
        info.addView(username);
    }

    String subscribers = channel.hiddenSubscribers
        ? "Подписчики скрыты"
        : compactCount(channel.subscribers) + " подписчиков";

    TextView count = text(subscribers, 13, false);
    count.setTextColor(theme.getSecondary());
    count.setPadding(0, dp(5), 0, 0);
    info.addView(count);

    TextView videos = text(
        compactCount(channel.videoCount) + " видео", 13, false);

    videos.setTextColor(theme.getSecondary());
    info.addView(videos);

    row.addView(info,
        new LinearLayout.LayoutParams(0, -2, 1));

    card.addView(row);

    row.setOnClickListener(v -> showChannel(channel));

    TextView button = action("Открыть канал",
        () -> showChannel(channel));

    button.setBackground(surface(theme.getSurface(), 24));

    LinearLayout.LayoutParams params =
        new LinearLayout.LayoutParams(-1, dp(44));

    params.topMargin = dp(16);

    card.addView(button, params);

    feed.addView(card);
    space(12);
}
private void renderSearch() {

    feed.removeAllViews();

    if (searchResults == null) return;

    for (YouTubeApi.Channel channel : searchResults.channels) {
        addChannel(channel);
    }

    if (searchResults.videos.isEmpty()
            && searchResults.channels.isEmpty()) {
        status("Ничего не найдено");
    }

    for (YouTubeApi.Video video : searchResults.videos) {
        addVideo(video);
    }

    nextPage = searchResults.nextPageToken;
    addMore();
}

    // PAGINATION

    private void addMore() {
        if (nextPage == null || nextPage.isEmpty()) return;

        TextView more = action("Загрузить ещё", () -> {});
        more.setBackground(surface(theme.getSurface(), 12));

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
                        if (!active(requestId)) return;

                        loading = false;
                        feed.removeView(more);

                        for (YouTubeApi.Video video : result.videos) {
                            addVideo(video);
                        }

                        YouTubeApi.Feed target = query.isEmpty()
                                ? popular : searchResults;

                        if (target != null) {
                            target.videos.addAll(result.videos);
                            target.nextPageToken = result.nextPageToken;
                        }

                        nextPage = result.nextPageToken;
                        addMore();
                    });

                } catch (Exception e) {
                    runOnUiThread(() -> {
                        if (!active(requestId)) return;

                        loading = false;
                        more.setText("Повторить загрузку");
                    });
                }
            });
        });
    }

    // SUBSCRIPTIONS AND PROFILE

    private void showSubscriptions() {
        currentTab = "subscriptions";
        currentQuery = "";

        beginScreen();

        feed.addView(text("Подписки", 28, true));
        space(24);

        status("Подписки появятся после подключения аккаунта YouTube.");

        TextView button = action(
                "Перейти на YouTube",
                () -> openWebsite(
                        "https://m.youtube.com/feed/subscriptions"));

        button.setBackground(surface(theme.getSurface(), 12));
        feed.addView(button);
    }

    private void showProfile() {
        currentTab = "profile";
        currentQuery = "";

        beginScreen();

        feed.addView(text("Вы", 28, true));
        space(24);

        LinearLayout profile = vertical();
        profile.setGravity(Gravity.CENTER);

        YouIcon avatar = new YouIcon("profile", true);

        profile.addView(avatar,
                new LinearLayout.LayoutParams(dp(64), dp(64)));

        TextView name = text("Гость", 22, true);
        name.setPadding(0, dp(12), 0, dp(12));

        profile.addView(name);
        feed.addView(profile);

        status("Аккаунт YouTube не подключён");

        TextView settings = action(
                "Настройки YouTube You",
                () -> startActivity(new Intent(
                        this, SettingsActivity.class)));

        settings.setBackground(surface(theme.getSurface(), 12));
        feed.addView(settings);

        space(12);

        TextView account = action(
                "Открыть аккаунт YouTube",
                () -> openWebsite(
                        "https://m.youtube.com/feed/you"));

        account.setBackground(surface(theme.getSurface(), 12));
        feed.addView(account);

        space(24);
        status("YouTube You • UI 2.0");
    }

    private void openWebsite(String url) {
        try {
            startActivity(new Intent(
                    Intent.ACTION_VIEW, Uri.parse(url)));

        } catch (Exception e) {
            Toast.makeText(this,
                    "Не удалось открыть ссылку",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // IMAGE CACHE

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
                            image.setAlpha(0f);

                            image.animate()
                                    .alpha(1f)
                                    .setDuration(220)
                                    .start();
                        }
                    });
                }

            } catch (Exception ignored) {
            }
        });
    }

    // FORMATTING

    private String formatViews(String value) {
        try {
            long count = Long.parseLong(value);

            if (count >= 1000000) {
                return String.format(
                        Locale.US,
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
            long seconds = java.time.Duration
                    .parse(value).getSeconds();

            long hours = seconds / 3600;
            long minutes = seconds % 3600 / 60;
            long remainder = seconds % 60;

            if (hours > 0) {
                return String.format(
                        Locale.US,
                        "%d:%02d:%02d",
                        hours, minutes, remainder);
            }

            return String.format(
                    Locale.US,
                    "%d:%02d",
                    minutes, remainder);

        } catch (Exception e) {
            return "";
        }
    }

    // ERROR HANDLING

    private void showError(int requestId, Exception e) {
        runOnUiThread(() -> {
            if (!active(requestId)) return;

            loading = false;
            feed.removeAllViews();

            status("Не удалось загрузить видео\n"
                    + e.getMessage());

            TextView retry = action(
                    "Повторить", this::refresh);

            retry.setBackground(surface(theme.getSurface(), 12));
            feed.addView(retry);
        });
    }

    private void refresh() {
        switch (currentTab) {
            case "search":
                loadSearch(currentQuery);
                break;

            case "shorts":
                shorts = null;
                showShorts();
                break;

            case "subscriptions":
                showSubscriptions();
                break;

            case "profile":
                showProfile();
                break;

            default:
                popular = null;
                shorts = null;
                showHome();
                break;
        }
    }

    // PLAYER

private void showChannel(YouTubeApi.Channel channel) {

    currentTab = "channel";
    beginScreen();

    int requestId = generation;

    feed.addView(action("← Назад", () -> {
        if (!currentQuery.isEmpty()) {
            loadSearch(currentQuery);
        } else {
            showHome();
        }
    }));

    if (!channel.banner.isEmpty()) {

        ImageView banner = new ImageView(this);
        banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
        banner.setBackground(surface(theme.getSurface(), 14));
        banner.setClipToOutline(true);

        feed.addView(banner,
            new LinearLayout.LayoutParams(-1, dp(120)));

        loadImage(channel.banner, banner);
        space(16);
    }

    ImageView avatar = new ImageView(this);
    avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
    avatar.setBackground(surface(theme.getSurface(), 100));
    avatar.setClipToOutline(true);

    LinearLayout.LayoutParams avatarParams =
        new LinearLayout.LayoutParams(dp(100), dp(100));

    avatarParams.gravity = Gravity.CENTER;

    feed.addView(avatar, avatarParams);
    loadImage(channel.avatar, avatar);

    space(12);

    TextView name = text(channel.title, 28, true);
    name.setGravity(Gravity.CENTER);
    feed.addView(name);

    TextView username = text(channel.username, 14, false);
    username.setGravity(Gravity.CENTER);
    username.setTextColor(theme.getSecondary());
    feed.addView(username);

    String subscribers = channel.hiddenSubscribers
        ? "Подписчики скрыты"
        : compactCount(channel.subscribers) + " подписчиков";

    status(subscribers + " • "
        + compactCount(channel.videoCount) + " видео");

    if (!channel.description.isEmpty()) {

        TextView description = text(
            channel.description, 14, false);

        description.setMaxLines(3);
        description.setTextColor(theme.getSecondary());

        feed.addView(description);

        description.setOnClickListener(v ->
            description.setMaxLines(
                description.getMaxLines() == 3 ? 100 : 3));
    }

    space(16);

    TextView subscribe = action("Подписаться", () ->
        openWebsite("https://www.youtube.com/channel/"
            + channel.id));

    subscribe.setBackground(surface(theme.getText(), 24));
    subscribe.setTextColor(theme.getBackground());

    feed.addView(subscribe);

    space(24);

    feed.addView(text("Видео", 23, true));

    space(12);

    ProgressBar progress = new ProgressBar(this);

    progress.setIndeterminateTintList(
        android.content.res.ColorStateList.valueOf(
            theme.getAccent()));

    LinearLayout.LayoutParams progressParams =
        new LinearLayout.LayoutParams(dp(36), dp(36));

    progressParams.gravity = Gravity.CENTER;

    feed.addView(progress, progressParams);

    network.execute(() -> {
        try {
            YouTubeApi.Feed result =
                api.channelVideos(channel.id, "");

            runOnUiThread(() -> {

                if (!active(requestId)) return;

                feed.removeView(progress);

                for (YouTubeApi.Video video : result.videos) {
                    addVideo(video);
                }

                if (result.videos.isEmpty()) {
                    status("Нет доступных видео");
                }
            });

        } catch (Exception e) {

            runOnUiThread(() -> {
                if (!active(requestId)) return;

                feed.removeView(progress);
                status("Не удалось загрузить видео канала");
            });
        }
    });
}


    private void openPlayer(String url) {
        Intent intent = new Intent(
                this, PlayerActivity.class);

        intent.putExtra("url", url);
        startActivity(intent);
    }

    // LIFECYCLE

    private boolean firstResume = true;

    @Override
    protected void onResume() {
        super.onResume();

        if (firstResume) {
            firstResume = false;
            return;
        }

        if (root == null) return;

        ThemeManager updated = new ThemeManager(this);

        boolean changed =
                updated.getBackground() != theme.getBackground()
                || updated.getAccent() != theme.getAccent()
                || updated.getText() != theme.getText()
                || updated.getSurface() != theme.getSurface();

        theme = updated;

        if (!changed) return;

        int position = scroll == null
                ? 0 : scroll.getScrollY();

        switch (currentTab) {
            case "shorts":
                showShorts();
                break;

            case "search":
                if (searchResults != null) {
                    beginScreen();
                    renderSearch();
                } else {
                    loadSearch(currentQuery);
                }
                break;

            case "subscriptions":
                showSubscriptions();
                break;

            case "profile":
                showProfile();
                break;

            default:
                showHome();
                break;
        }

        scroll.post(() -> scroll.scrollTo(0, position));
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
        generation++;

        network.shutdownNow();
        images.shutdownNow();

        cache.evictAll();

        super.onDestroy();
    }
}
