package com.example.notifyfilter.domain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class NotificationGroupCodec {

    private static final String SEPARATOR = "|";

    private NotificationGroupCodec() {
    }

    public static String encode(List<String> groups) {
        if (groups == null || groups.isEmpty()) {
            return NotificationGroupCatalog.GENERAL;
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String group : groups) {
            if (group != null) {
                String trimmed = group.trim();
                if (!trimmed.isEmpty()) {
                    unique.add(trimmed);
                }
            }
        }
        if (unique.isEmpty()) {
            return NotificationGroupCatalog.GENERAL;
        }
        return String.join(SEPARATOR, unique);
    }

    public static List<String> decode(String encoded) {
        Set<String> unique = new LinkedHashSet<>();
        if (encoded != null && !encoded.trim().isEmpty()) {
            String[] parts = encoded.split("\\|");
            for (String part : parts) {
                String trimmed = part == null ? "" : part.trim();
                if (!trimmed.isEmpty()) {
                    unique.add(trimmed);
                }
            }
        }
        if (unique.isEmpty()) {
            unique.add(NotificationGroupCatalog.GENERAL);
        }
        return new ArrayList<>(unique);
    }
}
