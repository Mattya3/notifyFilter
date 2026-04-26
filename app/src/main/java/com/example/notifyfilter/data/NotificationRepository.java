package com.example.notifyfilter.data;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NotificationRepository {

    private static volatile NotificationRepository instance;
    private final NotificationDao dao;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private NotificationRepository(Context context) {
        dao = AppDatabase.get(context).notificationDao();
    }

    public static NotificationRepository get(Context context) {
        if (instance == null) {
            synchronized (NotificationRepository.class) {
                if (instance == null) {
                    instance = new NotificationRepository(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public LiveData<List<NotificationRecord>> observeAll() {
        return dao.observeAll();
    }

    public void insert(NotificationRecord record) {
        io.execute(() -> dao.insert(record));
    }

    public void deleteById(long id) {
        io.execute(() -> dao.deleteById(id));
    }

    public void deleteByNotificationKey(String notificationKey) {
        io.execute(() -> dao.deleteByNotificationKey(notificationKey));
    }

    public void deleteByPackageAndNotificationGroupKey(String packageName, String notificationGroupKey) {
        io.execute(() -> dao.deleteByPackageAndNotificationGroupKey(packageName, notificationGroupKey));
    }

    public void deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Long> copied = new ArrayList<>(ids);
        io.execute(() -> dao.deleteByIds(copied));
    }

    public void getLatest(Callback callback) {
        io.execute(() -> callback.onLoaded(dao.latest()));
    }

    public interface Callback {
        void onLoaded(NotificationRecord record);
    }
}
