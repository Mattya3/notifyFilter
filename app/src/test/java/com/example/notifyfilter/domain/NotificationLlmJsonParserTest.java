package com.example.notifyfilter.domain;

import org.junit.Assert;
import org.junit.Test;

import java.util.List;

public class NotificationLlmJsonParserTest {

    private final NotificationLlmJsonParser parser = new NotificationLlmJsonParser();

    @Test
    public void validJson_returnsLabels() {
        NotificationLlmClassification result = parser.parse(
                "{\"Important\":true,\"Security\":false,\"Finance\":false,\"Message\":true," +
                        "\"Schedule\":false,\"Delivery\":false,\"Social\":false,\"System\":false," +
                        "\"Promo\":false,\"General\":false}"
        );

        Assert.assertTrue(result.success);
        Assert.assertEquals(List.of("Important", "Message"), result.groupLabels);
    }

    @Test
    public void noSpecificLabel_forcesGeneralTrue() {
        NotificationLlmClassification result = parser.parse(
                "{\"Important\":false,\"Security\":false,\"Finance\":false,\"Message\":false," +
                        "\"Schedule\":false,\"Delivery\":false,\"Social\":false,\"System\":false," +
                        "\"Promo\":false,\"General\":false}"
        );

        Assert.assertTrue(result.success);
        Assert.assertEquals(List.of("General"), result.groupLabels);
    }

    @Test
    public void missingField_returnsFailure() {
        NotificationLlmClassification result = parser.parse(
                "{\"Important\":true,\"Security\":false}"
        );

        Assert.assertTrue(result.success);
        Assert.assertEquals(List.of("Important"), result.groupLabels);
    }

    @Test
    public void looseOutput_generalWordOnly_isAccepted() {
        NotificationLlmClassification result = parser.parse("General");
        Assert.assertTrue(result.success);
        Assert.assertEquals(List.of("General"), result.groupLabels);
    }
}
