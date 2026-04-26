package com.example.notifyfilter.domain;

import androidx.annotation.NonNull;

public interface NotificationLlmClassifier {
    @NonNull
    NotificationLlmClassification classify(@NonNull NotificationClassificationInput input);
}
