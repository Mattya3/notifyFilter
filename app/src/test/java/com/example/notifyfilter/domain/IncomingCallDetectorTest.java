package com.example.notifyfilter.domain;

import org.junit.Assert;
import org.junit.Test;

public class IncomingCallDetectorTest {

    @Test
    public void lineIncomingCall_isDetectedWithoutKeywords() {
        boolean detected = IncomingCallDetector.isIncomingCall(
                "jp.naver.line.android",
                "call",
                "android.app.Notification$CallStyle",
                true,
                true
        );
        Assert.assertTrue(detected);
    }

    @Test
    public void missedCallCategory_isNotDetectedAsIncoming() {
        boolean detected = IncomingCallDetector.isIncomingCall(
                "com.google.android.dialer",
                "missed_call",
                "android.app.Notification$CallStyle",
                true,
                false
        );
        Assert.assertFalse(detected);
    }

    @Test
    public void nonCallNotification_isNotDetected() {
        boolean detected = IncomingCallDetector.isIncomingCall(
                "com.google.android.dialer",
                "msg",
                "android.app.Notification$MessagingStyle",
                false,
                false
        );
        Assert.assertFalse(detected);
    }
}
