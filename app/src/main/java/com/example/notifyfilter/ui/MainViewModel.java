package com.example.notifyfilter.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.notifyfilter.data.NotificationRecord;
import com.example.notifyfilter.data.NotificationRepository;

import java.util.List;

public class MainViewModel extends AndroidViewModel {

    private final NotificationRepository repository;
    private final LiveData<List<NotificationRecord>> notifications;

    public MainViewModel(@NonNull Application application) {
        super(application);
        repository = NotificationRepository.get(application);
        notifications = repository.observeAll();
    }

    public LiveData<List<NotificationRecord>> getNotifications() {
        return notifications;
    }

    public void deleteById(long id) {
        repository.deleteById(id);
    }

    public void deleteByIds(List<Long> ids) {
        repository.deleteByIds(ids);
    }
}
