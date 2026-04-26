package com.example.notifyfilter.domain;

public class LlamaCppNativeBridge {

    private static final String LIB_NAME = "notifyfilter_llama";
    private static volatile boolean loadAttempted = false;
    private static volatile boolean loaded = false;

    public boolean isAvailable() {
        ensureLoaded();
        return loaded;
    }

    public String infer(
            String modelPath,
            String prompt,
            int maxOutputTokens,
            int threads,
            float temperature
    ) {
        if (!isAvailable()) {
            throw new IllegalStateException("native_library_unavailable");
        }
        return inferNative(modelPath, prompt, maxOutputTokens, threads, temperature);
    }

    private static synchronized void ensureLoaded() {
        if (loadAttempted) {
            return;
        }
        loadAttempted = true;
        try {
            System.loadLibrary(LIB_NAME);
            loaded = true;
        } catch (Throwable ignored) {
            loaded = false;
        }
    }

    private native String inferNative(
            String modelPath,
            String prompt,
            int maxOutputTokens,
            int threads,
            float temperature
    );
}
