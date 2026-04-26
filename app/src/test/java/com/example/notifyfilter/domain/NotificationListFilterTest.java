package com.example.notifyfilter.domain;

import com.example.notifyfilter.data.NotificationRecord;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class NotificationListFilterTest {

    @Test
    public void allApps_returnsAll() {
        List<NotificationRecord> filtered = NotificationListFilter.filter(sample(), "All Apps", "All Types");
        Assert.assertEquals(3, filtered.size());
    }

    @Test
    public void appFilter_works() {
        List<NotificationRecord> filtered = NotificationListFilter.filter(sample(), "Gmail", "All Types");
        Assert.assertEquals(1, filtered.size());
        Assert.assertEquals("Gmail", filtered.get(0).appName);
    }

    @Test
    public void typeFilter_matchesSingleGroupInMultiTaggedNotification() {
        List<NotificationRecord> filtered = NotificationListFilter.filter(sample(), "All Apps", "Promo");
        Assert.assertEquals(1, filtered.size());
        Assert.assertEquals("Store", filtered.get(0).appName);
    }

    private List<NotificationRecord> sample() {
        NotificationRecord a = new NotificationRecord("k1", "p1", "Gmail", "t1", "x1", "Important", 1L, false);
        NotificationRecord b = new NotificationRecord("k2", "p2", "Store", "t2", "x2", "Delivery|Promo", 2L, true);
        NotificationRecord c = new NotificationRecord("k3", "p3", "Chat", "t3", "x3", "General", 3L, false);
        return Arrays.asList(a, b, c);
    }
}
