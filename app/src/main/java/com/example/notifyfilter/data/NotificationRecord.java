package com.example.notifyfilter.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "notifications")
public class NotificationRecord {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String notificationKey;

    @NonNull
    public String packageName;

    @NonNull
    public String appName;

    @NonNull
    public String title;

    @NonNull
    public String text;

    @NonNull
    public String groupLabel;

    @NonNull
    public String notificationGroupKey;

    public long postedAt;
    public boolean blocked;

    @Ignore
    public NotificationRecord(
            @NonNull String notificationKey,
            @NonNull String packageName,
            @NonNull String appName,
            @NonNull String title,
            @NonNull String text,
            @NonNull String groupLabel,
            long postedAt,
            boolean blocked
    ) {
        this(
                notificationKey,
                packageName,
                appName,
                title,
                text,
                groupLabel,
                "",
                postedAt,
                blocked
        );
    }

    public NotificationRecord(
            @NonNull String notificationKey,
            @NonNull String packageName,
            @NonNull String appName,
            @NonNull String title,
            @NonNull String text,
            @NonNull String groupLabel,
            @NonNull String notificationGroupKey,
            long postedAt,
            boolean blocked
    ) {
        this.notificationKey = notificationKey;
        this.packageName = packageName;
        this.appName = appName;
        this.title = title;
        this.text = text;
        this.groupLabel = groupLabel;
        this.notificationGroupKey = notificationGroupKey;
        this.postedAt = postedAt;
        this.blocked = blocked;
    }
}
