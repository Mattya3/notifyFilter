package com.example.notifyfilter.domain;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NotificationLlmClassification {

    public final boolean success;
    @NonNull
    public final List<String> groupLabels;
    @Nullable
    public final String errorReason;

    private NotificationLlmClassification(boolean success, @NonNull List<String> groupLabels, @Nullable String errorReason) {
        this.success = success;
        this.groupLabels = Collections.unmodifiableList(groupLabels);
        this.errorReason = errorReason;
    }

    public static NotificationLlmClassification success(List<String> groupLabels) {
        if (groupLabels == null) {
            return new NotificationLlmClassification(true, Collections.emptyList(), null);
        }
        return new NotificationLlmClassification(true, new ArrayList<>(groupLabels), null);
    }

    public static NotificationLlmClassification failure(@Nullable String errorReason) {
        return new NotificationLlmClassification(false, Collections.emptyList(), errorReason);
    }
}
