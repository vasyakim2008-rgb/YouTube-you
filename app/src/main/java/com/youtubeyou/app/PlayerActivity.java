package com.youtubeyou.app;

import android.app.*;
import android.os.*;
import android.net.Uri;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.content.pm.ActivityInfo;
import android.view.*;
import android.widget.*;

import androidx.media3.common.Player;
import androidx.media3.common.PlaybackException;
import androidx.media3.ui.PlayerView;

public class PlayerActivity extends Activity {

    private YouPlayer engine;
    private ThemeManager theme;
    private PlayerView playerView;

    private LinearLayout root;
    private FrameLayout video, overlay;
    private ScrollView details;

    private TextView title, status, time, gesture;
    private ProgressBar bufferSpinner;
    private SeekBar seek;
    private IconButton play;

    private boolean shorts;
    private boolean fullscreen;
    private boolean seeking;
    private boolean loaded;
    private boolean buffering;
    private boolean failed;
    private boolean destroyed;

    private final Handler handler =
        new Handler(Looper.getMainLooper());

    private final Runnable hide = () -> {

        if (!seeking && overlay != null &&
            !buffering && !failed &&
            engine != null &&
            engine.getPlayer().isPlaying()) {

            overlay.animate().alpha(0f)
                .setDuration(220)
                .withEndAction(() -> {
                    if (!buffering && !seeking &&
                        engine.getPlayer().isPlaying()) {
                        overlay.setVisibility(View.GONE);
                    }
                })
                .start();
        }
    };

