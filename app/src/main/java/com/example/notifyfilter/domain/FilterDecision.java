package com.example.notifyfilter.domain;

import java.util.Collections;
import java.util.List;

public class FilterDecision {
    public final boolean shouldBlock;
    public final String groupLabel;
    public final List<String> groupLabels;

    public FilterDecision(boolean shouldBlock, List<String> groupLabels) {
        this.shouldBlock = shouldBlock;
        if (groupLabels == null || groupLabels.isEmpty()) {
            this.groupLabels = Collections.singletonList(NotificationGroupCatalog.GENERAL);
            this.groupLabel = NotificationGroupCatalog.GENERAL;
        } else {
            this.groupLabels = Collections.unmodifiableList(groupLabels);
            this.groupLabel = groupLabels.get(0);
        }
    }
}
