package com.example.notifyfilter.domain;

import org.junit.Assert;
import org.junit.Test;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class LocalFilterEngineTest {

    private final LocalFilterEngine engine = new LocalFilterEngine();

    @Test
    public void importantKeyword_isTaggedAndAllowed() {
        FilterDecision d = engine.evaluate("com.sample.app", "重要: 今日の会議", "10:00から開始");
        Assert.assertFalse(d.shouldBlock);
        Assert.assertTrue(d.groupLabels.contains("Important"));
    }

    @Test
    public void messageAndPromo_canCoexist() {
        FilterDecision d = engine.evaluate("com.google.android.gm", "coupon", "sale");
        Assert.assertFalse(d.shouldBlock);
        Assert.assertEquals("Message", d.groupLabel);
        Assert.assertTrue(d.groupLabels.contains("Promo"));
        Assert.assertTrue(d.groupLabels.contains("Message"));
    }

    @Test
    public void promoOnly_isBlockedByDefault() {
        FilterDecision d = engine.evaluate("com.shop.app", "期間限定クーポン", "sale now");
        Assert.assertTrue(d.shouldBlock);
        Assert.assertEquals("Promo", d.groupLabel);
    }

    @Test
    public void benefitUntilToday_isTaggedPromo() {
        FilterDecision d = engine.evaluate("com.shop.app", "アプリ限定の特典は今日までです", "");
        Assert.assertTrue(d.shouldBlock);
        Assert.assertEquals("Promo", d.groupLabel);
    }

    @Test
    public void promoWithImportant_isAllowedWhenImportantEnabled() {
        FilterDecision d = engine.evaluate("com.shop.app", "重要なお知らせ", "couponあり");
        Assert.assertFalse(d.shouldBlock);
        Assert.assertEquals("Important", d.groupLabel);
        Assert.assertTrue(d.groupLabels.contains("Promo"));
    }

    @Test
    public void allowSetControlsBlocking() {
        Set<String> allowOnlyFinance = new LinkedHashSet<>();
        allowOnlyFinance.add("Finance");
        FilterDecision d = engine.evaluate("com.sample.app", "支払い期限", "カード請求", allowOnlyFinance);
        Assert.assertFalse(d.shouldBlock);
    }

    @Test
    public void emptyAllowSet_blocksAll() {
        FilterDecision d = engine.evaluate(
                "com.chat.app",
                "メッセージ",
                "こんにちは",
                Collections.emptySet()
        );
        Assert.assertTrue(d.shouldBlock);
    }

    @Test
    public void genericNotification_isGeneral() {
        FilterDecision d = engine.evaluate("com.chat.app", "メッセージ", "こんにちは");
        Assert.assertFalse(d.shouldBlock);
        Assert.assertEquals("Message", d.groupLabel);
    }

    @Test
    public void nullValues_areHandled() {
        FilterDecision d = engine.evaluate(null, null, null);
        Assert.assertFalse(d.shouldBlock);
        Assert.assertEquals("General", d.groupLabel);
    }

}
