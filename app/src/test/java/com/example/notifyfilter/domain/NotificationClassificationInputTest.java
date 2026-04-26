package com.example.notifyfilter.domain;

import org.junit.Assert;
import org.junit.Test;

public class NotificationClassificationInputTest {

    @Test
    public void longText_isSummarizedWithinLimit() {
        String longText = "header notice. this is very long body and includes payment reminder and due date. "
                + "extra details extra details extra details extra details extra details extra details. "
                + "footer with campaign today only";

        NotificationClassificationInput input = new NotificationClassificationInput(
                "com.example.app",
                "Example",
                "Title",
                longText,
                "msg",
                longText,
                longText,
                "channel",
                false
        );

        Assert.assertTrue(input.text.length() <= 280);
        Assert.assertTrue(input.bigText.length() <= 280);
        Assert.assertTrue(input.subText.length() <= 280);
        Assert.assertTrue(input.text.contains("payment") || input.text.contains("today"));
    }

    @Test
    public void shortText_isKept() {
        NotificationClassificationInput input = new NotificationClassificationInput(
                "pkg",
                "app",
                "title",
                "message: are you free tonight?",
                "msg",
                "",
                "",
                "ch",
                false
        );

        Assert.assertEquals("message: are you free tonight?", input.text);
    }
}
