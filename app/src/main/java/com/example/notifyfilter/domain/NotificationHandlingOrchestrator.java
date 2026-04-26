package com.example.notifyfilter.domain;

import com.example.notifyfilter.data.NotificationRecord;

public class NotificationHandlingOrchestrator {

    public void handle(
            NotificationRecord record,
            boolean shouldBlock,
            RecordSaver saver,
            NotificationCanceller canceller
    ) {
        saver.save(record);
        if (shouldBlock) {
            canceller.cancel(record.notificationKey);
        }
    }

    public interface RecordSaver {
        void save(NotificationRecord record);
    }

    public interface NotificationCanceller {
        void cancel(String notificationKey);
    }
}
