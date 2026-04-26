package com.example.notifyfilter.data;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class NotificationDaoInstrumentedTest {

    private AppDatabase database;
    private NotificationDao dao;

    @Before
    public void setup() {
        Context context = ApplicationProvider.getApplicationContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        dao = database.notificationDao();
    }

    @After
    public void teardown() {
        database.close();
    }

    @Test
    public void insertAndLatest_andDeleteById() {
        NotificationRecord record = new NotificationRecord(
                "k1", "pkg", "App", "title", "text", "General", 123L, false
        );

        long id = dao.insert(record);
        NotificationRecord latest = dao.latest();

        Assert.assertNotNull(latest);
        Assert.assertEquals(id, latest.id);
        Assert.assertEquals("k1", latest.notificationKey);

        dao.deleteById(id);
        Assert.assertNull(dao.latest());
    }

    @Test
    public void deleteByNotificationKey_removesTarget() {
        dao.insert(new NotificationRecord("k1", "p1", "A", "t1", "x1", "General", 1L, false));
        dao.insert(new NotificationRecord("k2", "p2", "B", "t2", "x2", "Promo", 2L, true));

        dao.deleteByNotificationKey("k2");
        NotificationRecord latest = dao.latest();

        Assert.assertNotNull(latest);
        Assert.assertEquals("k1", latest.notificationKey);
    }
}
