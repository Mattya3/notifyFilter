package com.example.notifyfilter.domain;

import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public class LlmBackedFilterEngineTest {

    @Test
    public void llmSuccess_usesLlmDecision_withoutFallback() {
        AtomicBoolean fallbackCalled = new AtomicBoolean(false);
        LlmBackedFilterEngine engine = new LlmBackedFilterEngine(
                input -> NotificationLlmClassification.success(List.of(
                        NotificationGroupCatalog.PROMO,
                        NotificationGroupCatalog.FINANCE
                )),
                (pkg, title, body, allowed) -> {
                    fallbackCalled.set(true);
                    return new FilterDecision(true, List.of(NotificationGroupCatalog.GENERAL));
                }
        );

        FilterDecision decision = engine.evaluate(
                input(),
                Set.of(NotificationGroupCatalog.FINANCE)
        );

        Assert.assertFalse(fallbackCalled.get());
        Assert.assertFalse(decision.shouldBlock);
        Assert.assertEquals(
                List.of(NotificationGroupCatalog.FINANCE, NotificationGroupCatalog.PROMO),
                decision.groupLabels
        );
    }

    @Test
    public void llmFailure_fallsBackToRuleEngine() {
        AtomicBoolean fallbackCalled = new AtomicBoolean(false);
        LlmBackedFilterEngine engine = new LlmBackedFilterEngine(
                input -> NotificationLlmClassification.failure("timeout"),
                (pkg, title, body, allowed) -> {
                    fallbackCalled.set(true);
                    return new FilterDecision(false, List.of(NotificationGroupCatalog.MESSAGE));
                }
        );

        FilterDecision decision = engine.evaluate(
                input(),
                Set.of(NotificationGroupCatalog.MESSAGE)
        );

        Assert.assertTrue(fallbackCalled.get());
        Assert.assertFalse(decision.shouldBlock);
        Assert.assertEquals(List.of(NotificationGroupCatalog.MESSAGE), decision.groupLabels);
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
