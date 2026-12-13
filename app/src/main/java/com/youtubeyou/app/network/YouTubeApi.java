package com.youtubeyou.app.network;

import com.youtubeyou.app.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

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
        temp = new OkHttpClient.Builder()
                .build();
    }

    client = temp;
    }
    

    public static class Video {
        public String id = "";
        public String title = "";
        public String channel = "";
        public String thumbnail = "";
        public String views = "";
        public String duration = "";
    }

    public static class Feed {
        public List<Video> videos = new ArrayList<>();
        public String nextPageToken = "";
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
                        "YouTube API: HTTP " + response.code()
                );
            }

            if (response.body() == null) {
                throw new Exception("Пустой ответ");
            }

            return new JSONObject(response.body().string());
        }
    }

    public Feed popular(String pageToken)
            throws Exception {

        HttpUrl.Builder url = HttpUrl
                .parse(BASE + "videos")
                .newBuilder()
                .addQueryParameter("part",
                        "snippet,statistics,contentDetails")
                .addQueryParameter("chart", "mostPopular")
                .addQueryParameter("regionCode", "RU")
                .addQueryParameter("maxResults", "25")
                .addQueryParameter("key",
                        BuildConfig.YOUTUBE_API_KEY);

        if (pageToken != null && !pageToken.isEmpty()) {
            url.addQueryParameter("pageToken", pageToken);
        }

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
            boolean shorts
    ) throws Exception {

        HttpUrl.Builder url = HttpUrl
                .parse(BASE + "search")
                .newBuilder()
                .addQueryParameter("part", "snippet")
                .addQueryParameter("type", "video")
                .addQueryParameter("q", query)
                .addQueryParameter("maxResults", "20")
                .addQueryParameter("regionCode", "RU")
                .addQueryParameter("relevanceLanguage", "ru")
                .addQueryParameter("key",
                        BuildConfig.YOUTUBE_API_KEY);

        if (shorts) {
            url.addQueryParameter("videoDuration", "short");
        }

        if (pageToken != null && !pageToken.isEmpty()) {
            url.addQueryParameter("pageToken", pageToken);
        }

        return parse(request(url.build()));
    }

    private Feed parse(JSONObject json) {

        Feed feed = new Feed();

        feed.nextPageToken =
                json.optString("nextPageToken", "");

        JSONArray items = json.optJSONArray("items");

        if (items == null) {
            return feed;
        }

        for (int i = 0; i < items.length(); i++) {

            JSONObject item = items.optJSONObject(i);

            if (item == null) continue;

            JSONObject snippet =
                    item.optJSONObject("snippet");

            if (snippet == null) continue;

            Video video = new Video();

            JSONObject idObject = item.optJSONObject("id");

            video.id = idObject != null
                    ? idObject.optString("videoId")
                    : item.optString("id");

            if (video.id.isEmpty()) continue;

            video.title = snippet.optString("title");
            video.channel = snippet.optString("channelTitle");

            JSONObject thumbnails =
                    snippet.optJSONObject("thumbnails");

            if (thumbnails != null) {

                String[] sizes = {
                        "maxres", "standard",
                        "high", "medium", "default"
                };

                for (String size : sizes) {

                    JSONObject image =
                            thumbnails.optJSONObject(size);

                    if (image != null) {
                        video.thumbnail =
                                image.optString("url");

                        if (!video.thumbnail.isEmpty()) break;
                    }
                }
            }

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
