package com.example.systemwebview;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class MainActivity extends AppCompatActivity {
    private static final String EXTRA_TARGET_URL = "target_url";
    private static final String SCHEME_SYSTEM_WEBVIEW = "systemwebview";
    private static final String HOST_OPEN = "open";

    private WebView webView;
    private EditText etUrl;
    private ImageButton btnBack;
    private ImageButton btnForward;
    private ImageButton btnRefresh;
    private Button btnGo;
    private FloatingActionButton fabToken;
    private WebViewTokenInterceptor tokenInterceptor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TokenManager.getInstance().initialize(getApplicationContext());
        initViews();
        initWebView();
        setupListeners();

        String token = TokenManager.getInstance().getToken();
        if (token != null && !token.isEmpty()) {
            Toast.makeText(this, R.string.token_persisted, Toast.LENGTH_SHORT).show();
        }

        handleLaunchIntent(getIntent());
    }

    private void initViews() {
        webView = findViewById(R.id.webview);
        etUrl = findViewById(R.id.et_url);
        btnBack = findViewById(R.id.btn_back);
        btnForward = findViewById(R.id.btn_forward);
        btnRefresh = findViewById(R.id.btn_refresh);
        btnGo = findViewById(R.id.btn_go);
        fabToken = findViewById(R.id.fab_token);
    }

    private void initWebView() {
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setDatabaseEnabled(true);
        webSettings.setCacheMode(WebSettings.LOAD_DEFAULT);
        webSettings.setSupportZoom(true);
        webSettings.setBuiltInZoomControls(true);
        webSettings.setDisplayZoomControls(false);

        tokenInterceptor = new WebViewTokenInterceptor();
        tokenInterceptor.setTokenUpdateListener(
            token -> runOnUiThread(() ->
                Toast.makeText(MainActivity.this, R.string.token_updated, Toast.LENGTH_SHORT).show()
            )
        );

        webView.setWebViewClient(tokenInterceptor);
        webView.setWebChromeClient(new android.webkit.WebChromeClient());
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> {
            if (webView.canGoBack()) {
                webView.goBack();
            }
        });

        btnForward.setOnClickListener(v -> {
            if (webView.canGoForward()) {
                webView.goForward();
            }
        });

        btnRefresh.setOnClickListener(v -> webView.reload());
        btnGo.setOnClickListener(v -> loadUrl());

        etUrl.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN) {
                loadUrl();
                return true;
            }
            return false;
        });

        fabToken.setOnClickListener(v -> showTokenDialog());
    }

    private void loadUrl() {
        String normalizedUrl = normalizeHttpUrl(etUrl.getText().toString());
        if (normalizedUrl == null) {
            return;
        }
        etUrl.setText(normalizedUrl);
        webView.loadUrl(normalizedUrl);
    }

    private void handleLaunchIntent(Intent intent) {
        String targetUrl = extractTargetUrl(intent);
        if (TextUtils.isEmpty(targetUrl)) {
            return;
        }
        String normalizedUrl = normalizeHttpUrl(targetUrl);
        if (normalizedUrl == null) {
            Toast.makeText(this, R.string.invalid_target_url, Toast.LENGTH_SHORT).show();
            return;
        }
        etUrl.setText(normalizedUrl);
        webView.loadUrl(normalizedUrl);
    }

    private String extractTargetUrl(Intent intent) {
        if (intent == null) {
            return null;
        }

        String extraUrl = intent.getStringExtra(EXTRA_TARGET_URL);
        if (!TextUtils.isEmpty(extraUrl)) {
            return extraUrl.trim();
        }

        Uri data = intent.getData();
        if (data == null) {
            return null;
        }

        String scheme = data.getScheme();
        if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
            return data.toString();
        }

        if (SCHEME_SYSTEM_WEBVIEW.equalsIgnoreCase(scheme)
            && HOST_OPEN.equalsIgnoreCase(data.getHost())) {
            String deepLinkUrl = data.getQueryParameter("url");
            if (!TextUtils.isEmpty(deepLinkUrl)) {
                return deepLinkUrl.trim();
            }
        }
        return null;
    }

    private String normalizeHttpUrl(String rawUrl) {
        if (rawUrl == null) {
            return null;
        }
        String url = rawUrl.trim();
        if (url.isEmpty()) {
            return null;
        }
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        if (url.contains("://")) {
            return null;
        }
        return "https://" + url;
    }

    private void showTokenDialog() {
        String token = TokenManager.getInstance().getToken();
        if (token != null && !token.isEmpty()) {
            TokenDialog.showTokenDialog(this, token);
            return;
        }
        Toast.makeText(this, R.string.no_token, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleLaunchIntent(intent);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
