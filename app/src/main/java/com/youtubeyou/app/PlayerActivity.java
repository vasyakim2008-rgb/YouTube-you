package com.youtubeyou.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import android.widget.*;

public class PlayerActivity extends Activity {

    private WebView webView;
    private LinearLayout root;
    private FrameLayout fullscreen;
    private View customView;

    private WebChromeClient.CustomViewCallback
            fullscreenCallback;

    private ThemeManager theme;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        theme = new ThemeManager(this);

        String url = getIntent().getStringExtra("url");

        if (url == null) {
            finish();
            return;
        }

        Uri uri = Uri.parse(url);

        String host = uri.getHost();

        if (!"https".equals(uri.getScheme())
                || (!"m.youtube.com".equals(host)
                && !"www.youtube.com".equals(host))) {
            finish();
            return;
        }

        String videoId = uri.getQueryParameter("v");

        if (videoId == null
                && uri.getPathSegments().size() == 2
                && "shorts".equals(
                    uri.getPathSegments().get(0))) {

            videoId = uri.getPathSegments().get(1);
        }

        buildInterface();

        if (videoId != null
                && videoId.matches("[A-Za-z0-9_-]{11}")) {

            loadVideo(videoId);

        } else {
            webView.loadUrl(url);
        }
    }

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics()
                        .density + 0.5f);
    }

    private TextView text(String value, int size) {

        TextView view = new TextView(this);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(theme.getText());

        view.setTypeface(Typeface.create(
                "sans-serif-medium",
                Typeface.NORMAL));

        return view;
    }

    private void buildInterface() {

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.getBackground());

        getWindow().setStatusBarColor(
                theme.getBackground());

        getWindow().setNavigationBarColor(
                theme.getBackground());

        setContentView(root);

        LinearLayout header = new LinearLayout(this);

        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(12),
                dp(16), dp(12));

        TextView back = text("‹", 32);
        back.setPadding(0, 0, dp(20), 0);
        back.setOnClickListener(v -> finish());

        header.addView(back);

        TextView title = text("You Player", 22);

        title.setTextColor(theme.getAccent());

        header.addView(title,
                new LinearLayout.LayoutParams(
                        0, -2, 1));

        root.addView(header);

        webView = new WebView(this);

        webView.setBackgroundColor(Color.BLACK);

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);

        webView.setWebViewClient(new WebViewClient());

        webView.setWebChromeClient(
                new WebChromeClient() {

            @Override
            public void onShowCustomView(
                    View view,
                    CustomViewCallback callback) {

                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }

                customView = view;
                fullscreenCallback = callback;

                fullscreen = new FrameLayout(
                        PlayerActivity.this);

                fullscreen.setBackgroundColor(
                        Color.BLACK);

                fullscreen.addView(view,
                        new FrameLayout.LayoutParams(
                                -1, -1));

                setContentView(fullscreen);

                getWindow().getDecorView()
                        .setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }

            @Override
            public void onHideCustomView() {
                exitFullscreen();
            }
        });

        root.addView(webView,
                new LinearLayout.LayoutParams(
                        -1, 0, 1));
    }

    private void loadVideo(String id) {

        int width = getResources()
                .getDisplayMetrics().widthPixels;

        int height = Math.max(dp(200), width * 9 / 16);

        webView.setLayoutParams(
                new LinearLayout.LayoutParams(
                        -1, height));

        String html =
                "<!DOCTYPE html>"
                + "<html><head>"
                + "<meta name='viewport' "
                + "content='width=device-width,"
                + "initial-scale=1'>"
                + "<style>"
                + "html,body{margin:0;padding:0;"
                + "background:#000;width:100%;"
                + "height:100%;overflow:hidden;}"
                + "iframe{width:100%;height:100%;"
                + "border:0;}"
                + "</style></head><body>"
                + "<iframe "
                + "src='https://www.youtube.com/embed/"
                + id
                + "?playsinline=1&controls=1&rel=0'"
                + "referrerpolicy='strict-origin-when-cross-origin' "
                + "allow='autoplay; encrypted-media; "
                + "picture-in-picture; fullscreen' "
                + "allowfullscreen>"
                + "</iframe></body></html>";

        webView.loadDataWithBaseURL(
                "https://com.youtubeyou.app/",
                html,
                "text/html",
                "UTF-8",
                null);

        TextView label = text("YouTube You", 22);

        label.setPadding(dp(16), dp(20),
                dp(16), dp(8));

        root.addView(label);

        TextView info = text(
                "Просмотр видео", 14);

        info.setTextColor(theme.getSecondary());

        info.setPadding(dp(16), 0,
                dp(16), dp(16));

        root.addView(info);
    }

    private void exitFullscreen() {

        if (customView == null) return;

        fullscreen.removeView(customView);

        customView = null;

        setContentView(root);

        getWindow().getDecorView()
                .setSystemUiVisibility(
                    theme.isLight()
                    ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                    : 0);

        if (fullscreenCallback != null) {
            fullscreenCallback.onCustomViewHidden();
            fullscreenCallback = null;
        }
    }

    @Override
    public void onBackPressed() {

        if (customView != null) {
            exitFullscreen();

        } else if (webView.canGoBack()) {
            webView.goBack();

        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        webView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    protected void onDestroy() {

        exitFullscreen();

        if (webView != null) {
            root.removeView(webView);
            webView.destroy();
        }

        super.onDestroy();
    }
}
