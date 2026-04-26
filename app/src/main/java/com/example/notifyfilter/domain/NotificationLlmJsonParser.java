package com.example.notifyfilter.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NotificationLlmJsonParser {

    private static final Pattern BOOLEAN_FIELD_PATTERN_TEMPLATE =
            Pattern.compile("\"%s\"\\s*:\\s*(true|false)", Pattern.CASE_INSENSITIVE);

    public NotificationLlmClassification parse(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return NotificationLlmClassification.failure("empty_json");
        }

        Map<String, Boolean> values = new LinkedHashMap<>();
        boolean hasStructuredField = false;
        for (String label : NotificationGroupCatalog.ORDERED) {
            Boolean found = extractBoolean(rawJson, label);
            if (found == null) {
                values.put(label, false);
                continue;
            }
            values.put(label, found);
            hasStructuredField = true;
        }

        if (!hasStructuredField) {
            Map<String, Boolean> loose = extractLooseLabels(rawJson);
            if (loose != null) {
                values = loose;
            } else {
                return NotificationLlmClassification.failure("missing_field:Important");
            }
        }

        enforceGeneralRule(values);

        List<String> out = new ArrayList<>();
        for (String label : NotificationGroupCatalog.ORDERED) {
            if (Boolean.TRUE.equals(values.get(label))) {
                out.add(label);
            }
        }
        if (out.isEmpty()) {
            out.add(NotificationGroupCatalog.GENERAL);
        }
        return NotificationLlmClassification.success(out);
    }

    private Boolean extractBoolean(String json, String label) {
        Pattern p = Pattern.compile(
                String.format(BOOLEAN_FIELD_PATTERN_TEMPLATE.pattern(), Pattern.quote(label)),
                Pattern.CASE_INSENSITIVE
        );
        Matcher m = p.matcher(json);
        if (!m.find()) {
            return null;
        }
        return Boolean.parseBoolean(m.group(1));
    }

    private void enforceGeneralRule(Map<String, Boolean> values) {
        boolean anySpecific = false;
        for (String label : NotificationGroupCatalog.ORDERED) {
            if (NotificationGroupCatalog.GENERAL.equals(label)) {
                continue;
            }
            if (Boolean.TRUE.equals(values.get(label))) {
                anySpecific = true;
                break;
            }
        }
        values.put(NotificationGroupCatalog.GENERAL, !anySpecific);
    }

    private Map<String, Boolean> extractLooseLabels(String text) {
        String lower = text.toLowerCase();
        boolean any = false;
        Map<String, Boolean> values = new LinkedHashMap<>();
        for (String label : NotificationGroupCatalog.ORDERED) {
            boolean matched = containsLabelWord(lower, label);
            values.put(label, matched);
            any = any || matched;
        }
        if (!any) {
            return null;
        }
        return values;
    }

    private boolean containsLabelWord(String lower, String label) {
        return Pattern.compile("\\b" + Pattern.quote(label.toLowerCase()) + "\\b").matcher(lower).find();
    }
}
