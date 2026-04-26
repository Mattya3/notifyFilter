package com.example.notifyfilter.domain;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class NotificationClassificationInput {

    private static final int MAX_SHORT_FIELD_LENGTH = 140;
    private static final int MAX_LONG_FIELD_LENGTH = 280;

    @NonNull
    public final String packageName;
    @NonNull
    public final String appName;
    @NonNull
    public final String title;
    @NonNull
    public final String text;
    @NonNull
    public final String category;
    @NonNull
    public final String bigText;
    @NonNull
    public final String subText;
    @NonNull
    public final String channelId;
    public final boolean ongoing;

    public NotificationClassificationInput(
            @Nullable String packageName,
            @Nullable String appName,
            @Nullable String title,
            @Nullable String text,
            @Nullable String category,
            @Nullable String bigText,
            @Nullable String subText,
            @Nullable String channelId,
            boolean ongoing
    ) {
        this.packageName = normalizeShort(packageName);
        this.appName = normalizeShort(appName);
        this.title = normalizeLong(title);
        this.text = summarizeLongText(text);
        this.category = normalizeShort(category);
        this.bigText = summarizeLongText(bigText);
        this.subText = summarizeLongText(subText);
        this.channelId = normalizeShort(channelId);
        this.ongoing = ongoing;
    }

    private static String normalizeShort(@Nullable String input) {
        return normalizeWithLimit(input, MAX_SHORT_FIELD_LENGTH);
    }

    private static String normalizeLong(@Nullable String input) {
        return normalizeWithLimit(input, MAX_LONG_FIELD_LENGTH);
    }

    private static String normalizeWithLimit(@Nullable String input, int max) {
        if (input == null) {
            return "";
        }
        String compact = compactSpaces(input);
        if (compact.length() <= max) {
            return compact;
        }
        return compact.substring(0, max);
    }

    private static String summarizeLongText(@Nullable String input) {
        String compact = compactSpaces(input);
        if (compact.isEmpty()) {
            return "";
        }
        if (compact.length() <= MAX_LONG_FIELD_LENGTH) {
            return compact;
        }

        List<String> segments = splitSegments(compact);
        if (segments.isEmpty()) {
            return compact.substring(0, MAX_LONG_FIELD_LENGTH);
        }

        Set<String> picked = new LinkedHashSet<>();
        picked.add(segments.get(0));
        for (String segment : segments) {
            if (containsImportantCue(segment)) {
                picked.add(segment);
            }
            if (picked.size() >= 4) {
                break;
            }
        }
        picked.add(segments.get(segments.size() - 1));

        String summary = joinLimited(picked, MAX_LONG_FIELD_LENGTH);
        if (summary.isEmpty()) {
            return compact.substring(0, MAX_LONG_FIELD_LENGTH);
        }
        return summary;
    }

    private static String compactSpaces(@Nullable String input) {
        if (input == null) {
            return "";
        }
        return input.replace('\n', ' ')
                .replace('\r', ' ')
                .replace('\t', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static List<String> splitSegments(String text) {
        String[] raw = text.split("[.!?。！？、;；|]+");
        List<String> out = new ArrayList<>();
        for (String r : raw) {
            String t = r == null ? "" : r.trim();
            if (!t.isEmpty()) {
                out.add(t);
            }
        }
        return out;
    }

    private static boolean containsImportantCue(String segment) {
        String lower = segment.toLowerCase(Locale.ROOT);
        return containsAny(lower,
                "urgent", "重要", "緊急", "至急",
                "security", "認証", "login", "password",
                "payment", "請求", "支払い", "引き落とし",
                "message", "メッセージ", "メール", "返信",
                "meeting", "予定", "リマインド",
                "delivery", "配送", "発送",
                "sale", "coupon", "セール", "特典", "今日まで");
    }

    private static boolean containsAny(String text, String... keys) {
        for (String key : keys) {
            if (text.contains(key.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static String joinLimited(Set<String> picked, int limit) {
        StringBuilder sb = new StringBuilder();
        for (String segment : picked) {
            if (segment == null || segment.isEmpty()) {
                continue;
            }
            String candidate = sb.length() == 0 ? segment : " / " + segment;
            if (sb.length() + candidate.length() > limit) {
                break;
            }
            sb.append(candidate);
        }
        return sb.toString();
    }
}
