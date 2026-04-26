package com.example.notifyfilter.domain;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class LlmBackedFilterEngine {

    private final NotificationLlmClassifier llmClassifier;
    private final FallbackFilter fallbackFilter;

    public LlmBackedFilterEngine(
            @NonNull NotificationLlmClassifier llmClassifier,
            @NonNull FallbackFilter fallbackFilter
    ) {
        this.llmClassifier = llmClassifier;
        this.fallbackFilter = fallbackFilter;
    }

    public FilterDecision evaluate(
            @NonNull NotificationClassificationInput input,
            Set<String> allowedGroups
    ) {
        NotificationLlmClassification llm = llmClassifier.classify(input);
        if (!llm.success) {
            return fallbackFilter.evaluate(input.packageName, input.title, input.text, allowedGroups);
        }

        List<String> orderedGroups = normalizeGroups(llm.groupLabels);
        boolean shouldAllow = false;
        if (allowedGroups != null) {
            for (String group : orderedGroups) {
                if (allowedGroups.contains(group)) {
                    shouldAllow = true;
                    break;
                }
            }
        }
        return new FilterDecision(!shouldAllow, orderedGroups);
    }

    private List<String> normalizeGroups(List<String> rawGroups) {
        Set<String> unique = new LinkedHashSet<>();
        if (rawGroups != null) {
            for (String group : rawGroups) {
                if (group != null) {
                    unique.add(group.trim());
                }
            }
        }

        List<String> ordered = new ArrayList<>();
        for (String known : NotificationGroupCatalog.ORDERED) {
            if (unique.contains(known)) {
                ordered.add(known);
            }
        }
        if (ordered.isEmpty()) {
            ordered.add(NotificationGroupCatalog.GENERAL);
        }
        return ordered;
    }

    public interface FallbackFilter {
        @NonNull
        FilterDecision evaluate(
                @NonNull String packageName,
                @NonNull String title,
                @NonNull String body,
                Set<String> allowedGroups
        );
    }
}
