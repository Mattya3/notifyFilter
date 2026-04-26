package com.example.notifyfilter.receiver;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Patterns;

import com.example.notifyfilter.data.NotificationRepository;
import com.example.notifyfilter.util.NotificationActionRegistry;

import java.util.regex.Matcher;

public class NotificationActionReceiver extends BroadcastReceiver {

    public static final String ACTION_OPEN = "com.example.notifyfilter.ACTION_OPEN_NOTIFICATION";
    public static final String EXTRA_KEY = "extra_key";
    public static final String EXTRA_ROW_ID = "extra_row_id";
    public static final String EXTRA_PACKAGE_NAME = "extra_package_name";
    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_TEXT = "extra_text";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_OPEN.equals(intent.getAction())) {
            return;
        }

        String key = intent.getStringExtra(EXTRA_KEY);
        long rowId = intent.getLongExtra(EXTRA_ROW_ID, -1L);
        String packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME);
        String title = intent.getStringExtra(EXTRA_TITLE);
        String text = intent.getStringExtra(EXTRA_TEXT);

        PendingIntent pendingIntent = NotificationActionRegistry.get(key);
        boolean opened = false;
        if (pendingIntent != null) {
            try {
                pendingIntent.send();
                opened = true;
            } catch (PendingIntent.CanceledException ignored) {
            }
        }
        if (!opened && openUrlFromText(context, title, text)) {
            opened = true;
        }
        if (!opened) {
            openApp(context, packageName);
        }

        if (rowId > 0L) {
            NotificationRepository.get(context).deleteById(rowId);
        }
    }

    private boolean openUrlFromText(Context context, String title, String text) {
        String source = ((title == null ? "" : title) + " " + (text == null ? "" : text)).trim();
        if (source.isEmpty()) {
            return false;
        }
        Matcher matcher = Patterns.WEB_URL.matcher(source);
        if (!matcher.find()) {
            return false;
        }
        String rawUrl = matcher.group();
        if (rawUrl == null || rawUrl.isEmpty()) {
            return false;
        }
        String normalizedUrl = rawUrl.startsWith("http://") || rawUrl.startsWith("https://")
                ? rawUrl
                : "https://" + rawUrl;
        Intent viewIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl));
        viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (viewIntent.resolveActivity(context.getPackageManager()) == null) {
            return false;
        }
        context.startActivity(viewIntent);
        return true;
    }

    private void openApp(Context context, String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return;
        }
        Intent launchIntent = context.getPackageManager().getLaunchIntentForPackage(packageName);
        if (launchIntent == null) {
            return;
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(launchIntent);
    }
}
