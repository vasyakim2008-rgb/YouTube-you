package com.youtubeyou.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.graphics.Color;

public class PlayerActivity extends Activity {

    private WebView player;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        player = new WebView(this);
        player.setBackgroundColor(Color.BLACK);

        player.getSettings().setJavaScriptEnabled(true);
        player.getSettings().setDomStorageEnabled(true);
        player.getSettings().setMediaPlaybackRequiresUserGesture(true);

        player.setWebViewClient(new WebViewClient());
        player.setWebChromeClient(new WebChromeClient());

        setContentView(player);

        player.loadUrl("https://m.youtube.com/");
    }

    @Override
    public void onBackPressed() {
        if (player.canGoBack()) {
            player.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        player.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        player.onResume();
    }
}
