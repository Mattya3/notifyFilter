package com.example.notifyfilter.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class IncomingCallDetector {

    private static final String CATEGORY_CALL = "call";
    private static final String CATEGORY_MISSED_CALL = "missed_call";
    private static final String CALL_STYLE_SUFFIX = "Notification$CallStyle";
    private static final List<String> PHONE_CALL_PACKAGES = Arrays.asList(
            "jp.naver.line.android",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.incallui",
            "com.android.server.telecom"
    );

    private IncomingCallDetector() {
    }

    public static boolean isIncomingCall(
            String packageName,
            String category,
            String template,
            boolean hasFullScreenIntent,
            boolean isOngoing
    ) {
        String p = lower(packageName);
        if (!isPhoneCallPackage(p)) {
            return false;
        }

        String c = lower(category);
        if (CATEGORY_MISSED_CALL.equals(c)) {
            return false;
        }

        boolean hasCallSignal = CATEGORY_CALL.equals(c) || isCallStyleTemplate(template);
        if (!hasCallSignal) {
            return false;
        }

        return isOngoing || hasFullScreenIntent;
    }

    private static boolean isCallStyleTemplate(String template) {
        String t = lower(template);
        return t.endsWith(lower(CALL_STYLE_SUFFIX));
    }

    private static boolean isPhoneCallPackage(String packageNameLower) {
        for (String key : PHONE_CALL_PACKAGES) {
            if (packageNameLower.contains(key)) {
                return true;
            }
        }
        return packageNameLower.contains("dialer")
                || packageNameLower.contains("incall")
                || packageNameLower.contains("telecom");
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
