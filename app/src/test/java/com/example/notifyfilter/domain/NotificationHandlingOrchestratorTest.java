package com.example.notifyfilter.domain;

import com.example.notifyfilter.data.NotificationRecord;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class NotificationHandlingOrchestratorTest {

    private final NotificationHandlingOrchestrator orchestrator = new NotificationHandlingOrchestrator();

    @Test
    public void blockedNotification_isSavedThenCancelled() {
        NotificationRecord record = new NotificationRecord("k1", "pkg", "App", "t", "x", "Promo", 1L, true);
        List<String> order = new ArrayList<>();

        orchestrator.handle(
                record,
                true,
                r -> order.add("save:" + r.notificationKey),
                key -> order.add("cancel:" + key)
        );

        Assert.assertEquals(2, order.size());
        Assert.assertEquals("save:k1", order.get(0));
        Assert.assertEquals("cancel:k1", order.get(1));
    }

    @Test
    public void allowedNotification_isOnlySaved() {
        NotificationRecord record = new NotificationRecord("k2", "pkg", "App", "t", "x", "General", 1L, false);
        List<String> order = new ArrayList<>();

        orchestrator.handle(
                record,
                false,
                r -> order.add("save:" + r.notificationKey),
                key -> order.add("cancel:" + key)
        );

        Assert.assertEquals(1, order.size());
        Assert.assertEquals("save:k2", order.get(0));
    }
}
