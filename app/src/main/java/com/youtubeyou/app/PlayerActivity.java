package com.youtubeyou.app;

import android.app.*;
import android.os.*;
import android.net.Uri;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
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
    private SeekBar seek;
    private IconButton play;
    private ProgressBar spinner;

    private boolean shorts;
    private boolean fullscreen;
    private boolean seeking;
    private boolean loaded;
private java.util.ArrayList<String> shortsIds;
private int shortsIndex;
private float shortsStartX;
private float shortsStartY;
    private final Handler handler =
        new Handler(Looper.getMainLooper());

    private final Runnable hide = () -> {

        if (!seeking && overlay != null &&
            engine != null &&
            engine.getPlayer().isPlaying()) {

            overlay.animate().cancel();

            overlay.animate()
                .alpha(0f)
                .setDuration(220)
                .withEndAction(() ->
                    overlay.setVisibility(View.GONE))
                .start();
        }
    };

    private final Runnable ticker = new Runnable() {

        @Override
        public void run() {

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

        if (id == null ||
            !id.matches("[A-Za-z0-9_-]{11}")) {

            finish();
            return;
        }

        if (shorts) {

            setRequestedOrientation(
                ActivityInfo
                    .SCREEN_ORIENTATION_PORTRAIT);
        }
shortsIds = getIntent()
        .getStringArrayListExtra("shorts_ids");

shortsIndex = getIntent()
        .getIntExtra("shorts_index", 0);
        engine = new YouPlayer(this);

        buildInterface();

        fullscreen = !shorts &&
            getResources().getConfiguration()
                .orientation ==
                    Configuration.ORIENTATION_LANDSCAPE;

        applyScreenMode();

        engine.getPlayer().addListener(
            new Player.Listener() {

            @Override
            public void onIsPlayingChanged(
                boolean playing) {if (playing) {
    getWindow().addFlags(
        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
} else {
    getWindow().clearFlags(
        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }

                play.animation.animate(
                    playing, play);

                play.setContentDescription(
                    playing
                        ? "Пауза"
                        : "Воспроизвести");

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

                    spinner.setVisibility(View.VISIBLE);

                    status.setText(
                        loaded
                            ? "Буферизация…"
                            : "Загрузка…");

                    showControls();
                }

                if (state == Player.STATE_READY) {

                    loaded = true;

                    spinner.setVisibility(View.GONE);

                    status.setText("");

                    updateProgress();

                    scheduleHide();
                }

                if (state == Player.STATE_ENDED) {

                    spinner.setVisibility(View.GONE);

                    showControls();
                }
            }

            @Override
            public void onPlayerError(
                PlaybackException e) {

                spinner.setVisibility(View.GONE);

                status.setText(e.getErrorCodeName());

                showControls();
            }
        });

        engine.load(id, new YouPlayer.Listener() {

            @Override
            public void onReady(String name) {

                title.setText(name);

                status.setText(
                    "Подготовка видео…");
            }

            @Override
            public void onError(String message) {

                spinner.setVisibility(View.GONE);

                status.setText(message);

                showControls();
            }
        });

        handler.post(ticker);

        handler.postDelayed(() -> {

            if (!loaded &&
                spinner.getVisibility() == View.VISIBLE) {

                status.setText(
                    "Видео долго загружается…");

                showControls();
            }

        }, 30000);
    }

    private int dp(float n) {

        return (int)(n *
            getResources()
                .getDisplayMetrics().density
            + 0.5f);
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

        bg.setColor(0x55333333);

        bg.setCornerRadius(dp(22));

        bg.setStroke(dp(1), 0x55FFFFFF);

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

        playerView.setPlayer(engine.getPlayer());

        video.addView(playerView,
            new FrameLayout.LayoutParams(
                -1, -1));

        View touch = new View(this);

        video.addView(touch,
            new FrameLayout.LayoutParams(
                -1, -1));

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
                        == View.VISIBLE) {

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

                        engine.toggle();
                    }

                    return true;
                }
            });

        touch.setOnTouchListener(
            (v, e) -> detector.onTouchEvent(e));

        overlay = new FrameLayout(this);

        overlay.setBackgroundColor(0x22000000);

        video.addView(overlay,
            new FrameLayout.LayoutParams(
                -1, -1));

        overlay.setOnTouchListener(
            (v, e) -> detector.onTouchEvent(e));

        IconButton back =
            new IconButton("back");

        back.setOnClickListener(v -> {

            if (fullscreen && !shorts) {

                toggleFullscreen();

            } else {

                finish();
            }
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

            engine.toggle();

            scheduleHide();
        });

        place(play, 62,
            Gravity.CENTER,
            0, 0, 0, 0);

        spinner = new ProgressBar(this);

        spinner.setIndeterminateTintList(
            ColorStateList.valueOf(
                theme.getAccent()));

        FrameLayout.LayoutParams spinnerParams =
            new FrameLayout.LayoutParams(
                dp(30), dp(30),
                Gravity.CENTER);

        spinnerParams.topMargin = dp(105);

        overlay.addView(
            spinner, spinnerParams);

        LinearLayout bottom =
            new LinearLayout(this);

        bottom.setOrientation(
            LinearLayout.VERTICAL);

        bottom.setPadding(
            dp(12), 0, dp(12), dp(4));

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

        seek.setSecondaryProgressTintList(
            ColorStateList.valueOf(
                0xFFAAAAAA));

        seek.setProgressBackgroundTintList(
            ColorStateList.valueOf(
                0xFF444444));

        bottom.addView(seek,
            new LinearLayout.LayoutParams(
                -1, dp(32)));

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

                    long duration =
                        engine.getPlayer()
                            .getDuration();

                    if (user && duration > 0) {

                        time.setText(
                            format(
                                duration * value / 1000)

                            + " / " +

                            format(duration));
                    }
                }

                @Override
                public void onStopTrackingTouch(
                    SeekBar bar) {

                    long duration =
                        engine.getPlayer()
                            .getDuration();

                    if (duration > 0) {

                        engine.seek(
                            duration *
                            bar.getProgress()
                            / 1000);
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

        gesture.setBackground(glass());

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
            dp(16), dp(14),
            dp(16), dp(24));

        title = text(
            "Загрузка видео…", 21);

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
                dp(16), dp(8),
                dp(16), dp(8));

            FrameLayout.LayoutParams tp =
                new FrameLayout.LayoutParams(
                    -1, -2, Gravity.BOTTOM);

            tp.bottomMargin = dp(80);

            overlay.addView(title, tp);

            engine.getPlayer().setRepeatMode(
                Player.REPEAT_MODE_ONE);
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

        if (overlay == null) return;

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

        if (!seeking &&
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

                gesture.setVisibility(
                    View.GONE))

            .start();
    }

    // YOU BUFFER

    private void updateProgress() {

        if (engine == null ||
            seek == null) return;

        long duration =
            engine.getPlayer().getDuration();

        long position =
            engine.getPlayer()
                .getCurrentPosition();

        long buffered =
            engine.getPlayer()
                .getBufferedPosition();

        if (duration > 0) {

            int progress = (int)Math.min(
                1000,
                Math.max(
                    0, position * 1000 / duration));

            int bufferProgress = (int)Math.min(
                1000,
                Math.max(
                    0, buffered * 1000 / duration));

            seek.setSecondaryProgress(
                bufferProgress);

            if (!seeking) {

                seek.setProgress(progress);

                time.setText(
                    format(position)
                    + " / " +
                    format(duration));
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
                .setTitle("Скорость воспроизведения")
                .setItems(labels,
                    (d, i) -> engine.speed(values[i]))
                .create();

        dialog.setOnDismissListener(
            d -> scheduleHide());

        dialog.show();
    }

    // YOU ROTATION

    @Override
    public void onConfigurationChanged(
        Configuration config) {

        super.onConfigurationChanged(config);

        if (engine == null ||
            video == null || shorts) {
            return;
        }

        fullscreen = config.orientation ==
            Configuration.ORIENTATION_LANDSCAPE;

        applyScreenMode();
    }

    private void toggleFullscreen() {

        if (shorts) return;

        fullscreen = !fullscreen;

        applyScreenMode();
    }

    private void applyScreenMode() {

        if (video == null ||
            details == null) return;

        handler.removeCallbacks(hide);

        if (shorts) {

            details.setVisibility(View.GONE);

            video.setLayoutParams(
                new LinearLayout.LayoutParams(
                    -1, 0, 1));

        } else if (fullscreen) {

            details.setVisibility(View.GONE);

            video.setLayoutParams(
                new LinearLayout.LayoutParams(
                    -1, 0, 1));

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

        if (overlay != null) {

            overlay.animate().cancel();
            overlay.setAlpha(1f);
            overlay.setVisibility(View.VISIBLE);
            overlay.requestLayout();
        }

        if (seek != null) {

            seek.setVisibility(View.VISIBLE);
            seek.requestLayout();
        }

        video.requestLayout();
        root.requestLayout();

        updateProgress();
        scheduleHide();
    }

    // YOU ICONS

    private class IconButton extends View {

        private final String type;

        private final Paint paint =
            new Paint(Paint.ANTI_ALIAS_FLAG);

        private final PlayPauseAnimator animation =
            new PlayPauseAnimator();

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

            float size = Math.min(
                getWidth(), getHeight()) * 0.55f;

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

            c.scale(size / 24f, size / 24f);

            paint.setColor(Color.WHITE);
            paint.setStrokeWidth(1.8f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStyle(Paint.Style.STROKE);

            switch (type) {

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

                        c.drawArc(
                            9, 6, 21, 18,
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

        if (fullscreen && !shorts) {

            toggleFullscreen();

        } else {

            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {

        super.onPause();

        if (engine != null) {
            engine.pause();
        }
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        if (overlay != null) {
            overlay.animate().cancel();
        }

        if (playerView != null) {
            playerView.setPlayer(null);
        }

        if (engine != null) {
            engine.release();
        }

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
@Override
public boolean dispatchTouchEvent(MotionEvent event) {

    if (shorts && shortsIds != null) {

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            shortsStartX = event.getX();
            shortsStartY = event.getY();
        }

        if (event.getAction() == MotionEvent.ACTION_UP) {

            float dx = event.getX() - shortsStartX;
            float dy = event.getY() - shortsStartY;

            if (Math.abs(dy) > dp(80)
                    && Math.abs(dy) > Math.abs(dx) * 1.5f) {

                MotionEvent cancel = MotionEvent.obtain(event);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();

                switchShorts(dy < 0 ? 1 : -1);

                return true;
            }
        }
    }

    return super.dispatchTouchEvent(event);
}

private void switchShorts(int direction) {

    if (engine == null || shortsIds == null) return;

    int next = shortsIndex + direction;

    if (next < 0 || next >= shortsIds.size()) {
        return;
    }

    shortsIndex = next;

    loaded = false;

    engine.load(shortsIds.get(shortsIndex),
            new YouPlayer.Listener() {

        @Override
        public void onReady(String name) {

            loaded = true;
            title.setText(name);
        }

        @Override
        public void onError(String message) {

            Toast.makeText(
                    PlayerActivity.this,
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    });
}}
