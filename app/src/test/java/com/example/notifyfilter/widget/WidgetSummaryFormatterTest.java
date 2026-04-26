package com.example.notifyfilter.widget;

import com.example.notifyfilter.data.NotificationRecord;

import org.junit.Assert;
import org.junit.Test;

public class WidgetSummaryFormatterTest {

    @Test
    public void nullRecord_returnsEmptyTexts() {
        WidgetSummaryFormatter.WidgetSummary summary =
                WidgetSummaryFormatter.from(null, "empty-title", "empty-text");

        Assert.assertEquals("empty-title", summary.title);
        Assert.assertEquals("empty-text", summary.text);
    }

    @Test
    public void blockedRecord_formatsAsBlocked() {
        NotificationRecord record =
                new NotificationRecord("k", "pkg", "Shop", "Coupon", "50% off", "Promo", 1L, true);

        WidgetSummaryFormatter.WidgetSummary summary =
                WidgetSummaryFormatter.from(record, "empty-title", "empty-text");

        Assert.assertEquals("Shop - Blocked", summary.title);
        Assert.assertEquals("Coupon 50% off", summary.text);
    }
}
