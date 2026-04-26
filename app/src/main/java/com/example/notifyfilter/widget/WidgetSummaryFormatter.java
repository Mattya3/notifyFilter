package com.example.notifyfilter.widget;

import com.example.notifyfilter.data.NotificationRecord;

public final class WidgetSummaryFormatter {

    private WidgetSummaryFormatter() {
    }

    public static WidgetSummary from(NotificationRecord record, String emptyTitle, String emptyText) {
        if (record == null) {
            return new WidgetSummary(emptyTitle, emptyText);
        }
        String title = record.appName + " - " + (record.blocked ? "Blocked" : "Allowed");
        String text = record.title + " " + record.text;
        return new WidgetSummary(title, text.trim());
    }

    public static class WidgetSummary {
        public final String title;
        public final String text;

        public WidgetSummary(String title, String text) {
            this.title = title;
            this.text = text;
        }
    }
}
