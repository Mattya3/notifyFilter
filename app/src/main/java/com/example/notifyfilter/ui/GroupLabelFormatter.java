package com.example.notifyfilter.ui;

import android.content.Context;

import com.example.notifyfilter.R;
import com.example.notifyfilter.domain.NotificationGroupCatalog;

public final class GroupLabelFormatter {

    private GroupLabelFormatter() {
    }

    public static String toDisplay(Context context, String groupKey) {
        if (NotificationGroupCatalog.IMPORTANT.equals(groupKey)) {
            return context.getString(R.string.group_name_important);
        }
        if (NotificationGroupCatalog.SECURITY.equals(groupKey)) {
            return context.getString(R.string.group_name_security);
        }
        if (NotificationGroupCatalog.FINANCE.equals(groupKey)) {
            return context.getString(R.string.group_name_finance);
        }
        if (NotificationGroupCatalog.MESSAGE.equals(groupKey)) {
            return context.getString(R.string.group_name_message);
        }
        if (NotificationGroupCatalog.SCHEDULE.equals(groupKey)) {
            return context.getString(R.string.group_name_schedule);
        }
        if (NotificationGroupCatalog.DELIVERY.equals(groupKey)) {
            return context.getString(R.string.group_name_delivery);
        }
        if (NotificationGroupCatalog.SOCIAL.equals(groupKey)) {
            return context.getString(R.string.group_name_social);
        }
        if (NotificationGroupCatalog.SYSTEM.equals(groupKey)) {
            return context.getString(R.string.group_name_system);
        }
        if (NotificationGroupCatalog.PROMO.equals(groupKey)) {
            return context.getString(R.string.group_name_promo);
        }
        if (NotificationGroupCatalog.GENERAL.equals(groupKey)) {
            return context.getString(R.string.group_name_general);
        }
        return groupKey;
    }
}
