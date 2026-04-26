package com.example.notifyfilter.domain;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class PersonalizationSettings {

    private static final String PREFS_NAME = "notify_filter_personalization";
    private static final String KEY_ALLOWED_PREFIX = "allowed_";
    private static final String KEY_OTHER_APPS = "other_apps";
    private static final String KEY_GROUP_ORDER = "group_order";
    private static final String KEY_NOTIFIED_APPS = "notified_apps";
    private static final String NOTIFIED_APP_SEPARATOR = "\u001F";
    private final SharedPreferences preferences;

    public PersonalizationSettings(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public Set<String> getAllowedGroups() {
        Set<String> out = new LinkedHashSet<>();
        for (String group : getGroupOrder()) {
            if (isGroupAllowed(group)) {
                out.add(group);
            }
        }
        return out;
    }

    public boolean isGroupAllowed(String group) {
        return preferences.getBoolean(prefKey(group), NotificationGroupCatalog.DEFAULT_ALLOWED.contains(group));
    }

    public void setGroupAllowed(String group, boolean allowed) {
        preferences.edit().putBoolean(prefKey(group), allowed).apply();
    }

    public void setAllowedGroups(Set<String> allowedGroups) {
        SharedPreferences.Editor editor = preferences.edit();
        for (String group : NotificationGroupCatalog.ORDERED) {
            boolean allowed = allowedGroups != null && allowedGroups.contains(group);
            editor.putBoolean(prefKey(group), allowed);
        }
        editor.apply();
    }

    public List<String> getGroupOrder() {
        String raw = preferences.getString(KEY_GROUP_ORDER, null);
        LinkedHashSet<String> ordered = new LinkedHashSet<>();
        if (raw != null && !raw.isEmpty()) {
            String[] parts = raw.split(",");
            for (String part : parts) {
                String group = part.trim();
                if (NotificationGroupCatalog.ORDERED.contains(group)) {
                    ordered.add(group);
                }
            }
        }
        for (String group : NotificationGroupCatalog.ORDERED) {
            ordered.add(group);
        }
        return new ArrayList<>(ordered);
    }

    public void setGroupOrder(List<String> groups) {
        LinkedHashSet<String> ordered = new LinkedHashSet<>();
        if (groups != null) {
            for (String group : groups) {
                if (NotificationGroupCatalog.ORDERED.contains(group)) {
                    ordered.add(group);
                }
            }
        }
        for (String group : NotificationGroupCatalog.ORDERED) {
            ordered.add(group);
        }
        preferences.edit()
                .putString(KEY_GROUP_ORDER, TextUtils.join(",", ordered))
                .apply();
    }

    public Set<String> getOtherAppPackages() {
        Set<String> saved = preferences.getStringSet(KEY_OTHER_APPS, null);
        return saved == null ? new LinkedHashSet<>() : new LinkedHashSet<>(saved);
    }

    public void setOtherAppPackages(Set<String> packages) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putStringSet(KEY_OTHER_APPS, packages == null ? new LinkedHashSet<>() : new LinkedHashSet<>(packages));
        editor.apply();
    }

    public void recordNotifiedApp(@NonNull String packageName, @NonNull String appName) {
        if (packageName.isEmpty()) {
            return;
        }
        LinkedHashMap<String, String> notifiedApps = new LinkedHashMap<>(getNotifiedApps());
        notifiedApps.put(packageName, appName.isEmpty() ? packageName : appName);
        preferences.edit().putStringSet(KEY_NOTIFIED_APPS, encodeNotifiedApps(notifiedApps)).apply();
    }

    public Map<String, String> getNotifiedApps() {
        Set<String> encoded = preferences.getStringSet(KEY_NOTIFIED_APPS, null);
        LinkedHashMap<String, String> out = new LinkedHashMap<>();
        if (encoded == null) {
            return out;
        }
        for (String entry : encoded) {
            if (entry == null || entry.isEmpty()) {
                continue;
            }
            String[] parts = entry.split(NOTIFIED_APP_SEPARATOR, 2);
            String packageName = parts[0];
            if (packageName == null || packageName.isEmpty()) {
                continue;
            }
            String appName = parts.length > 1 && parts[1] != null && !parts[1].isEmpty()
                    ? parts[1]
                    : packageName;
            out.put(packageName, appName);
        }
        return out;
    }

    private Set<String> encodeNotifiedApps(Map<String, String> notifiedApps) {
        LinkedHashSet<String> encoded = new LinkedHashSet<>();
        if (notifiedApps == null) {
            return encoded;
        }
        for (Map.Entry<String, String> entry : notifiedApps.entrySet()) {
            String packageName = entry.getKey();
            if (packageName == null || packageName.isEmpty()) {
                continue;
            }
            String appName = entry.getValue();
            if (appName == null || appName.isEmpty()) {
                appName = packageName;
            }
            encoded.add(packageName + NOTIFIED_APP_SEPARATOR + appName);
        }
        return encoded;
    }

    private String prefKey(String group) {
        return KEY_ALLOWED_PREFIX + group;
    }
}
