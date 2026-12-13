package com.youtubeyou.app.network;

import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.RequestBody;

public class YouDownloader extends Downloader {

    private final OkHttpClient client;

    public YouDownloader() {

        client = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .followRedirects(true)
                .retryOnConnectionFailure(true)
                .build();
    }

    @Override
    public Response execute(Request request)
            throws IOException {

        String method = request.httpMethod();
        String url = request.url();

        byte[] data = request.dataToSend();

        RequestBody body = null;

        if (data != null) {
            body = RequestBody.create(null, data);
        } else if ("POST".equals(method)
                || "PUT".equals(method)
                || "PATCH".equals(method)) {

            body = RequestBody.create(
                    null, new byte[0]);
        }

        okhttp3.Request.Builder builder =
                new okhttp3.Request.Builder()
                        .url(url)
                        .method(method, body);

        Map<String, List<String>> headers =
                request.headers();

        if (headers != null) {

            for (Map.Entry<String, List<String>> entry
                    : headers.entrySet()) {

                builder.removeHeader(entry.getKey());

                for (String value : entry.getValue()) {

                    builder.addHeader(
                            entry.getKey(), value);
                }
            }
        }

        try (okhttp3.Response response =
                     client.newCall(builder.build())
                             .execute()) {

            String content = response.body() != null
                    ? response.body().string()
                    : "";

            return new Response(
                    response.code(),
                    response.message(),
                    response.headers().toMultimap(),
                    content,
                    response.request().url().toString()
            );
        }
    }
}
