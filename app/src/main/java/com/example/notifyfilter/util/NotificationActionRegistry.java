package com.example.notifyfilter.util;

import android.app.PendingIntent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class NotificationActionRegistry {

    private static final Map<String, PendingIntent> map = new ConcurrentHashMap<>();

    private NotificationActionRegistry() {
    }

    public static void put(String key, PendingIntent pendingIntent) {
        if (key != null && pendingIntent != null) {
            map.put(key, pendingIntent);
        }
    }

    public static PendingIntent get(String key) {
        return map.get(key);
    }

    public static void remove(String key) {
        map.remove(key);
    }
}
