package com.example.systemwebview;

import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class WebViewTokenInterceptor extends WebViewClient {
    private static final String DISCORD_API_DOMAIN = "discord.com";
    private static final String DISCORD_APP_DOMAIN = "discordapp.com";

    private TokenUpdateListener tokenListener;

    public interface TokenUpdateListener {
        void onTokenUpdated(String token);
    }

    public void setTokenUpdateListener(TokenUpdateListener listener) {
        this.tokenListener = listener;
    }

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        String url = request.getUrl().toString();
        if (isDiscordApiRequest(url)) {
            String authorizationHeader = request.getRequestHeaders().get("Authorization");
            if (authorizationHeader != null && !authorizationHeader.isEmpty()) {
                String token = extractToken(authorizationHeader);
                if (token != null && !token.isEmpty()) {
                    TokenManager.getInstance().initialize(view.getContext().getApplicationContext());
                    TokenManager.getInstance().updateToken(token);
                    if (tokenListener != null) {
                        tokenListener.onTokenUpdated(token);
                    }
                }
            }
        }
        return super.shouldInterceptRequest(view, request);
    }

    private boolean isDiscordApiRequest(String url) {
        return url.contains(DISCORD_API_DOMAIN) || url.contains(DISCORD_APP_DOMAIN);
    }

    private String extractToken(String authorizationHeader) {
        if (authorizationHeader.startsWith("Bearer ")) {
            return authorizationHeader.substring(7);
        }
        if (authorizationHeader.startsWith("Bot ")) {
            return authorizationHeader.substring(4);
        }
        return authorizationHeader;
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, String url) {
        return false;
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        return shouldOverrideUrlLoading(view, request.getUrl().toString());
    }
}
