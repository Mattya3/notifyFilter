package com.example.notifyfilter.domain;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.File;

public class LlamaCppNotificationLlmClassifier implements NotificationLlmClassifier {

    private static final String TAG = "NotifyFilterLLM";

    private final Context appContext;
    private final LlamaCppNativeBridge nativeBridge;
    private final NotificationLlmPromptBuilder promptBuilder;
    private final NotificationLlmJsonParser jsonParser;

    public LlamaCppNotificationLlmClassifier(@NonNull Context context) {
        this(
                context.getApplicationContext(),
                new LlamaCppNativeBridge(),
                new NotificationLlmPromptBuilder(),
                new NotificationLlmJsonParser()
        );
    }

    LlamaCppNotificationLlmClassifier(
            @NonNull Context appContext,
            @NonNull LlamaCppNativeBridge nativeBridge,
            @NonNull NotificationLlmPromptBuilder promptBuilder,
            @NonNull NotificationLlmJsonParser jsonParser
    ) {
        this.appContext = appContext;
        this.nativeBridge = nativeBridge;
        this.promptBuilder = promptBuilder;
        this.jsonParser = jsonParser;
    }

    @NonNull
    @Override
    public NotificationLlmClassification classify(@NonNull NotificationClassificationInput input) {
        if (!nativeBridge.isAvailable()) {
            Log.w(TAG, "native library unavailable");
            return NotificationLlmClassification.failure("native_library_unavailable");
        }

        File modelFile = new File(appContext.getFilesDir(), NotificationLlmRuntimeConfig.MODEL_RELATIVE_PATH);
        if (!modelFile.exists()) {
            boolean installed = BundledModelInstaller.ensureInstalled(appContext);
            if (!installed) {
                Log.w(TAG, "model not found at " + modelFile.getAbsolutePath());
                return NotificationLlmClassification.failure("model_not_found:" + modelFile.getAbsolutePath());
            }
        }
        if (!modelFile.exists()) {
            Log.w(TAG, "model install reported success but file missing: " + modelFile.getAbsolutePath());
            return NotificationLlmClassification.failure("model_not_found:" + modelFile.getAbsolutePath());
        }

        try {
            Log.i(TAG, "running llama.cpp inference");
            String prompt = promptBuilder.build(input);
            Log.i(TAG, "llm prompt chars=" + prompt.length());
            long startNs = SystemClock.elapsedRealtimeNanos();
            String raw = nativeBridge.infer(
                    modelFile.getAbsolutePath(),
                    prompt,
                    NotificationLlmRuntimeConfig.MAX_OUTPUT_TOKENS,
                    NotificationLlmRuntimeConfig.INFERENCE_THREADS,
                    NotificationLlmRuntimeConfig.TEMPERATURE
            );
            long inferMs = (SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000L;
            Log.i(TAG, "llama.cpp inference elapsed_ms=" + inferMs);
            NotificationLlmClassification parsed = jsonParser.parse(raw);
            if (!parsed.success) {
                String recoveryPrompt = promptBuilder.buildRecovery(input);
                long retryStartNs = SystemClock.elapsedRealtimeNanos();
                String retryRaw = nativeBridge.infer(
                        modelFile.getAbsolutePath(),
                        recoveryPrompt,
                        NotificationLlmRuntimeConfig.MAX_OUTPUT_TOKENS,
                        NotificationLlmRuntimeConfig.INFERENCE_THREADS,
                        NotificationLlmRuntimeConfig.TEMPERATURE
                );
                long retryMs = (SystemClock.elapsedRealtimeNanos() - retryStartNs) / 1_000_000L;
                NotificationLlmClassification retryParsed = jsonParser.parse(retryRaw);
                if (retryParsed.success) {
                    Log.i(TAG, "llm recovery success elapsed_ms=" + retryMs + " labels=" + retryParsed.groupLabels);
                    return retryParsed;
                }
            }
            if (parsed.success) {
                Log.i(TAG, "llm classification success: " + parsed.groupLabels + " elapsed_ms=" + inferMs);
            } else {
                String rawPreview = raw == null ? "" : raw.replace('\n', ' ');
                if (rawPreview.length() > 200) {
                    rawPreview = rawPreview.substring(0, 200) + "...";
                }
                Log.w(TAG, "llm classification parse failure: "
                        + parsed.errorReason
                        + " elapsed_ms="
                        + inferMs
                        + " raw_preview="
                        + rawPreview);
            }
            return parsed;
        } catch (Throwable t) {
            Log.e(TAG, "llm inference error", t);
            return NotificationLlmClassification.failure("inference_error");
        }
    }

    public void warmUp() {
        if (!nativeBridge.isAvailable()) {
            Log.w(TAG, "warmup skipped: native library unavailable");
            return;
        }
        if (!BundledModelInstaller.ensureInstalled(appContext)) {
            Log.w(TAG, "warmup skipped: model install failed");
            return;
        }
        File modelFile = new File(appContext.getFilesDir(), NotificationLlmRuntimeConfig.MODEL_RELATIVE_PATH);
        if (!modelFile.exists()) {
            Log.w(TAG, "warmup skipped: model missing");
            return;
        }

        try {
            long startNs = SystemClock.elapsedRealtimeNanos();
            nativeBridge.infer(
                    modelFile.getAbsolutePath(),
                    "{\"task\":\"warmup\"}",
                    8,
                    NotificationLlmRuntimeConfig.INFERENCE_THREADS,
                    NotificationLlmRuntimeConfig.TEMPERATURE
            );
            long ms = (SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000L;
            Log.i(TAG, "llm warmup completed elapsed_ms=" + ms);
        } catch (Throwable t) {
            Log.w(TAG, "warmup failed", t);
        }
    }
}
