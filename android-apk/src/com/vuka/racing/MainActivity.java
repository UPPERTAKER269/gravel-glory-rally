package com.vuka.racing;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Thin Android shell: loads the published game, never a preview or local dev server. */
public final class MainActivity extends Activity {
    private static final String GAME_URL = "https://gravel-glory-rally.lovable.app/";
    private static final String GAME_HOST = "gravel-glory-rally.lovable.app";
    private FrameLayout root;
    private WebView web;
    private ProgressBar loading;
    private View errorView;
    private View customView;
    private WebChromeClient.CustomViewCallback customCallback;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(18, 20, 23));
        setContentView(root);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(18, 20, 23));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSupportMultipleWindows(false);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        // No JavaScript bridge, SSL bypass, private credentials or external file access.
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("https".equals(uri.getScheme()) && GAME_HOST.equals(uri.getHost())) return false;
                if ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme())) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception ignored) { }
                }
                return true;
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                hideError();
                loading.setVisibility(View.VISIBLE);
            }
            @Override public void onPageFinished(WebView view, String url) {
                loading.setVisibility(View.GONE);
                immersive();
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) showError();
            }
            @Override public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (request.isForMainFrame() && response.getStatusCode() >= 400) showError();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) { callback.onCustomViewHidden(); return; }
                customView = view;
                customCallback = callback;
                root.addView(view, new FrameLayout.LayoutParams(-1, -1));
                immersive();
            }
            @Override public void onHideCustomView() { hideCustomView(); }
        });
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        loading = new ProgressBar(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER);
        root.addView(loading, lp);
        web.loadUrl(GAME_URL);
        immersive();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private void hideError() {
        if (errorView != null) { root.removeView(errorView); errorView = null; }
    }

    private void showError() {
        loading.setVisibility(View.GONE);
        hideError();
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(32), dp(24), dp(32), dp(24));
        panel.setBackgroundColor(Color.rgb(18, 20, 23));
        TextView title = new TextView(this);
        title.setText("VUKA:CAR RACING");
        title.setTextColor(Color.rgb(236, 175, 36));
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);
        TextView text = new TextView(this);
        text.setText("Can't connect to the game. Check your internet connection and try again.");
        text.setTextColor(Color.rgb(243, 244, 245));
        text.setTextSize(16);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, dp(16), 0, dp(16));
        panel.addView(text);
        Button retry = new Button(this);
        retry.setText("Retry");
        retry.setOnClickListener(v -> { hideError(); web.loadUrl(GAME_URL); });
        panel.addView(retry);
        errorView = panel;
        root.addView(panel, new FrameLayout.LayoutParams(-1, -1));
    }

    private void hideCustomView() {
        if (customView == null) return;
        root.removeView(customView);
        customView = null;
        if (customCallback != null) { customCallback.onCustomViewHidden(); customCallback = null; }
        immersive();
    }

    @SuppressWarnings("deprecation")
    private void immersive() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(true);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) immersive();
    }

    @Override public void onResume() {
        super.onResume();
        if (web != null) web.onResume();
        immersive();
    }

    @Override public void onPause() {
        if (web != null) web.onPause();
        super.onPause();
    }

    @Override @SuppressWarnings("deprecation") public void onBackPressed() {
        if (customView != null) { hideCustomView(); return; }
        new AlertDialog.Builder(this).setTitle("Leave VUKA:CAR RACING?")
            .setNegativeButton("Keep playing", (dialog, which) -> immersive())
            .setPositiveButton("Exit", (dialog, which) -> finish()).show();
    }

    @Override public void onDestroy() {
        if (web != null) { root.removeView(web); web.destroy(); }
        super.onDestroy();
    }
}
