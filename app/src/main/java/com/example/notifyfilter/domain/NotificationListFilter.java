package com.example.notifyfilter.domain;

import com.example.notifyfilter.data.NotificationRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class NotificationListFilter {

    private NotificationListFilter() {
    }

    public static List<NotificationRecord> filter(
            List<NotificationRecord> source,
            String appName,
            String groupLabel
    ) {
        List<NotificationRecord> out = new ArrayList<>();
        for (NotificationRecord record : source) {
            if (appName != null
                    && !appName.isEmpty()
                    && !Objects.equals("All Apps", appName)
                    && !Objects.equals(record.appName, appName)) {
                continue;
            }
            if (groupLabel != null
                    && !groupLabel.isEmpty()
                    && !Objects.equals("All Types", groupLabel)
                    && !containsGroup(record.groupLabel, groupLabel)) {
                continue;
            }
            out.add(record);
        }
        return out;
    }

    public static List<NotificationRecord> filterByGroup(
            List<NotificationRecord> source,
            String groupLabel,
            String allTypesLabel
    ) {
        List<NotificationRecord> out = new ArrayList<>();
        for (NotificationRecord record : source) {
            if (groupLabel != null
                    && !groupLabel.isEmpty()
                    && !Objects.equals(allTypesLabel, groupLabel)
                    && !containsGroup(record.groupLabel, groupLabel)) {
                continue;
            }
            out.add(record);
        }
        return out;
    }

    private static boolean containsGroup(String encodedGroups, String selectedGroup) {
        List<String> groups = NotificationGroupCodec.decode(encodedGroups);
        for (String group : groups) {
            if (Objects.equals(group, selectedGroup)) {
                return true;
            }
        }
        return false;
    }
}
