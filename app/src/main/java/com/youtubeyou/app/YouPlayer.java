package com.youtubeyou.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.source.*;
import androidx.media3.datasource.DefaultHttpDataSource;

import com.youtubeyou.app.network.YouDownloader;

import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.stream.*;

import java.util.concurrent.*;

public class YouPlayer {

    private final ExoPlayer player;

    private final ExecutorService executor =
        Executors.newSingleThreadExecutor();

    private final Handler main =
        new Handler(Looper.getMainLooper());

    private volatile boolean released = false;
    private volatile int generation = 0;

    public interface Listener {
        void onReady(String title);
        void onError(String message);
    }

    public YouPlayer(Context context) {

        NewPipe.init(new YouDownloader());
DefaultLoadControl buffer =
    new DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            30000,
            90000,
            2000,
            3000)
        .setPrioritizeTimeOverSizeThresholds(true)
        .build();

        player = new ExoPlayer.Builder(context)
            .setLoadControl(buffer)
            .build();
    }

    public ExoPlayer getPlayer() {
        return player;
    }

 
private MediaSource source(String url) {

    DefaultHttpDataSource.Factory factory =
        new DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(25000)
            .setUserAgent("YouTubeYou/0.8");

    return new ProgressiveMediaSource.Factory(factory)
        .setLoadErrorHandlingPolicy(
            new androidx.media3.exoplayer.upstream
                .DefaultLoadErrorHandlingPolicy(5) {

                @Override
                public long getRetryDelayMsFor(
                    LoadErrorInfo errorInfo) {

                    if (errorInfo.errorCount > 5) {
                        return androidx.media3.common.C.TIME_UNSET;
                    }

                    long delay =
                        super.getRetryDelayMsFor(errorInfo);

                    if (delay == androidx.media3.common.C.TIME_UNSET) {
                        return delay;
                    }

                    return 2000;
                }
            })
        .createMediaSource(MediaItem.fromUri(url));
}


    private boolean valid(String url) {
        return url != null &&
            url.startsWith("https://");
    }

    public void load(String videoId, Listener listener) {

        if (released) return;

        int requestId = ++generation;

        player.stop();
        player.clearMediaItems();

        executor.execute(() -> {

            try {

                StreamInfo info = StreamInfo.getInfo(
                    ServiceList.YouTube,
                    "https://www.youtube.com/watch?v="
                        + videoId);

                VideoStream video = null;
                AudioStream audio = null;

                for (VideoStream stream :
                        info.getVideoStreams()) {

                    if (stream.isUrl() &&
                        valid(stream.getContent())) {

                        video = stream;

                        if ("720p".equals(
                            stream.getResolution())) break;
                    }
                }

                MediaSource media;

                if (video != null) {

                    media = source(video.getContent());

                } else {

                    for (VideoStream stream :
                            info.getVideoOnlyStreams()) {

                        if (stream.isUrl() &&
                            valid(stream.getContent())) {

                            video = stream;

                            if ("720p".equals(
                                stream.getResolution())) break;
                        }
                    }

                    for (AudioStream stream :
                            info.getAudioStreams()) {

                        if (stream.isUrl() &&
                            valid(stream.getContent())) {

                            audio = stream;
                            break;
                        }
                    }

                    if (video == null || audio == null) {

                        throw new Exception(
                            "You Connect: нет подходящих потоков"
                            + "\nОбычные: "
                            + info.getVideoStreams().size()
                            + "\nВидео: "
                            + info.getVideoOnlyStreams().size()
                            + "\nАудио: "
                            + info.getAudioStreams().size());
                    }

                    media = new MergingMediaSource(
                        source(video.getContent()),
                        source(audio.getContent()));
                }

                main.post(() -> {

                    if (released ||
                        requestId != generation) return;

                    listener.onReady(info.getName());

                    player.setMediaSource(media);
                    player.prepare();
                    player.play();
                });

            } catch (Exception | LinkageError e) {

                main.post(() -> {

                    if (released ||
                        requestId != generation) return;

                    listener.onError(
                        e.getClass().getSimpleName()
                        + "\n" + e.getMessage());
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
        if (player.getPlayWhenReady()) pause();
        else play();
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

    public void speed(float speed) {
        player.setPlaybackSpeed(speed);
    }

    public void release() {

        if (released) return;

        released = true;
        generation++;

        main.removeCallbacksAndMessages(null);
        executor.shutdownNow();
        player.release();
    }
}
