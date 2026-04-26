package com.example.notifyfilter.domain;

public class NotificationLlmPromptBuilder {

    public String build(NotificationClassificationInput input) {
        StringBuilder sb = new StringBuilder();
        sb.append("Classify notification into labels.\n");
        sb.append("Output ONLY minified JSON. No text.\n");
        sb.append("Keys exactly: Important,Security,Finance,Message,Schedule,Delivery,Social,System,Promo,General.\n");
        sb.append("Values: true/false. General=true iff all others false.\n");
        sb.append("Notification:\n");
        sb.append("{");
        sb.append("\"package\":\"").append(escape(input.packageName)).append("\",");
        sb.append("\"app\":\"").append(escape(input.appName)).append("\",");
        sb.append("\"title\":\"").append(escape(input.title)).append("\",");
        sb.append("\"text\":\"").append(escape(input.text)).append("\",");
        sb.append("\"category\":\"").append(escape(input.category)).append("\",");
        sb.append("\"big\":\"").append(escape(input.bigText)).append("\",");
        sb.append("\"sub\":\"").append(escape(input.subText)).append("\",");
        sb.append("\"channel\":\"").append(escape(input.channelId)).append("\",");
        sb.append("\"ongoing\":").append(input.ongoing);
        sb.append("}\n");
        sb.append("JSON:");
        return sb.toString();
    }

    public String buildRecovery(NotificationClassificationInput input) {
        StringBuilder sb = new StringBuilder();
        sb.append("Return ONLY this JSON object with true/false values.\n");
        sb.append("Do not answer questions.\n");
        sb.append("{\"Important\":false,\"Security\":false,\"Finance\":false,\"Message\":false,");
        sb.append("\"Schedule\":false,\"Delivery\":false,\"Social\":false,\"System\":false,\"Promo\":false,\"General\":true}\n");
        sb.append("title=").append(escape(input.title)).append('\n');
        sb.append("text=").append(escape(input.text)).append('\n');
        sb.append("app=").append(escape(input.appName)).append('\n');
        sb.append("JSON:");
        return sb.toString();
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
