package com.youtubeyou.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.pm.ActivityInfo;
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

    private TextView title;
    private TextView time;
    private TextView playButton;
    private TextView status;

    private SeekBar seekBar;

    private boolean seeking = false;
    private boolean fullscreen = false;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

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

            Toast.makeText(this,
                    "Этот раздел пока недоступен",
                    Toast.LENGTH_SHORT).show();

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

                playButton.setText(
                        playing ? "Ⅱ" : "▶");
            }

            @Override
            public void onPlaybackStateChanged(
                    int state) {

                if (state == Player.STATE_BUFFERING) {
                    status.setText("Загрузка…");

                } else if (state == Player.STATE_READY) {
                    status.setText("");

                } else if (state == Player.STATE_ENDED) {
                    status.setText("Видео завершено");
                }
            }

            @Override
            public void onPlayerError(
                    PlaybackException error) {

                status.setText(
                        "Ошибка: "
                        + error.getErrorCodeName());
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
            }
        });

        handler.post(ticker);
    }

    private int dp(float value) {

        return (int) (value *
                getResources().getDisplayMetrics()
                        .density + 0.5f);
    }

    private GradientDrawable glass(
            int color, int radius) {

        GradientDrawable shape =
                new GradientDrawable();

        shape.setColor(color);
        shape.setCornerRadius(dp(radius));

        shape.setStroke(dp(1),
                theme.isLight()
                        ? 0x22000000
                        : 0x33FFFFFF);

        return shape;
    }

    private TextView text(String value, int size) {

        TextView view = new TextView(this);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(theme.getText());

        view.setTypeface(Typeface.create(
                "sans-serif", Typeface.NORMAL));

        return view;
    }

    private TextView button(
            String value, Runnable task) {

        TextView view = text(value, 20);

        view.setGravity(Gravity.CENTER);

        view.setPadding(
                dp(14), dp(12),
                dp(14), dp(12));

        view.setBackground(
                glass(theme.getSurface(), 24));

        view.setOnClickListener(v -> task.run());

        return view;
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

        LinearLayout header =
                new LinearLayout(this);

        header.setGravity(Gravity.CENTER_VERTICAL);

        header.setPadding(
                dp(12), dp(8), dp(12), dp(8));

        header.addView(
                button("‹", this::finish));

        TextView logo = text("You Player", 22);

        logo.setTextColor(theme.getAccent());

        logo.setPadding(dp(16), 0, 0, 0);

        header.addView(logo,
                new LinearLayout.LayoutParams(
                        0, -2, 1));

        header.addView(
                button("⚙", this::showSpeed));

        root.addView(header);

        playerView = new PlayerView(this);

        playerView.setUseController(false);

        playerView.setPlayer(engine.getPlayer());

        playerView.setBackgroundColor(Color.BLACK);

        int width = getResources()
                .getDisplayMetrics().widthPixels;

        root.addView(playerView,
                new LinearLayout.LayoutParams(
                        -1, width * 9 / 16));

        LinearLayout controls =
                new LinearLayout(this);

        controls.setOrientation(
                LinearLayout.VERTICAL);

        controls.setPadding(
                dp(12), dp(12), dp(12), dp(12));

        controls.setBackground(
                glass(theme.getSurface(), 28));

        LinearLayout.LayoutParams controlParams =
                new LinearLayout.LayoutParams(-1, -2);

        controlParams.setMargins(
                dp(10), dp(10), dp(10), dp(10));

        root.addView(controls, controlParams);

        seekBar = new SeekBar(this);

        seekBar.setMax(1000);

        seekBar.setProgressTintList(
                android.content.res.ColorStateList
                        .valueOf(theme.getAccent()));

        seekBar.setThumbTintList(
                android.content.res.ColorStateList
                        .valueOf(theme.getAccent()));

        controls.addView(seekBar);

        seekBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

            @Override
            public void onStartTrackingTouch(
                    SeekBar bar) {

                seeking = true;
            }

            @Override
            public void onProgressChanged(
                    SeekBar bar,
                    int progress,
                    boolean fromUser) {

                if (!fromUser) return;

                long duration =
                        engine.getPlayer().getDuration();

                if (duration > 0) {

                    long position =
                            duration * progress / 1000;

                    time.setText(
                            format(position)
                            + " / "
                            + format(duration));
                }
            }

            @Override
            public void onStopTrackingTouch(
                    SeekBar bar) {

                long duration =
                        engine.getPlayer().getDuration();

                if (duration > 0) {

                    engine.seek(
                            duration
                            * bar.getProgress()
                            / 1000);
                }

                seeking = false;
            }
        });

        time = text("0:00 / 0:00", 13);

        time.setGravity(Gravity.CENTER);

        controls.addView(time);

        LinearLayout row =
                new LinearLayout(this);

        row.setGravity(Gravity.CENTER);

        row.setPadding(0, dp(12), 0, dp(4));

        row.addView(button(
                "↶ 10", engine::rewind));

        playButton = button(
                "▶", engine::toggle);

        playButton.setTextSize(28);

        playButton.setTextColor(Color.WHITE);

        playButton.setBackground(
                glass(theme.getAccent(), 32));

        LinearLayout.LayoutParams playParams =
                new LinearLayout.LayoutParams(
                        dp(64), dp(64));

        playParams.setMargins(
                dp(12), 0, dp(12), 0);

        row.addView(playButton, playParams);

        row.addView(button(
                "10 ↷", engine::forward));

        controls.addView(row);

        LinearLayout options =
                new LinearLayout(this);

        options.setGravity(Gravity.CENTER);

        options.addView(
                button("Скорость", this::showSpeed));

        options.addView(
                button("⛶", this::toggleFullscreen));

        controls.addView(options);

        status = text("Подключение…", 13);

        status.setGravity(Gravity.CENTER);

        controls.addView(status);

        ScrollView scroll = new ScrollView(this);

        details = new LinearLayout(this);

        details.setOrientation(
                LinearLayout.VERTICAL);

        details.setPadding(
                dp(16), dp(12), dp(16), dp(24));

        title = text("Загрузка видео…", 22);

        details.addView(title);

        TextView comments = text(
                "Комментарии", 20);

        comments.setPadding(0, dp(24), 0, dp(8));

        details.addView(comments);

        TextView placeholder = text(
                "Комментарии пока не подключены",
                14);

        placeholder.setTextColor(
                theme.getSecondary());

        details.addView(placeholder);

        scroll.addView(details);

        root.addView(scroll,
                new LinearLayout.LayoutParams(
                        -1, 0, 1));
    }

    private void updateProgress() {

        if (engine == null
                || seekBar == null
                || seeking) return;

        long duration =
                engine.getPlayer().getDuration();

        long position =
                engine.getPlayer()
                        .getCurrentPosition();

        if (duration > 0) {

            seekBar.setProgress(
                    (int) (position * 1000
                            / duration));

            time.setText(
                    format(position)
                    + " / "
                    + format(duration));
        }
    }

    private String format(long millis) {

        long seconds =
                Math.max(0, millis / 1000);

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
    }

    private void showSpeed() {

        String[] names = {
                "0.5x", "0.75x", "1x",
                "1.25x", "1.5x", "2x"
        };

        float[] values = {
                0.5f, 0.75f, 1f,
                1.25f, 1.5f, 2f
        };

        new AlertDialog.Builder(this)
                .setTitle("Скорость видео")
                .setItems(names, (dialog, index) ->
                        engine.speed(values[index]))
                .show();
    }

    private void toggleFullscreen() {

        fullscreen = !fullscreen;

        if (fullscreen) {

            setRequestedOrientation(
                    ActivityInfo
                            .SCREEN_ORIENTATION_SENSOR_LANDSCAPE);

        } else {

            setRequestedOrientation(
                    ActivityInfo
                            .SCREEN_ORIENTATION_PORTRAIT);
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

        if (playerView != null) {
            playerView.setPlayer(null);
        }

        if (engine != null) {
            engine.release();
        }

        super.onDestroy();
    }
}
