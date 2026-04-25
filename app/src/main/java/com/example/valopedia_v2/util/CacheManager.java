package com.example.valopedia_v2.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;

import java.lang.reflect.Type;
import java.util.concurrent.TimeUnit;

public class CacheManager {
    private static final String PREF_NAME = "valopedia_cache";
    private static final String KEY_SUFFIX_TIME = "_timestamp";
    private final SharedPreferences prefs;
    private final Gson gson;

    // TTL Constants
    public static final long TTL_NEWS = TimeUnit.HOURS.toMillis(1);
    public static final long TTL_NEWS_DETAIL = TimeUnit.HOURS.toMillis(24);
    public static final long TTL_MATCHES = TimeUnit.MINUTES.toMillis(1);
    public static final long TTL_EVENTS = TimeUnit.HOURS.toMillis(6);
    public static final long TTL_RANKINGS = TimeUnit.HOURS.toMillis(24);
    public static final long TTL_STATS = TimeUnit.HOURS.toMillis(24);

    // Cache Keys
    public static final String KEY_NEWS_LIST = "cache_news_list";
    public static final String KEY_NEWS_DETAIL_PREFIX = "cache_news_detail_v2_";
    public static final String KEY_MATCHES = "cache_matches";
    public static final String KEY_EVENTS = "cache_events";
    public static final String KEY_RANKINGS = "cache_rankings";
    public static final String KEY_STATS = "cache_stats";

    public CacheManager(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.gson = new Gson();
    }

    public <T> void saveToCache(String key, T data) {
        String json = gson.toJson(data);
        prefs.edit()
                .putString(key, json)
                .putLong(key + KEY_SUFFIX_TIME, System.currentTimeMillis())
                .apply();
    }

    public <T> T getFromCache(String key, Type type, long ttlMillis) {
        long timestamp = prefs.getLong(key + KEY_SUFFIX_TIME, 0);
        if (System.currentTimeMillis() - timestamp > ttlMillis) {
            return null; // Expired or not found
        }

        String json = prefs.getString(key, null);
        if (json == null) return null;

        try {
            return gson.fromJson(json, type);
        } catch (Exception e) {
            return null;
        }
    }

    public void clearCache() {
        prefs.edit().clear().apply();
    }
}
