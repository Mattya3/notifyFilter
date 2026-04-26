package com.example.notifyfilter.domain;

import org.junit.Assert;
import org.junit.Test;

import java.util.List;

public class TimeoutNotificationLlmClassifierTest {

    @Test
    public void timeout_returnsFailure() {
        TimeoutNotificationLlmClassifier classifier = new TimeoutNotificationLlmClassifier(input -> {
            try {
                Thread.sleep(60L);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            return NotificationLlmClassification.success(List.of(NotificationGroupCatalog.GENERAL));
        }, 10L);

        NotificationLlmClassification result = classifier.classify(input());
        classifier.shutdown();

        Assert.assertFalse(result.success);
    }

    @Test
    public void quickDelegate_returnsSuccess() {
        TimeoutNotificationLlmClassifier classifier = new TimeoutNotificationLlmClassifier(
                input -> NotificationLlmClassification.success(List.of(NotificationGroupCatalog.MESSAGE)),
                200L
        );

        NotificationLlmClassification result = classifier.classify(input());
        classifier.shutdown();

        Assert.assertTrue(result.success);
        Assert.assertEquals(List.of(NotificationGroupCatalog.MESSAGE), result.groupLabels);
    }

    private NotificationClassificationInput input() {
        return new NotificationClassificationInput(
                "pkg",
                "app",
                "title",
                "body",
                "msg",
                "big",
                "sub",
                "ch",
                false
        );
    }
}
