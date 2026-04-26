package com.example.notifyfilter.domain;

import java.util.Locale;
import java.util.Set;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public class LocalFilterEngine {

    public FilterDecision evaluate(
            String packageName,
            String title,
            String body,
            Set<String> allowedGroups
    ) {
        String p = safe(packageName).toLowerCase(Locale.ROOT);
        String t = safe(title);
        String b = safe(body);
        String text = (t + " " + b).toLowerCase(Locale.ROOT);

        Set<String> tags = new LinkedHashSet<>();
        if (containsAny(text, "urgent", "至急", "重要", "緊急", "締切", "due today", "asap")) {
            tags.add(NotificationGroupCatalog.IMPORTANT);
        }
        if (containsAny(text,
                "不正", "security alert", "ログイン", "login", "2fa", "認証", "パスワード", "password",
                "otp", "verification code", "確認コード")) {
            tags.add(NotificationGroupCatalog.SECURITY);
        }
        if (containsAny(text,
                "sale", "coupon", "クーポン", "広告", "promo", "ポイント", "offer", "キャンペーン",
                "期間限定", "今だけ", "セール", "deal", "discount", "special offer",
                "特典", "本日限定", "今日まで", "先着", "限定")) {
            tags.add(NotificationGroupCatalog.PROMO);
        }
        if (containsAny(text,
                "請求", "payment", "支払い", "引き落とし", "入金", "振込", "bank", "invoice", "残高",
                "card", "クレジット", "debit", "送金")) {
            tags.add(NotificationGroupCatalog.FINANCE);
        }
        if (containsAny(p,
                "com.android.dialer", "com.google.android.dialer", "com.google.android.gm",
                "com.google.android.apps.messaging", "jp.naver.line.android", "com.whatsapp",
                "org.telegram.messenger", "com.slack")
                || containsAny(text,
                "メッセージ", "message", "chat", "チャット", "dm", "メール", "mail", "受信", "返信")) {
            tags.add(NotificationGroupCatalog.MESSAGE);
        }
        if (containsAny(p, "calendar")
                || containsAny(text,
                "会議", "meeting", "予定", "リマインド", "reminder", "開始", "start at", "イベント",
                "appointment")) {
            tags.add(NotificationGroupCatalog.SCHEDULE);
        }
        if (containsAny(text,
                "配達", "配送", "お届け", "出荷", "発送", "delivered", "delivery", "shipped",
                "tracking", "order")) {
            tags.add(NotificationGroupCatalog.DELIVERY);
        }
        if (containsAny(p, "systemui", "android.settings")
                || containsAny(text,
                "battery", "バッテリー", "storage", "ストレージ", "アップデート", "update",
                "system", "permissions", "権限", "端末", "device")) {
            tags.add(NotificationGroupCatalog.SYSTEM);
        }
        if (containsAny(p, "instagram", "facebook", "twitter", "tiktok", "youtube")
                || containsAny(text,
                "フォロー", "like", "いいね", "コメント", "comment", "mention", "メンション",
                "subscriber", "followers")) {
            tags.add(NotificationGroupCatalog.SOCIAL);
        }
        if (tags.isEmpty()) {
            tags.add(NotificationGroupCatalog.GENERAL);
        }

        List<String> orderedTags = toOrderedList(tags);
        boolean shouldAllow = false;
        if (allowedGroups != null) {
            for (String tag : orderedTags) {
                if (allowedGroups.contains(tag)) {
                    shouldAllow = true;
                    break;
                }
            }
        }
        return new FilterDecision(!shouldAllow, orderedTags);
    }

    public FilterDecision evaluate(String packageName, String title, String body) {
        return evaluate(packageName, title, body, NotificationGroupCatalog.DEFAULT_ALLOWED);
    }

    private boolean containsAny(String text, String... keys) {
        for (String key : keys) {
            if (text.contains(key.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private List<String> toOrderedList(Set<String> tags) {
        List<String> ordered = new ArrayList<>();
        for (String group : NotificationGroupCatalog.ORDERED) {
            if (tags.contains(group)) {
                ordered.add(group);
            }
        }
        if (ordered.isEmpty()) {
            ordered.add(NotificationGroupCatalog.GENERAL);
        }
        return ordered;
    }
}
