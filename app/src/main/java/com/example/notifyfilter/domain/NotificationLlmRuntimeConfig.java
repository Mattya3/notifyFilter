package com.example.notifyfilter.domain;

public final class NotificationLlmRuntimeConfig {

    public static final long INFERENCE_TIMEOUT_MILLIS = 10_000L;
    public static final String MODEL_RELATIVE_PATH = "models/notifyfilter.gguf";
    public static final int MAX_OUTPUT_TOKENS = 32;
    public static final int INFERENCE_THREADS = 2;
    public static final float TEMPERATURE = 0.0f;
    public static final boolean ENABLE_WARMUP = true;

    private NotificationLlmRuntimeConfig() {
    }
}
