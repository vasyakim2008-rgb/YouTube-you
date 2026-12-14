
package com.youtubeyou.app.network;

import com.youtubeyou.app.BuildConfig;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import okhttp3.OkHttpClient;
import okhttp3.HttpUrl;
import okhttp3.Request;
import okhttp3.Response;

public class YouTubeApi {

    private static final String BASE =
            "https://www.googleapis.com/youtube/v3/";

    private final OkHttpClient client;

    public YouTubeApi() {
        OkHttpClient temp;
        try {
            temp = YouConnect.createClient(false);
        } catch (Exception e) {
            temp = new OkHttpClient.Builder().build();
        }
        client = temp;
    }

    public static class Video {
        public String id = "";
        public String title = "";
        public String channel = "";
        public String channelId = "";
        public String thumbnail = "";
        public String views = "";
        public String duration = "";
        public String publishedAt = "";
    }

    public static class Channel {
        public String id = "";
        public String title = "";
        public String username = "";
        public String avatar = "";
        public String banner = "";
        public String description = "";
        public String subscribers = "";
        public String videoCount = "";
        public String views = "";
        public String uploadsPlaylist = "";
        public boolean hiddenSubscribers = false;
    }

    public static class Feed {
        public List<Video> videos = new ArrayList<>();
        public List<Channel> channels = new ArrayList<>();
        public String nextPageToken = "";
    }

    private HttpUrl.Builder endpoint(String name) {
        return HttpUrl.parse(BASE + name)
                .newBuilder()
                .addQueryParameter("key",
                        BuildConfig.YOUTUBE_API_KEY);
    }

    private JSONObject request(HttpUrl url)
            throws Exception {

        if (BuildConfig.YOUTUBE_API_KEY.isEmpty()) {
            throw new Exception("API-ключ не настроен");
        }

        Request request = new Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build();

        try (Response response =
                     client.newCall(request).execute()) {

            if (!response.isSuccessful()) {
                throw new Exception(
                        "YouTube API: HTTP " + response.code());
            }

            if (response.body() == null) {
                throw new Exception("Пустой ответ");
            }

            return new JSONObject(response.body().string());
        }
    }

    private void page(HttpUrl.Builder url, String token) {
        if (token != null && !token.isEmpty()) {
            url.addQueryParameter("pageToken", token);
        }
    }

    public Feed popular(String pageToken)
            throws Exception {

        HttpUrl.Builder url = endpoint("videos")
                .addQueryParameter("part",
                        "snippet,statistics,contentDetails")
                .addQueryParameter("chart", "mostPopular")
                .addQueryParameter("regionCode", "RU")
                .addQueryParameter("maxResults", "25");

        page(url, pageToken);

        return parse(request(url.build()));
    }

    public Feed search(String query, String pageToken)
            throws Exception {

        return searchInternal(query, pageToken, false);
    }

    public Feed shortVideos(String pageToken)
            throws Exception {

        return searchInternal("#shorts", pageToken, true);
    }

    private Feed searchInternal(
            String query,
            String pageToken,
            boolean shorts) throws Exception {

        HttpUrl.Builder url = endpoint("search")
                .addQueryParameter("part", "snippet")
                .addQueryParameter("type",
                        shorts ? "video" : "video,channel")
                .addQueryParameter("q", query)
                .addQueryParameter("maxResults", "20")
                .addQueryParameter("regionCode", "RU")
                .addQueryParameter("relevanceLanguage", "ru");

        if (shorts) {
            url.addQueryParameter("videoDuration", "short");
        }

        page(url, pageToken);

        Feed feed = parse(request(url.build()));

        try {
            enrichVideos(feed);
        } catch (Exception ignored) {
        }

        if (!shorts) {
            try {
                enrichChannels(feed);
            } catch (Exception ignored) {
            }
        }

        return feed;
    }

    // YOU CHANNELS

    public Channel getChannel(String channelId)
            throws Exception {

        HttpUrl.Builder url = endpoint("channels")
                .addQueryParameter("part",
                    "snippet,statistics,contentDetails,brandingSettings")
                .addQueryParameter("id", channelId);

        JSONObject json = request(url.build());
        JSONArray items = json.optJSONArray("items");

        if (items == null || items.length() == 0) {
            throw new Exception("Канал не найден");
        }

        return parseChannel(items.getJSONObject(0));
    }

    public Feed channelVideos(
            String channelId,
            String pageToken) throws Exception {

        Channel channel = getChannel(channelId);

        if (channel.uploadsPlaylist.isEmpty()) {
            throw new Exception("Видео канала недоступны");
        }

        HttpUrl.Builder url = endpoint("playlistItems")
                .addQueryParameter("part",
                        "snippet,contentDetails")
                .addQueryParameter("playlistId",
                        channel.uploadsPlaylist)
                .addQueryParameter("maxResults", "25");

        page(url, pageToken);

        JSONObject json = request(url.build());

        Feed feed = new Feed();

        feed.nextPageToken =
                json.optString("nextPageToken");

        JSONArray items = json.optJSONArray("items");

        if (items == null) return feed;

        for (int i = 0; i < items.length(); i++) {

            JSONObject item = items.optJSONObject(i);

            if (item == null) continue;

            JSONObject snippet =
                    item.optJSONObject("snippet");

            JSONObject details =
                    item.optJSONObject("contentDetails");

            if (snippet == null || details == null) {
                continue;
            }

            Video video = new Video();

            video.id = details.optString("videoId");
            video.title = snippet.optString("title");
            video.channel = channel.title;
            video.channelId = channel.id;
            video.thumbnail = thumbnail(snippet);
            video.publishedAt =
                    details.optString("videoPublishedAt");

            if (!video.id.isEmpty()) {
                feed.videos.add(video);
            }
        }

        try {
            enrichVideos(feed);
        } catch (Exception ignored) {
        }

        return feed;
    }

