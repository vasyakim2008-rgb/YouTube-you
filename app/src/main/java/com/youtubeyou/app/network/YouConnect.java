package com.youtubeyou.app.network;

import okhttp3.OkHttpClient;
import okhttp3.HttpUrl;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.dnsoverhttps.DnsOverHttps;

import java.net.InetAddress;
import java.util.concurrent.TimeUnit;

public class YouConnect {

    public static OkHttpClient createClient(boolean secureDns)
            throws Exception {

        OkHttpClient.Builder builder =
                new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true);

        if (secureDns) {

            DnsOverHttps dns = new DnsOverHttps.Builder()
                    .client(new OkHttpClient())
                    .url(HttpUrl.get(
                        "https://cloudflare-dns.com/dns-query"))
                    .bootstrapDnsHosts(
                        InetAddress.getByName("1.1.1.1"),
                        InetAddress.getByName("1.0.0.1"))
                    .build();

            builder.dns(dns);
        }

        return builder.build();
    }

    public static String test(boolean secureDns) {

        long start = System.currentTimeMillis();

        try {

            OkHttpClient client = createClient(secureDns);

            Request request = new Request.Builder()
                    .url("https://www.youtube.com/")
                    .build();

            try (Response response =
                         client.newCall(request).execute()) {

                long time = System.currentTimeMillis() - start;

                return "HTTP: " + response.code()
                        + "\nВремя: " + time + " мс"
                        + "\nРежим: "
                        + (secureDns ? "Secure DNS" : "Direct");
            }

        } catch (Exception e) {
            return "Ошибка: " + e.getMessage();
        }
    }
}
