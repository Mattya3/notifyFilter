package com.example.notifyfilter.domain;

import org.junit.Assert;
import org.junit.Test;

public class NotificationLlmPromptBuilderTest {

    private final NotificationLlmPromptBuilder builder = new NotificationLlmPromptBuilder();

    @Test
    public void includesAllFields() {
        NotificationClassificationInput input = new NotificationClassificationInput(
                "com.example.app",
                "Example",
                "Title",
                "Body",
                "msg",
                "Big",
                "Sub",
                "channel",
                true
        );

        String prompt = builder.build(input);
        Assert.assertTrue(prompt.contains("\"package\":\"com.example.app\""));
        Assert.assertTrue(prompt.contains("\"app\":\"Example\""));
        Assert.assertTrue(prompt.contains("\"title\":\"Title\""));
        Assert.assertTrue(prompt.contains("\"text\":\"Body\""));
        Assert.assertTrue(prompt.contains("\"category\":\"msg\""));
        Assert.assertTrue(prompt.contains("\"big\":\"Big\""));
        Assert.assertTrue(prompt.contains("\"sub\":\"Sub\""));
        Assert.assertTrue(prompt.contains("\"channel\":\"channel\""));
        Assert.assertTrue(prompt.contains("\"ongoing\":true"));
    }
}