    private final Runnable ticker = new Runnable() {

        @Override
        public void run() {

            if (destroyed) return;

            updateProgress();

            handler.postDelayed(this, 250);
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

        shorts = uri.getPathSegments().size() >= 2
            && "shorts".equals(
                uri.getPathSegments().get(0));

        shorts = shorts ||
            getIntent().getBooleanExtra(
                "shorts", false);

        String id = uri.getQueryParameter("v");

        if (id == null &&
            uri.getPathSegments().size() >= 2) {

            id = uri.getPathSegments().get(1);
        }

        if (id == null &&
            "youtu.be".equals(uri.getHost()) &&
            !uri.getPathSegments().isEmpty()) {

            id = uri.getPathSegments().get(0);
        }

        if (id == null ||
            !id.matches("[A-Za-z0-9_-]{11}")) {

            finish();
            return;
        }

        if (shorts) {
            setRequestedOrientation(
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }

        engine = new YouPlayer(this);

        buildInterface();

        setBuffering(true, "Подключение…");

        engine.getPlayer().addListener(
            new Player.Listener() {

            @Override
            public void onIsPlayingChanged(
                boolean playing) {

                if (destroyed) return;

                updatePlayIcon();

                if (playing) {
                    scheduleHide();
                } else {
                    showControls();
                }
            }

            @Override
            public void onPlayWhenReadyChanged(
                boolean ready, int reason) {

                if (!destroyed) {
                    updatePlayIcon();
                }
            }

            @Override
            public void onPlaybackStateChanged(
                int state) {

                if (destroyed) return;

                switch (state) {

                    case Player.STATE_BUFFERING:

                        setBuffering(true,
                            loaded
                                ? "Буферизация…"
                                : "Загрузка видео…");

                        break;

                    case Player.STATE_READY:

                        loaded = true;
                        failed = false;

                        setBuffering(false, "");

                        updateProgress();
                        scheduleHide();

                        break;

                    case Player.STATE_ENDED:

                        setBuffering(false, "");

                        updatePlayIcon();
                        showControls();

                        break;
                }
            }

            @Override
            public void onPlayerError(
                PlaybackException e) {

                if (destroyed) return;

                failed = true;

                setBuffering(false,
                    "Ошибка воспроизведения\n"
                    + e.getErrorCodeName());

                showControls();
            }
        });

        engine.load(id, new YouPlayer.Listener() {

            @Override
            public void onReady(String name) {

                if (destroyed) return;

                title.setText(name);

                setBuffering(true,
                    "Подготовка видео…");
            }

            @Override
            public void onError(String message) {

                if (destroyed) return;

                failed = true;

                setBuffering(false, message);

                showControls();
            }
        });

        handler.post(ticker);

        handler.postDelayed(() -> {

            if (!destroyed &&
                !loaded &&
                buffering &&
                !failed) {

                status.setText(
                    "Видео долго загружается…");

                showControls();
            }

        }, 30000);
    }

    private void updatePlayIcon() {

        if (engine == null || play == null)
            return;

        Player player = engine.getPlayer();

        boolean playing =
            player.getPlayWhenReady() &&
            player.getPlaybackState()
                != Player.STATE_ENDED;

        play.animation.animate(playing, play);

        play.setContentDescription(
            playing ? "Пауза" : "Воспроизвести");
    }

    private void setBuffering(
        boolean active, String message) {

        buffering = active;

        if (bufferSpinner != null) {

            bufferSpinner.setVisibility(
                active ? View.VISIBLE : View.GONE);
        }

        if (play != null) {

            play.setVisibility(
                active ? View.INVISIBLE : View.VISIBLE);
        }

        if (status != null) {
            status.setText(message);
        }

        if (active) {

            handler.removeCallbacks(hide);
            showControls();

        } else {

            updatePlayIcon();
            scheduleHide();
        }
    }

    private int dp(float n) {

        return (int)(n * getResources()
            .getDisplayMetrics().density + 0.5f);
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

    private GradientDrawable buttonBackground() {

        GradientDrawable bg =
            new GradientDrawable();

        bg.setColor(0x66000000);
        bg.setCornerRadius(dp(40));

        return bg;
    }

    private void buildInterface() {

        root = new LinearLayout(this);

        root.setOrientation(
            LinearLayout.VERTICAL);

        root.setBackgroundColor(
            theme.getBackground());

        getWindow().setStatusBarColor(
            theme.getBackground());

        getWindow().setNavigationBarColor(
            theme.getBackground());

        setContentView(root);

        video = new FrameLayout(this);

        video.setBackgroundColor(Color.BLACK);

        int width = getResources()
            .getDisplayMetrics().widthPixels;

        root.addView(video, shorts

            ? new LinearLayout.LayoutParams(
                -1, 0, 1)

            : new LinearLayout.LayoutParams(
                -1, width * 9 / 16));

        playerView = new PlayerView(this);

        playerView.setUseController(false);

        playerView.setPlayer(
            engine.getPlayer());

        playerView.setKeepContentOnPlayerReset(
            true);

        video.addView(playerView,
            new FrameLayout.LayoutParams(-1, -1));

        View touch = new View(this);

        video.addView(touch,
            new FrameLayout.LayoutParams(-1, -1));

        GestureDetector detector =
            new GestureDetector(this,

            new GestureDetector
                .SimpleOnGestureListener() {

                @Override
                public boolean onDown(
                    MotionEvent e) {

                    return true;
                }

                @Override
                public boolean onSingleTapConfirmed(
                    MotionEvent e) {

                    if (overlay.getVisibility()
                        == View.VISIBLE &&
                        !buffering && !failed &&
                        engine.getPlayer().isPlaying()) {

                        handler.removeCallbacks(hide);
                        hide.run();

                    } else {

                        showControls();
                    }

                    return true;
                }

                @Override
                public boolean onDoubleTap(
                    MotionEvent e) {

                    float x = e.getX();
                    float w = video.getWidth();

                    if (x < w * 0.4f) {

                        engine.rewind();

                        showGesture(
                            "−10 сек", false);

                    } else if (x > w * 0.6f) {

                        engine.forward();

                        showGesture(
                            "+10 сек", true);

                    } else {

                        togglePlayback();
                    }

                    return true;
                }
            });

        touch.setOnTouchListener(
            (v, e) -> detector.onTouchEvent(e));

        overlay = new FrameLayout(this);

        overlay.setBackgroundColor(
            0x22000000);

        video.addView(overlay,
            new FrameLayout.LayoutParams(-1, -1));

        overlay.setOnTouchListener(
            (v, e) -> detector.onTouchEvent(e));

        IconButton back =
            new IconButton("back");

        back.setOnClickListener(v -> {

            if (fullscreen && !shorts)
                toggleFullscreen();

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

            float n = engine.getPlayer()
                .getVolume();

            engine.getPlayer().setVolume(
                n > 0 ? 0f : 1f);

            volume.invalidate();

            scheduleHide();
        });

        place(volume, 40,
            Gravity.TOP | Gravity.RIGHT,
            0, 8, 56, 0);

        play = new IconButton("play");

        play.setOnClickListener(v -> {

            play.animate().cancel();

            play.animate()
                .scaleX(0.88f)
                .scaleY(0.88f)
                .setDuration(90)
                .withEndAction(() ->
                    play.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(150)
                        .start())
                .start();

            togglePlayback();

            scheduleHide();
        });

        place(play, 62,
            Gravity.CENTER,
            0, 0, 0, 0);

        // YOU BUFFER 2.0

        bufferSpinner = new ProgressBar(this);

        bufferSpinner.setIndeterminate(true);

        bufferSpinner.setIndeterminateTintList(
            ColorStateList.valueOf(
                theme.getAccent()));

        bufferSpinner.setVisibility(View.GONE);

        place(bufferSpinner, 48,
            Gravity.CENTER,
            0, 0, 0, 0);

        LinearLayout bottom =
            new LinearLayout(this);

        bottom.setOrientation(
            LinearLayout.VERTICAL);

        bottom.setPadding(
            dp(10), 0, dp(10), 0);

        overlay.addView(bottom,
            new FrameLayout.LayoutParams(
                -1, -2, Gravity.BOTTOM));

        LinearLayout info =
            new LinearLayout(this);

        info.setGravity(
            Gravity.CENTER_VERTICAL);

        time = text("0:00 / 0:00", 12);

        time.setTextColor(Color.WHITE);

        info.addView(time,
            new LinearLayout.LayoutParams(
                0, -2, 1));

        if (!shorts) {

            IconButton full =
                new IconButton("fullscreen");

            full.setOnClickListener(
                v -> toggleFullscreen());

            info.addView(full,
                new LinearLayout.LayoutParams(
                    dp(36), dp(36)));
        }

        bottom.addView(info);

        seek = new SeekBar(this);

        seek.setMax(1000);

        seek.setProgressTintList(
            ColorStateList.valueOf(
                theme.getAccent()));

        seek.setThumbTintList(
            ColorStateList.valueOf(
                theme.getAccent()));

        // Загруженная часть видео

        seek.setSecondaryProgressTintList(
            ColorStateList.valueOf(
                0xFF909090));

        seek.setProgressBackgroundTintList(
            ColorStateList.valueOf(
                0xFF404040));

        bottom.addView(seek,
            new LinearLayout.LayoutParams(
                -1, dp(30)));

        seek.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {

            @Override
            public void onStartTrackingTouch(
                SeekBar bar) {

                seeking = true;

                handler.removeCallbacks(hide);
            }

            @Override
            public void onProgressChanged(
                SeekBar bar,
                int value,
                boolean user) {

                long duration = engine.getPlayer()
                    .getDuration();

                if (user && duration > 0) {

                    time.setText(
                        format(duration * value / 1000)
                        + " / " + format(duration));
                }
            }

            @Override
            public void onStopTrackingTouch(
                SeekBar bar) {

                long duration = engine.getPlayer()
                    .getDuration();

                if (duration > 0) {

                    engine.seek(duration *
                        bar.getProgress() / 1000);
                }

                seeking = false;

                scheduleHide();
            }
        });

        status = text("Подключение…", 13);

        status.setTextColor(Color.WHITE);

        status.setGravity(Gravity.CENTER);

        status.setPadding(
            dp(45), 0, dp(45), 0);

        FrameLayout.LayoutParams sp =
            new FrameLayout.LayoutParams(
                -1, -2, Gravity.TOP);

        sp.topMargin = dp(52);

        overlay.addView(status, sp);

        gesture = text("", 20);

        gesture.setTextColor(Color.WHITE);

        gesture.setGravity(Gravity.CENTER);

        gesture.setBackground(
            buttonBackground());

        gesture.setVisibility(View.GONE);

        video.addView(gesture,
            new FrameLayout.LayoutParams(
                dp(100), dp(70)));

        details = new ScrollView(this);

        LinearLayout content =
            new LinearLayout(this);

        content.setOrientation(
            LinearLayout.VERTICAL);

        content.setPadding(
            dp(16), dp(14), dp(16), dp(24));

        title = text("Загрузка видео…", 21);

        title.setTypeface(Typeface.create(
            "sans-serif-medium",
            Typeface.NORMAL));

        content.addView(title);

        TextView comments =
            text("Комментарии", 20);

        comments.setPadding(
            0, dp(24), 0, dp(12));

        content.addView(comments);

        TextView placeholder = text(
            "Комментарии пока не подключены",
            14);

        placeholder.setTextColor(
            theme.getSecondary());

        content.addView(placeholder);

        details.addView(content);

        root.addView(details,
            new LinearLayout.LayoutParams(
                -1, 0, 1));

        if (shorts) {

            details.setVisibility(View.GONE);

            title = text(
                "Загрузка Shorts…", 18);

            title.setTextColor(Color.WHITE);

            title.setPadding(
                dp(16), dp(8), dp(16), dp(8));

            FrameLayout.LayoutParams tp =
                new FrameLayout.LayoutParams(
                    -1, -2, Gravity.BOTTOM);

            tp.bottomMargin = dp(80);

            overlay.addView(title, tp);

            engine.getPlayer().setRepeatMode(
                Player.REPEAT_MODE_ONE);
        }
    }

    private void togglePlayback() {

        if (engine == null || failed)
            return;

        Player player = engine.getPlayer();

        if (player.getPlaybackState()
            == Player.STATE_ENDED) {

            engine.seek(0);
            engine.play();

        } else {

            engine.toggle();
        }
    }

    private void place(
        View v, int size, int gravity,
        int l, int t, int r, int b) {

        FrameLayout.LayoutParams p =
            new FrameLayout.LayoutParams(
                dp(size), dp(size), gravity);

        p.setMargins(
            dp(l), dp(t), dp(r), dp(b));

        overlay.addView(v, p);
    }

    private void showControls() {

        if (overlay == null || destroyed)
            return;

        overlay.animate().cancel();

        overlay.setVisibility(View.VISIBLE);

        overlay.animate()
            .alpha(1f)
            .setDuration(180)
            .start();

        scheduleHide();
    }

    private void scheduleHide() {

        handler.removeCallbacks(hide);

        if (!destroyed &&
            !buffering &&
            !seeking &&
            !failed &&
            engine != null &&
            engine.getPlayer().isPlaying()) {

            handler.postDelayed(hide, 3000);
        }
    }

    private void showGesture(
        String value, boolean right) {

        FrameLayout.LayoutParams p =
            new FrameLayout.LayoutParams(
                dp(100), dp(70),

                Gravity.CENTER_VERTICAL |
                (right
                    ? Gravity.RIGHT
                    : Gravity.LEFT));

        p.setMargins(
            dp(12), 0, dp(12), 0);

        gesture.setLayoutParams(p);

        gesture.setText(value);

        gesture.animate().cancel();

        gesture.setAlpha(1f);

        gesture.setVisibility(View.VISIBLE);

        gesture.animate()
            .alpha(0f)
            .setStartDelay(350)
                        .setDuration(250)
            .withEndAction(() ->
                gesture.setVisibility(View.GONE))
            .start();
    }

    // YOU BUFFER PROGRESS

    private void updateProgress() {

        if (engine == null ||
            seek == null ||
            destroyed) return;

        Player player = engine.getPlayer();

        long duration = player.getDuration();

        long position =
            player.getCurrentPosition();

        long buffered =
            player.getBufferedPosition();

        if (duration > 0) {

            int progress = (int)Math.max(
                0, Math.min(1000,
                    position * 1000.0 / duration));

            int bufferProgress = (int)Math.max(
                0, Math.min(1000,
                    buffered * 1000.0 / duration));

            seek.setSecondaryProgress(
                bufferProgress);

            if (!seeking) {

                seek.setProgress(progress);

                time.setText(
                    format(position)
                    + " / "
                    + format(duration));
            }

        } else {

            seek.setSecondaryProgress(0);

            if (!seeking) {
                seek.setProgress(0);
            }
        }
    }

    private String format(long ms) {

        long seconds =
            Math.max(0, ms / 1000);

        long hours = seconds / 3600;

        long minutes =
            (seconds % 3600) / 60;

        long remainder = seconds % 60;

        if (hours > 0) {

            return String.format(
                java.util.Locale.US,
                "%d:%02d:%02d",
                hours, minutes, remainder);
        }

        return String.format(
            java.util.Locale.US,
            "%d:%02d",
            minutes, remainder);
    }

    private void showSettings() {

        handler.removeCallbacks(hide);

        String[] labels = {
            "0.5x", "0.75x", "1x",
            "1.25x", "1.5x", "2x"
        };

        float[] values = {
            0.5f, 0.75f, 1f,
            1.25f, 1.5f, 2f
        };

        AlertDialog dialog =
            new AlertDialog.Builder(this)

            .setTitle(
                "Скорость воспроизведения")

            .setItems(labels,
                (d, i) -> engine.speed(values[i]))

            .create();

        dialog.setOnDismissListener(
            d -> scheduleHide());

        dialog.show();
    }

    private void toggleFullscreen() {

        if (shorts) return;

        fullscreen = !fullscreen;

        if (fullscreen) {

            details.setVisibility(View.GONE);

            video.setLayoutParams(
                new LinearLayout.LayoutParams(
                    -1, -1));

            getWindow().getDecorView()
                .setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN |
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        } else {

            details.setVisibility(View.VISIBLE);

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

        private final PlayPauseAnimator animation =
            new PlayPauseAnimator();

        IconButton(String type) {

            super(PlayerActivity.this);

            this.type = type;

            setBackground(
                buttonBackground());

            setClickable(true);
            setFocusable(true);
            setContentDescription(type);
        }

        @Override
        protected void onDraw(Canvas c) {

            super.onDraw(c);

            float size = Math.min(
                getWidth(),
                getHeight()) * 0.55f;

            if ("play".equals(type)) {

                animation.draw(c,
                    getWidth() / 2f,
                    getHeight() / 2f,
                    size,
                    Color.WHITE);

                return;
            }

            c.save();

            c.translate(
                (getWidth() - size) / 2,
                (getHeight() - size) / 2);

            c.scale(
                size / 24f,
                size / 24f);

            paint.setColor(Color.WHITE);

            paint.setStrokeWidth(1.8f);

            paint.setStrokeCap(
                Paint.Cap.ROUND);

            paint.setStrokeJoin(
                Paint.Join.ROUND);

            paint.setStyle(
                Paint.Style.STROKE);

            switch (type) {

                case "back":

                    c.drawLine(
                        15, 5, 8, 12, paint);

                    c.drawLine(
                        8, 12, 15, 19, paint);

                    break;

                case "settings":

                    c.drawCircle(
                        12, 12, 7, paint);

                    c.drawCircle(
                        12, 12, 3, paint);

                    for (int i = 0; i < 8; i++) {

                        c.save();

                        c.rotate(
                            i * 45, 12, 12);

                        c.drawLine(
                            12, 2, 12, 5, paint);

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

                    if (engine.getPlayer()
                        .getVolume() > 0) {

                        c.drawArc(
                            9, 6, 21, 18,
                            -55, 110, false, paint);

                    } else {

                        c.drawLine(
                            16, 9, 21, 15, paint);

                        c.drawLine(
                            21, 9, 16, 15, paint);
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

        if (fullscreen)
            toggleFullscreen();

        else super.onBackPressed();
    }

    @Override
    protected void onPause() {

        super.onPause();

        if (engine != null)
            engine.pause();
    }

    @Override
    protected void onDestroy() {

        destroyed = true;

        handler.removeCallbacksAndMessages(null);

        if (overlay != null)
            overlay.animate().cancel();

        if (gesture != null)
            gesture.animate().cancel();

        if (play != null)
            play.animate().cancel();

        if (playerView != null)
            playerView.setPlayer(null);

        if (engine != null)
            engine.release();

        super.onDestroy();
    }

    private void showCrash(Throwable e) {

        handler.removeCallbacksAndMessages(null);

        TextView report = new TextView(this);

        report.setText(
            "You Debug\n\n" +
            android.util.Log.getStackTraceString(e));

        report.setTextColor(Color.WHITE);

        report.setBackgroundColor(0xFF101010);

        report.setTextIsSelectable(true);

        report.setTextSize(13);

        report.setPadding(24, 40, 24, 24);

        ScrollView scroll = new ScrollView(this);

        scroll.addView(report);

        setContentView(scroll);
    }
            }