    private void enrichChannels(Feed feed)
            throws Exception {

        if (feed.channels.isEmpty()) return;

        List<String> ids = new ArrayList<>();

        for (Channel channel : feed.channels) {
            ids.add(channel.id);
        }

        HttpUrl.Builder url = endpoint("channels")
                .addQueryParameter("part",
                    "snippet,statistics,contentDetails,brandingSettings")
                .addQueryParameter("id",
                        String.join(",", ids));

        JSONArray items = request(url.build())
                .optJSONArray("items");

        if (items == null) return;

        HashMap<String, Channel> map = new HashMap<>();

        for (int i = 0; i < items.length(); i++) {

            JSONObject item = items.optJSONObject(i);

            if (item == null) continue;

            Channel channel = parseChannel(item);

            map.put(channel.id, channel);
        }

        for (int i = 0; i < feed.channels.size(); i++) {

            Channel old = feed.channels.get(i);
            Channel updated = map.get(old.id);

            if (updated != null) {
                feed.channels.set(i, updated);
            }
        }
    }

    private void enrichVideos(Feed feed)
            throws Exception {

        if (feed.videos.isEmpty()) return;

        List<String> ids = new ArrayList<>();

        for (Video video : feed.videos) {
            ids.add(video.id);
        }

        HttpUrl.Builder url = endpoint("videos")
                .addQueryParameter("part",
                        "snippet,statistics,contentDetails")
                .addQueryParameter("id",
                        String.join(",", ids));

        Feed details = parse(request(url.build()));

        HashMap<String, Video> map = new HashMap<>();

        for (Video video : details.videos) {
            map.put(video.id, video);
        }

        for (int i = 0; i < feed.videos.size(); i++) {

            Video old = feed.videos.get(i);
            Video updated = map.get(old.id);

            if (updated != null) {
                feed.videos.set(i, updated);
            }
        }
    }

    private String thumbnail(JSONObject snippet) {

        JSONObject thumbnails =
                snippet.optJSONObject("thumbnails");

        if (thumbnails == null) return "";

        String[] sizes = {
                "maxres", "standard",
                "high", "medium", "default"
        };

        for (String size : sizes) {

            JSONObject image =
                    thumbnails.optJSONObject(size);

            if (image != null) {

                String url = image.optString("url");

                if (!url.isEmpty()) return url;
            }
        }

        return "";
    }

    private Channel parseChannel(JSONObject item) {

        Channel channel = new Channel();

        JSONObject id = item.optJSONObject("id");

        channel.id = id != null
                ? id.optString("channelId")
                : item.optString("id");

        JSONObject snippet =
                item.optJSONObject("snippet");

        if (snippet != null) {
            channel.title = snippet.optString("title");
            channel.username = snippet.optString("customUrl");
            channel.description = snippet.optString("description");
            channel.avatar = thumbnail(snippet);
        }

        JSONObject stats =
                item.optJSONObject("statistics");

        if (stats != null) {
            channel.subscribers =
                    stats.optString("subscriberCount");

            channel.videoCount =
                    stats.optString("videoCount");

            channel.views =
                    stats.optString("viewCount");

            channel.hiddenSubscribers =
                    stats.optBoolean("hiddenSubscriberCount");
        }

        JSONObject details =
                item.optJSONObject("contentDetails");

        if (details != null) {

            JSONObject playlists =
                    details.optJSONObject("relatedPlaylists");

            if (playlists != null) {
                channel.uploadsPlaylist =
                        playlists.optString("uploads");
            }
        }

        JSONObject branding =
                item.optJSONObject("brandingSettings");

        if (branding != null) {

            JSONObject image =
                    branding.optJSONObject("image");

            if (image != null) {
                channel.banner =
                        image.optString("bannerExternalUrl");
            }
        }

        return channel;
    }

    private Feed parse(JSONObject json) {

        Feed feed = new Feed();

        feed.nextPageToken =
                json.optString("nextPageToken", "");

        JSONArray items = json.optJSONArray("items");

        if (items == null) return feed;

        for (int i = 0; i < items.length(); i++) {

            JSONObject item = items.optJSONObject(i);

            if (item == null) continue;

            JSONObject snippet =
                    item.optJSONObject("snippet");

            if (snippet == null) continue;

            JSONObject idObject =
                    item.optJSONObject("id");

            if (idObject != null &&
                    !idObject.optString("channelId").isEmpty()) {

                feed.channels.add(parseChannel(item));
                continue;
            }

            Video video = new Video();

            video.id = idObject != null
                    ? idObject.optString("videoId")
                    : item.optString("id");

            if (video.id.isEmpty()) continue;

            video.title = snippet.optString("title");
            video.channel = snippet.optString("channelTitle");
            video.channelId = snippet.optString("channelId");
            video.publishedAt = snippet.optString("publishedAt");
            video.thumbnail = thumbnail(snippet);

            JSONObject statistics =
                    item.optJSONObject("statistics");

            if (statistics != null) {
                video.views =
                        statistics.optString("viewCount");
            }

            JSONObject details =
                    item.optJSONObject("contentDetails");

            if (details != null) {
                video.duration =
                        details.optString("duration");
            }

            feed.videos.add(video);
        }

        return feed;
    }
}
