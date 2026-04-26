package com.example.notifyfilter.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface NotificationDao {

    @Insert
    long insert(NotificationRecord record);

    @Query("DELETE FROM notifications WHERE id = :id")
    void deleteById(long id);

    @Query("DELETE FROM notifications WHERE notificationKey = :notificationKey")
    void deleteByNotificationKey(String notificationKey);

    @Query("DELETE FROM notifications WHERE packageName = :packageName AND notificationGroupKey = :notificationGroupKey")
    void deleteByPackageAndNotificationGroupKey(String packageName, String notificationGroupKey);

    @Query("DELETE FROM notifications WHERE id IN (:ids)")
    void deleteByIds(List<Long> ids);

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC")
    LiveData<List<NotificationRecord>> observeAll();

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC LIMIT 1")
    NotificationRecord latest();
}
