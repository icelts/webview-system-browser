package com.example.systemwebview;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.concurrent.TimeUnit;

/**
 * Token manager with SharedPreferences persistence.
 */
public class TokenManager {
    private static final String PREFS_NAME = "system_webview_tokens";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_UPDATE_TIME = "token_update_time";
    private static final String KEY_EXPIRY_TIME = "token_expiry_time";

    private static TokenManager instance;

    private SharedPreferences preferences;
    private boolean initialized;

    private String accessToken;
    private String refreshToken;
    private long tokenUpdateTime;
    private long tokenExpiryTime;

    private TokenManager() {
    }

    public static synchronized TokenManager getInstance() {
        if (instance == null) {
            instance = new TokenManager();
        }
        return instance;
    }

    public synchronized void initialize(Context context) {
        if (initialized) {
            return;
        }
        Context appContext = context.getApplicationContext();
        preferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        accessToken = preferences.getString(KEY_ACCESS_TOKEN, null);
        refreshToken = preferences.getString(KEY_REFRESH_TOKEN, null);
        tokenUpdateTime = preferences.getLong(KEY_UPDATE_TIME, 0L);
        tokenExpiryTime = preferences.getLong(KEY_EXPIRY_TIME, 0L);
        initialized = true;
    }

    public synchronized void updateToken(String token, int expiresInSeconds) {
        accessToken = token;
        tokenUpdateTime = System.currentTimeMillis();
        tokenExpiryTime = tokenUpdateTime + (expiresInSeconds * 1000L);
        persistLocked();
    }

    public synchronized void updateToken(String token) {
        updateToken(token, 3600);
    }

    public synchronized void updateRefreshToken(String token) {
        refreshToken = token;
        persistLocked();
    }

    public synchronized String getToken() {
        if (accessToken == null) {
            return null;
        }
        return isTokenExpired() ? null : accessToken;
    }

    public synchronized String getRefreshToken() {
        return refreshToken;
    }

    public synchronized boolean isTokenExpired() {
        if (tokenExpiryTime == 0L) {
            return false;
        }
        return System.currentTimeMillis() >= tokenExpiryTime;
    }

    public synchronized long getTokenUpdateTime() {
        return tokenUpdateTime;
    }

    public synchronized long getTokenExpiryTime() {
        return tokenExpiryTime;
    }

    public synchronized void clearTokens() {
        accessToken = null;
        refreshToken = null;
        tokenUpdateTime = 0L;
        tokenExpiryTime = 0L;
        persistLocked();
    }

    public synchronized String getTokenStatus() {
        if (accessToken == null) {
            return "No token";
        }
        if (isTokenExpired()) {
            return "Expired";
        }
        long remainingSec = Math.max(0L, (tokenExpiryTime - System.currentTimeMillis()) / 1000L);
        long remainingMin = TimeUnit.SECONDS.toMinutes(remainingSec);
        if (remainingMin > 0) {
            return "Valid, " + remainingMin + " min left";
        }
        return "Valid, " + remainingSec + " sec left";
    }

    private void persistLocked() {
        if (!initialized || preferences == null) {
            return;
        }
        preferences
            .edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putLong(KEY_UPDATE_TIME, tokenUpdateTime)
            .putLong(KEY_EXPIRY_TIME, tokenExpiryTime)
            .apply();
    }
}
