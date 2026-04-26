package com.example.notifyfilter.domain;

import androidx.annotation.NonNull;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class TimeoutNotificationLlmClassifier implements NotificationLlmClassifier {

    private final NotificationLlmClassifier delegate;
    private final long timeoutMillis;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public TimeoutNotificationLlmClassifier(@NonNull NotificationLlmClassifier delegate, long timeoutMillis) {
        this.delegate = delegate;
        this.timeoutMillis = timeoutMillis;
    }

    @NonNull
    @Override
    public NotificationLlmClassification classify(@NonNull NotificationClassificationInput input) {
        Future<NotificationLlmClassification> task = executor.submit(new Callable<>() {
            @Override
            public NotificationLlmClassification call() {
                return delegate.classify(input);
            }
        });

        try {
            return task.get(timeoutMillis, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            task.cancel(true);
            return NotificationLlmClassification.failure("timeout");
        } catch (ExecutionException e) {
            return NotificationLlmClassification.failure("execution_error");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return NotificationLlmClassification.failure("interrupted");
        }
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
