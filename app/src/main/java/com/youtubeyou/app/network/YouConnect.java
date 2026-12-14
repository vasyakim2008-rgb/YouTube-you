package com.youtubeyou.app.network;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.HttpUrl;
import okhttp3.dnsoverhttps.DnsOverHttps;

import java.net.InetAddress;
import java.util.concurrent.TimeUnit;

public class YouConnect {

    private static OkHttpClient normalClient;
    private static OkHttpClient secureClient;

    public static synchronized OkHttpClient createClient(
            boolean secureDns) throws Exception {

        if (normalClient == null) {

            normalClient = new OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true)
                .build();
        }

        if (!secureDns) {
            return normalClient;
        }

        if (secureClient == null) {

            DnsOverHttps dns = new DnsOverHttps.Builder()
                .client(normalClient)
                .url(HttpUrl.get(
                    "https://cloudflare-dns.com/dns-query"))
                .bootstrapDnsHosts(
                    InetAddress.getByName("1.1.1.1"),
                    InetAddress.getByName("1.0.0.1"))
                .build();

            secureClient = normalClient.newBuilder()
                .dns(dns)
                .build();
        }

        return secureClient;
    }

    public static String test(boolean secureDns) {

        return "You Connect 2.0\n\n"
            + check("YouTube",
                "https://www.youtube.com/", secureDns)
            + "\n"
            + check("Google API",
                "https://www.googleapis.com/", secureDns)
            + "\n"
            + check("Google Video",
                "https://redirector.googlevideo.com/",
                secureDns);
    }

    private static String check(
            String name, String url, boolean secureDns) {

        long start = System.currentTimeMillis();

        try {

            Request request = new Request.Builder()
                .url(url)
                .build();

            try (Response response =
                    createClient(secureDns)
                        .newCall(request).execute()) {

                long ping =
                    System.currentTimeMillis() - start;

                return name + ": HTTP "
                    + response.code()
                    + " | " + ping + " ms\n";
            }

        } catch (Exception e) {

            return name + ": ERROR\n"
                + e.getMessage() + "\n";
        }
    }
}
