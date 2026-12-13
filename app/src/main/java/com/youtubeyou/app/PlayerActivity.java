package com.youtubeyou.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.net.Uri;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;

import androidx.media3.common.Player;
import androidx.media3.common.PlaybackException;
import androidx.media3.ui.PlayerView;

public class PlayerActivity extends Activity {

    private YouPlayer engine;
    private PlayerView playerView;
    private ThemeManager theme;

    private LinearLayout root;
    private LinearLayout details;
    private FrameLayout video;
    private FrameLayout overlay;

    private TextView title;
    private TextView time;
    private TextView status;
    private TextView gestureText;

    private IconButton play;
    private SeekBar seek;

    private boolean seeking = false;
    private boolean fullscreen = false;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final Runnable hideControls = () -> {
        if (!seeking && overlay != null) {
            overlay.setVisibility(View.GONE);
        }
    };

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            handler.postDelayed(this, 500);
        }
    };

@Override
public void onCreate(Bundle state) {
    super.onCreate(state);

    try {
        startPlayer();
    } catch (Throwable e) {
        showCrash(e);
    }
}

private void startPlayer() {
    theme = new ThemeManager(this);

        String url = getIntent()
                .getStringExtra("url");

        if (url == null) {
            finish();
            return;
        }

        Uri uri = Uri.parse(url);
        String id = uri.getQueryParameter("v");

        if (id == null
                && uri.getPathSegments().size() == 2
                && "shorts".equals(
                uri.getPathSegments().get(0))) {

            id = uri.getPathSegments().get(1);
        }

        if (id == null
                || !id.matches("[A-Za-z0-9_-]{11}")) {
            finish();
            return;
        }

        engine = new YouPlayer(this);

        buildInterface();

        engine.getPlayer().addListener(
                new Player.Listener() {

            @Override
            public void onIsPlayingChanged(
                    boolean playing) {

                play.invalidate();

                if (playing) {
                    scheduleHide();
                } else {
                    showControls();
                }
            }

            @Override
            public void onPlaybackStateChanged(
                    int state) {

                if (state == Player.STATE_BUFFERING) {
                    status.setText("Загрузка…");
                } else if (state == Player.STATE_READY) {
                    status.setText("");
                } else if (state == Player.STATE_ENDED) {
                    showControls();
                }
            }

            @Override
            public void onPlayerError(
                    PlaybackException error) {

                status.setText(
                        error.getErrorCodeName());

                showControls();
            }
        });

        engine.load(id, new YouPlayer.Listener() {

            @Override
            public void onReady(String name) {
                title.setText(name);
            }

            @Override
            public void onError(String message) {
                status.setText(message);
                showControls();
            }
        });

        handler.post(ticker);
    }

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics()
                        .density + 0.5f);
    }

    private TextView text(String value, int size) {

        TextView t = new TextView(this);

        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(theme.getText());

        t.setTypeface(Typeface.create(
                "sans-serif", Typeface.NORMAL));

        return t;
    }

    private GradientDrawable glass() {

        GradientDrawable bg =
                new GradientDrawable();

        bg.setColor(0x44333333);
        bg.setCornerRadius(dp(40));
        bg.setStroke(dp(1), 0x55FFFFFF);

        return bg;
    }

    private void buildInterface() {

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.getBackground());

        getWindow().setStatusBarColor(
                theme.getBackground());

        getWindow().setNavigationBarColor(
                theme.getBackground());

        setContentView(root);

        video = new FrameLayout(this);
        video.setBackgroundColor(Color.BLACK);

        int width = getResources()
                .getDisplayMetrics().widthPixels;

        root.addView(video,
                new LinearLayout.LayoutParams(
                        -1, width * 9 / 16));

        playerView = new PlayerView(this);
        playerView.setUseController(false);
        playerView.setPlayer(engine.getPlayer());

        video.addView(playerView,
                new FrameLayout.LayoutParams(-1, -1));

        View touchLayer = new View(this);

        video.addView(touchLayer,
                new FrameLayout.LayoutParams(-1, -1));

        GestureDetector detector =
                new GestureDetector(this,
                new GestureDetector
                        .SimpleOnGestureListener() {

            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(
                    MotionEvent e) {

                if (overlay.getVisibility()
                        == View.VISIBLE) {

                    overlay.setVisibility(View.GONE);

                } else {
                    showControls();
                }

                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {

                float x = e.getX();
                float w = video.getWidth();

                if (x < w * 0.4f) {

                    engine.rewind();
                    showGesture("−10 сек", false);

                } else if (x > w * 0.6f) {

                    engine.forward();
                    showGesture("+10 сек", true);

                } else {
                    engine.toggle();
                }

                return true;
            }
        });

        touchLayer.setOnTouchListener(
                (v, event) ->
                        detector.onTouchEvent(event));

        overlay = new FrameLayout(this);

        overlay.setBackgroundColor(0x33000000);

        video.addView(overlay,
                new FrameLayout.LayoutParams(-1, -1));

        overlay.setOnTouchListener(
                (v, event) ->
                        detector.onTouchEvent(event));

        IconButton back = new IconButton("back");

        back.setOnClickListener(v -> {
            if (fullscreen) toggleFullscreen();
            else finish();
        });

        place(back, 40,
                Gravity.TOP | Gravity.LEFT,
                8, 8, 0, 0);

        IconButton settings =
                new IconButton("settings");

        settings.setOnClickListener(
                v -> showSettings());

        place(settings, 40,
                Gravity.TOP | Gravity.RIGHT,
                0, 8, 8, 0);

        IconButton volume =
                new IconButton("volume");

        volume.setOnClickListener(v -> {

            float current =
                    engine.getPlayer().getVolume();

            engine.getPlayer().setVolume(
                    current > 0 ? 0f : 1f);

            volume.invalidate();
            scheduleHide();
        });

        place(volume, 40,
                Gravity.TOP | Gravity.RIGHT,
                0, 8, 56, 0);

        play = new IconButton("play");

        play.setOnClickListener(v -> {
            engine.toggle();
            scheduleHide();
        });

        place(play, 58, Gravity.CENTER,
                0, 0, 0, 0);

        LinearLayout bottom =
                new LinearLayout(this);

        bottom.setOrientation(
                LinearLayout.VERTICAL);

        bottom.setPadding(
                dp(10), 0, dp(10), 0);

        FrameLayout.LayoutParams bottomParams =
                new FrameLayout.LayoutParams(
                        -1, -2, Gravity.BOTTOM);

        overlay.addView(bottom, bottomParams);

        LinearLayout infoRow =
                new LinearLayout(this);

        infoRow.setGravity(Gravity.CENTER_VERTICAL);

        time = text("0:00 / 0:00", 12);
        time.setTextColor(Color.WHITE);

        infoRow.addView(time,
                new LinearLayout.LayoutParams(
                        0, -2, 1));

        IconButton full =
                new IconButton("fullscreen");

        full.setOnClickListener(
                v -> toggleFullscreen());

        infoRow.addView(full,
                new LinearLayout.LayoutParams(
                        dp(36), dp(36)));

        bottom.addView(infoRow);

        seek = new SeekBar(this);
        seek.setMax(1000);

        seek.setProgressTintList(
                ColorStateList.valueOf(
                        theme.getAccent()));

        seek.setThumbTintList(
                ColorStateList.valueOf(
                        theme.getAccent()));

        bottom.addView(seek,
                new LinearLayout.LayoutParams(
                        -1, dp(30)));

        seek.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

            @Override
            public void onStartTrackingTouch(
                    SeekBar bar) {

                seeking = true;
                handler.removeCallbacks(hideControls);
            }

            @Override
            public void onProgressChanged(
                    SeekBar bar, int value,
                    boolean fromUser) {

                if (!fromUser) return;

                long duration =
                        engine.getPlayer().getDuration();

                if (duration > 0) {

                    time.setText(
                            format(duration * value / 1000)
                            + " / " + format(duration));
                }
            }

            @Override
            public void onStopTrackingTouch(
                    SeekBar bar) {

                long duration =
                        engine.getPlayer().getDuration();

                if (duration > 0) {

                    engine.seek(duration
                            * bar.getProgress() / 1000);
                }

                seeking = false;
                scheduleHide();
            }
        });

        gestureText = text("", 20);

        gestureText.setTextColor(Color.WHITE);
        gestureText.setGravity(Gravity.CENTER);
        gestureText.setBackground(glass());
        gestureText.setVisibility(View.GONE);

        video.addView(gestureText,
                new FrameLayout.LayoutParams(
                        dp(100), dp(70)));

        status = text("Подключение…", 12);
        status.setTextColor(Color.WHITE);
        status.setGravity(Gravity.CENTER);

        FrameLayout.LayoutParams sp =
                new FrameLayout.LayoutParams(
                        -1, -2,
                        Gravity.TOP | Gravity.CENTER_HORIZONTAL);

        sp.topMargin = dp(52);

        overlay.addView(status, sp);

        ScrollView scroll = new ScrollView(this);

        details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);

        details.setPadding(
                dp(16), dp(14), dp(16), dp(24));

        title = text("Загрузка видео…", 22);

        title.setTypeface(Typeface.create(
                "sans-serif-medium", Typeface.NORMAL));

        details.addView(title);

        TextView comments = text("Комментарии", 20);

        comments.setPadding(
                0, dp(24), 0, dp(12));

        details.addView(comments);

        TextView placeholder = text(
                "Комментарии пока не подключены", 14);

        placeholder.setTextColor(
                theme.getSecondary());

        details.addView(placeholder);

        scroll.addView(details);

        root.addView(scroll,
                new LinearLayout.LayoutParams(
                        -1, 0, 1));
    }

    private void place(View view, int size,
                       int gravity, int l, int t,
                       int r, int b) {

        FrameLayout.LayoutParams p =
                new FrameLayout.LayoutParams(
                        dp(size), dp(size), gravity);

        p.setMargins(dp(l), dp(t), dp(r), dp(b));

        overlay.addView(view, p);
    }

    private void showControls() {

        overlay.setVisibility(View.VISIBLE);
        scheduleHide();
    }

    private void scheduleHide() {

        handler.removeCallbacks(hideControls);

        if (engine.getPlayer().isPlaying()) {

            handler.postDelayed(
                    hideControls, 3000);
        }
    }

    private void showGesture(
            String value, boolean right) {

        FrameLayout.LayoutParams p =
                new FrameLayout.LayoutParams(
                        dp(100), dp(70),
                        Gravity.CENTER_VERTICAL |
                        (right ? Gravity.RIGHT
                                : Gravity.LEFT));

        p.setMargins(dp(12), 0, dp(12), 0);

        gestureText.setLayoutParams(p);
        gestureText.setText(value);

        gestureText.animate().cancel();
        gestureText.setAlpha(1f);
        gestureText.setVisibility(View.VISIBLE);

        gestureText.animate()
                .alpha(0f)
                .setStartDelay(350)
                .setDuration(250)
                .withEndAction(() ->
                        gestureText.setVisibility(View.GONE))
                .start();
    }

    private void updateProgress() {

        if (engine == null
                || seek == null || seeking) return;

        long duration =
                engine.getPlayer().getDuration();

        long position =
                engine.getPlayer().getCurrentPosition();

        if (duration > 0) {

            seek.setProgress((int)
                    (position * 1000 / duration));

            time.setText(format(position)
                    + " / " + format(duration));
        }
    }

    private String format(long millis) {

        long seconds = Math.max(0, millis / 1000);

        return String.format(
                java.util.Locale.US,
                "%d:%02d",
                seconds / 60,
                seconds % 60);
    }

    private void showSettings() {

        handler.removeCallbacks(hideControls);

        String[] speeds = {
                "0.5x", "0.75x", "1x",
                "1.25x", "1.5x", "2x"
        };

        float[] values = {
                0.5f, 0.75f, 1f,
                1.25f, 1.5f, 2f
        };

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle("Скорость воспроизведения")
                        .setItems(speeds, (d, i) ->
                                engine.speed(values[i]))
                        .create();

        dialog.setOnDismissListener(
                d -> scheduleHide());

        dialog.show();
    }

    private void toggleFullscreen() {

        fullscreen = !fullscreen;

        View scroll = root.getChildAt(1);

        if (fullscreen) {

            scroll.setVisibility(View.GONE);

            video.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            -1, -1));

            getWindow().getDecorView()
                    .setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        } else {

            scroll.setVisibility(View.VISIBLE);

            int width = getResources()
                    .getDisplayMetrics().widthPixels;

            video.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            -1, width * 9 / 16));

            getWindow().getDecorView()
                    .setSystemUiVisibility(0);
        }

        showControls();
    }

    private class IconButton extends View {

        private final String type;

        private final Paint paint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        IconButton(String type) {

            super(PlayerActivity.this);

            this.type = type;

            setBackground(glass());
            setClickable(true);
            setFocusable(true);
            setContentDescription(type);
        }

        @Override
        protected void onDraw(Canvas c) {

            super.onDraw(c);

            c.save();

            float size = Math.min(
                    getWidth(), getHeight()) * 0.55f;

            c.translate(
                    (getWidth() - size) / 2,
                    (getHeight() - size) / 2);

            c.scale(size / 24f, size / 24f);

            paint.setColor(Color.WHITE);
            paint.setStrokeWidth(1.8f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStyle(Paint.Style.STROKE);

            switch (type) {

                case "play":

                    paint.setStyle(Paint.Style.FILL);

                    if (engine.getPlayer().isPlaying()) {

                        c.drawRoundRect(
                                6, 4, 10, 20,
                                1, 1, paint);

                        c.drawRoundRect(
                                14, 4, 18, 20,
                                1, 1, paint);

                    } else {

                        Path p = new Path();

                        p.moveTo(7, 3);
                        p.lineTo(21, 12);
                        p.lineTo(7, 21);
                        p.close();

                        c.drawPath(p, paint);
                    }

                    break;

                case "back":

                    c.drawLine(15, 5, 8, 12, paint);
                    c.drawLine(8, 12, 15, 19, paint);

                    break;

                case "settings":

                    c.drawCircle(12, 12, 7, paint);
                    c.drawCircle(12, 12, 3, paint);

                    for (int i = 0; i < 8; i++) {

                        c.save();
                        c.rotate(i * 45, 12, 12);
                        c.drawLine(12, 2, 12, 5, paint);
                        c.restore();
                    }

                    break;

                case "volume":

                    Path speaker = new Path();

                    speaker.moveTo(3, 9);
                    speaker.lineTo(7, 9);
                    speaker.lineTo(12, 5);
                    speaker.lineTo(12, 19);
                    speaker.lineTo(7, 15);
                    speaker.lineTo(3, 15);
                    speaker.close();

                    c.drawPath(speaker, paint);

                    if (engine.getPlayer().getVolume() > 0) {

                        c.drawArc(9, 6, 21, 18,
                                -55, 110, false, paint);

                    } else {

                        c.drawLine(16, 9, 21, 15, paint);
                        c.drawLine(21, 9, 16, 15, paint);
                    }

                    break;

                case "fullscreen":

                    c.drawLine(3, 9, 3, 3, paint);
                    c.drawLine(3, 3, 9, 3, paint);

                                        c.drawLine(15, 3, 21, 3, paint);
                    c.drawLine(21, 3, 21, 9, paint);

                    c.drawLine(3, 15, 3, 21, paint);
                    c.drawLine(3, 21, 9, 21, paint);

                    c.drawLine(15, 21, 21, 21, paint);
                    c.drawLine(21, 21, 21, 15, paint);

                    break;
            }

            c.restore();
        }
    }

    @Override
    public void onBackPressed() {

        if (fullscreen) {
            toggleFullscreen();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {

        super.onPause();

        if (engine != null) engine.pause();
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        if (playerView != null) {
            playerView.setPlayer(null);
        }

        if (engine != null) engine.release();

        super.onDestroy();
    }
private void showCrash(Throwable e) {

    handler.removeCallbacksAndMessages(null);

    String report =
        android.util.Log.getStackTraceString(e);

    android.util.Log.e("YouDebug",
        "Player crash", e);

    android.widget.LinearLayout debug =
        new android.widget.LinearLayout(this);

    debug.setOrientation(
        android.widget.LinearLayout.VERTICAL);

    debug.setBackgroundColor(0xFF101010);
    debug.setPadding(32, 48, 32, 32);

    android.widget.TextView heading =
        new android.widget.TextView(this);

    heading.setText("You Debug");
    heading.setTextSize(30);
    heading.setTextColor(0xFFFFFFFF);

    debug.addView(heading);

    android.widget.TextView subtitle =
        new android.widget.TextView(this);

    subtitle.setText("Ошибка запуска You Player");
    subtitle.setTextSize(16);
    subtitle.setTextColor(0xFFFF6666);

    debug.addView(subtitle);

    android.widget.ScrollView scroll =
        new android.widget.ScrollView(this);

    android.widget.TextView details =
        new android.widget.TextView(this);

    details.setText(report);
    details.setTextSize(12);
    details.setTextColor(0xFFDDDDDD);
    details.setTextIsSelectable(true);

    details.setTypeface(
        android.graphics.Typeface.MONOSPACE);

    scroll.addView(details);

    debug.addView(scroll,
        new android.widget.LinearLayout.LayoutParams(
            -1, 0, 1f));

    android.widget.Button copy =
        new android.widget.Button(this);

    copy.setText("Скопировать ошибку");

    copy.setOnClickListener(v -> {
        android.content.ClipboardManager clipboard =
            (android.content.ClipboardManager)
            getSystemService(CLIPBOARD_SERVICE);

        clipboard.setPrimaryClip(
            android.content.ClipData.newPlainText(
                "You Debug", report));
    });

    debug.addView(copy);

    android.widget.Button back =
        new android.widget.Button(this);

    back.setText("Вернуться назад");
    back.setOnClickListener(v -> finish());

    debug.addView(back);

    setContentView(debug);
}private void showCrash(Throwable e) {
    handler.removeCallbacksAndMessages(null);

    String error =
        android.util.Log.getStackTraceString(e);

    android.widget.TextView text =
        new android.widget.TextView(this);

    text.setText("You Debug\n\n" + error);
    text.setTextColor(0xFFFFFFFF);
    text.setBackgroundColor(0xFF101010);
    text.setTextSize(13);
    text.setPadding(24, 40, 24, 24);
    text.setTextIsSelectable(true);

    android.widget.ScrollView scroll =
        new android.widget.ScrollView(this);

    scroll.addView(text);
    setContentView(scroll);
}}
