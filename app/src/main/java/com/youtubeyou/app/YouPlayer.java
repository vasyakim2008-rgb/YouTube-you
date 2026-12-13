package com.youtubeyou.app;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;

import com.youtubeyou.app.network.YouDownloader;

import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class YouPlayer {

    private final ExoPlayer player;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler main =
            new Handler(Looper.getMainLooper());

    private volatile boolean released = false;
    private int generation = 0;

    public interface Listener {

        void onReady(String title);

        void onError(String message);
    }

    public YouPlayer(Context context) {

        NewPipe.init(new YouDownloader());

        player = new ExoPlayer.Builder(context)
                .build();
    }

    public ExoPlayer getPlayer() {
        return player;
    }

    public void load(String videoId, Listener listener) {

        if (released) return;

        int requestId = ++generation;

        player.stop();

        executor.execute(() -> {

            try {

                String url =
                        "https://www.youtube.com/watch?v="
                        + videoId;

                StreamInfo info = StreamInfo.getInfo(
                        ServiceList.YouTube, url);

                VideoStream selected = null;

                for (VideoStream stream
                        : info.getVideoStreams()) {

                    if (!stream.isUrl()) continue;

                    if (selected == null) {
                        selected = stream;
                    }

                    if ("720p".equals(
                            stream.getResolution())) {

                        selected = stream;
                        break;
                    }
                }

                if (selected == null) {
                    throw new Exception(
                            "Видеопоток недоступен");
                }

                String streamUrl = selected.getContent();

                String title = info.getName();

                main.post(() -> {

                    if (released
                            || requestId != generation) {
                        return;
                    }

                    MediaItem item = MediaItem.fromUri(
                            Uri.parse(streamUrl));

                    player.setMediaItem(item);
                    player.prepare();
                    player.play();

                    listener.onReady(title);
                });

            } catch (Exception e) {

                main.post(() -> {

                    if (!released
                            && requestId == generation) {

                        listener.onError(
                                e.getMessage() != null
                                ? e.getMessage()
                                : "Ошибка загрузки видео");
                    }
                });
            }
        });
    }

    public void play() {
        player.play();
    }

    public void pause() {
        player.pause();
    }

    public void toggle() {

        if (player.isPlaying()) {
            player.pause();
        } else {
            player.play();
        }
    }

    public void seek(long position) {
        player.seekTo(Math.max(0, position));
    }

    public void forward() {
        seek(player.getCurrentPosition() + 10000);
    }

    public void rewind() {
        seek(player.getCurrentPosition() - 10000);
    }

    public void speed(float value) {
        player.setPlaybackSpeed(value);
    }

    public void release() {

        released = true;
        generation++;

        executor.shutdownNow();
        main.removeCallbacksAndMessages(null);

        player.release();
    }
}
