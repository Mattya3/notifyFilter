package com.example.notifyfilter.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.example.notifyfilter.R;
import com.example.notifyfilter.data.NotificationRepository;
import com.example.notifyfilter.ui.MainActivity;

public class NotificationWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_WIDGET_REFRESH = "com.example.notifyfilter.ACTION_WIDGET_REFRESH";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && ACTION_WIDGET_REFRESH.equals(intent.getAction())) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            ComponentName provider = new ComponentName(context, NotificationWidgetProvider.class);
            int[] ids = manager.getAppWidgetIds(provider);
            onUpdate(context, manager, ids);
        }
    }

    private void updateWidget(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_notification);

        Intent openIntent = new Intent(context, MainActivity.class);
        PendingIntent openPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.widgetRoot, openPendingIntent);

        NotificationRepository.get(context).getLatest(record -> {
            WidgetSummaryFormatter.WidgetSummary summary = WidgetSummaryFormatter.from(
                    record,
                    context.getString(R.string.widget_empty_title),
                    context.getString(R.string.widget_empty_text)
            );
            views.setTextViewText(R.id.widgetTitle, summary.title);
            views.setTextViewText(R.id.widgetText, summary.text);
            manager.updateAppWidget(widgetId, views);
        });
    }

    public static void requestRefresh(Context context) {
        Intent intent = new Intent(context, NotificationWidgetProvider.class);
        intent.setAction(ACTION_WIDGET_REFRESH);
        context.sendBroadcast(intent);
    }
}
