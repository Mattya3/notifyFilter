package com.example.notifyfilter.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.NotificationListenerService.RankingMap;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.Log;

import com.example.notifyfilter.R;
import com.example.notifyfilter.data.NotificationRecord;
import com.example.notifyfilter.data.NotificationRepository;
import com.example.notifyfilter.domain.FilterDecision;
import com.example.notifyfilter.domain.IncomingCallDetector;
import com.example.notifyfilter.domain.LlamaCppNotificationLlmClassifier;
import com.example.notifyfilter.domain.LlmBackedFilterEngine;
import com.example.notifyfilter.domain.LocalFilterEngine;
import com.example.notifyfilter.domain.NotificationClassificationInput;
import com.example.notifyfilter.domain.NotificationGroupCatalog;
import com.example.notifyfilter.domain.NotificationGroupCodec;
import com.example.notifyfilter.domain.NotificationLlmRuntimeConfig;
import com.example.notifyfilter.domain.PersonalizationSettings;
import com.example.notifyfilter.domain.TimeoutNotificationLlmClassifier;
import com.example.notifyfilter.util.NotificationActionRegistry;
import com.example.notifyfilter.widget.NotificationWidgetProvider;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class NotifyFilterListenerService extends NotificationListenerService {
    private static final String TAG = "NotifyFilterLLM";
    private static final String REPLAY_CHANNEL_ID_LOW = "notifyfilter_replay_low_v1";
    private static final String REPLAY_CHANNEL_ID_DEFAULT = "notifyfilter_replay_default_v1";
    private static final String REPLAY_CHANNEL_ID_HIGH = "notifyfilter_replay_high_v1";
    private static final String REPLAY_CHANNEL_NAME_LOW = "Filtered Notifications (Low)";
    private static final String REPLAY_CHANNEL_NAME_DEFAULT = "Filtered Notifications (Default)";
    private static final String REPLAY_CHANNEL_NAME_HIGH = "Filtered Notifications (High)";
    private static final String EXTRA_REPLAYED = "com.example.notifyfilter.EXTRA_REPLAYED";

    private NotificationRepository repository;
    private PersonalizationSettings personalizationSettings;
    private final LocalFilterEngine filterEngine = new LocalFilterEngine();
    private final Set<String> selfCancelledNotificationKeys =
            Collections.newSetFromMap(new ConcurrentHashMap<>());
    private TimeoutNotificationLlmClassifier timeoutLlmClassifier;
    private LlmBackedFilterEngine llmBackedFilterEngine;
    private LlamaCppNotificationLlmClassifier llamaClassifier;

    @Override
    public void onCreate() {
        super.onCreate();
        repository = NotificationRepository.get(this);
        personalizationSettings = new PersonalizationSettings(this);
        llamaClassifier = new LlamaCppNotificationLlmClassifier(this);
        timeoutLlmClassifier = new TimeoutNotificationLlmClassifier(
                llamaClassifier,
                NotificationLlmRuntimeConfig.INFERENCE_TIMEOUT_MILLIS
        );
        llmBackedFilterEngine = new LlmBackedFilterEngine(
                timeoutLlmClassifier,
                filterEngine::evaluate
        );
        if (NotificationLlmRuntimeConfig.ENABLE_WARMUP) {
            new Thread(() -> llamaClassifier.warmUp(), "notifyfilter-llm-warmup").start();
        }
    }

    @Override
    public void onDestroy() {
        if (timeoutLlmClassifier != null) {
            timeoutLlmClassifier.shutdown();
        }
        super.onDestroy();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) {
            return;
        }

        Notification n = sbn.getNotification();
        if (isReplayedByThisApp(sbn, n)) {
            return;
        }
        int originalImportance = resolveImportance(sbn);
        selfCancelledNotificationKeys.add(sbn.getKey());
        cancelNotification(sbn.getKey());

        CharSequence titleCs = n.extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence textCs = n.extras.getCharSequence(Notification.EXTRA_TEXT);

        String title = titleCs == null ? "" : titleCs.toString();
        String text = textCs == null ? "" : textCs.toString();

        String appName = sbn.getPackageName();
        try {
            appName = getPackageManager()
                    .getApplicationLabel(getPackageManager().getApplicationInfo(sbn.getPackageName(), 0))
                    .toString();
        } catch (Exception ignored) {
        }

        CharSequence bigTextCs = n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        CharSequence subTextCs = n.extras.getCharSequence(Notification.EXTRA_SUB_TEXT);
        String category = n.category == null ? "" : n.category;
        String bigText = bigTextCs == null ? "" : bigTextCs.toString();
        String subText = subTextCs == null ? "" : subTextCs.toString();
        String channelId = n.getChannelId() == null ? "" : n.getChannelId();
        boolean isOngoing = (n.flags & Notification.FLAG_ONGOING_EVENT) != 0;

        NotificationClassificationInput input = new NotificationClassificationInput(
                sbn.getPackageName(),
                appName,
                title,
                text,
                category,
                bigText,
                subText,
                channelId,
                isOngoing
        );

        FilterDecision decision = llmBackedFilterEngine.evaluate(
                input,
                personalizationSettings.getAllowedGroups()
        );
        personalizationSettings.recordNotifiedApp(sbn.getPackageName(), appName);
        String template = n.extras.getString(Notification.EXTRA_TEMPLATE);
        boolean isIncomingCall = IncomingCallDetector.isIncomingCall(
                sbn.getPackageName(),
                n.category,
                template,
                n.fullScreenIntent != null,
                isOngoing
        );
        if (isIncomingCall) {
            decision = new FilterDecision(false, java.util.List.of(
                    NotificationGroupCatalog.IMPORTANT,
                    NotificationGroupCatalog.MESSAGE
            ));
        }

        NotificationRecord record = new NotificationRecord(
                sbn.getKey(),
                sbn.getPackageName(),
                appName,
                title,
                text,
                NotificationGroupCodec.encode(decision.groupLabels),
                sbn.getGroupKey() == null ? "" : sbn.getGroupKey(),
                sbn.getPostTime(),
                decision.shouldBlock
        );

        NotificationActionRegistry.put(sbn.getKey(), n.contentIntent);
        repository.insert(record);

        if (!decision.shouldBlock) {
            replayAllowedNotification(sbn, n, appName, title, text, originalImportance);
        }

        NotificationWidgetProvider.requestRefresh(this);
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn != null) {
            NotificationActionRegistry.remove(sbn.getKey());
            if (!selfCancelledNotificationKeys.remove(sbn.getKey())) {
                repository.deleteByNotificationKey(sbn.getKey());
            }
            NotificationWidgetProvider.requestRefresh(this);
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn, RankingMap rankingMap, int reason) {
        if (sbn == null) {
            return;
        }
        NotificationActionRegistry.remove(sbn.getKey());
        if (selfCancelledNotificationKeys.remove(sbn.getKey())) {
            NotificationWidgetProvider.requestRefresh(this);
            return;
        }

        String groupKey = sbn.getGroupKey();
        if (reason == REASON_GROUP_SUMMARY_CANCELED && groupKey != null && !groupKey.isEmpty()) {
            repository.deleteByPackageAndNotificationGroupKey(sbn.getPackageName(), groupKey);
        } else {
            repository.deleteByNotificationKey(sbn.getKey());
        }
        NotificationWidgetProvider.requestRefresh(this);
    }

    private boolean isReplayedByThisApp(StatusBarNotification sbn, Notification n) {
        if (!getPackageName().equals(sbn.getPackageName())) {
            return false;
        }
        String channelId = n.getChannelId();
        if (REPLAY_CHANNEL_ID_LOW.equals(channelId)
                || REPLAY_CHANNEL_ID_DEFAULT.equals(channelId)
                || REPLAY_CHANNEL_ID_HIGH.equals(channelId)) {
            return true;
        }
        return n.extras.getBoolean(EXTRA_REPLAYED, false);
    }

    private void replayAllowedNotification(
            StatusBarNotification originalSbn,
            Notification originalNotification,
            String appName,
            String title,
            String text,
            int originalImportance
    ) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) {
            return;
        }
        if (!nm.areNotificationsEnabled()) {
            Log.w(TAG, "cannot replay: notifications are disabled for NotifyFilter app");
            return;
        }
        ensureReplayChannels(nm);
        String replayChannelId = replayChannelIdForImportance(originalImportance);

        String replayTitle = !TextUtils.isEmpty(title) ? title : appName;
        String replayText = !TextUtils.isEmpty(text) ? text : getString(R.string.notification_no_text);

        Notification.Builder builder = new Notification.Builder(this, replayChannelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(replayTitle)
                .setContentText(replayText)
                .setSubText(appName)
                .setAutoCancel(true)
                .setWhen(originalSbn.getPostTime())
                .setShowWhen(true)
                .setContentIntent(originalNotification.contentIntent);

        if (!TextUtils.isEmpty(text)) {
            builder.setStyle(new Notification.BigTextStyle().bigText(text));
        }
        if (!TextUtils.isEmpty(originalNotification.category)) {
            builder.setCategory(originalNotification.category);
        }
        builder.getExtras().putBoolean(EXTRA_REPLAYED, true);
        Notification replay = builder.build();
        nm.notify("replay:" + originalSbn.getKey(), 1, replay);
        Log.i(TAG, "replayed allowed notification from "
                + originalSbn.getPackageName()
                + " using importance="
                + originalImportance
                + " channel="
                + replayChannelId);
    }

    private void ensureReplayChannels(NotificationManager nm) {
        createReplayChannelIfMissing(
                nm,
                REPLAY_CHANNEL_ID_LOW,
                REPLAY_CHANNEL_NAME_LOW,
                NotificationManager.IMPORTANCE_LOW
        );
        createReplayChannelIfMissing(
                nm,
                REPLAY_CHANNEL_ID_DEFAULT,
                REPLAY_CHANNEL_NAME_DEFAULT,
                NotificationManager.IMPORTANCE_DEFAULT
        );
        createReplayChannelIfMissing(
                nm,
                REPLAY_CHANNEL_ID_HIGH,
                REPLAY_CHANNEL_NAME_HIGH,
                NotificationManager.IMPORTANCE_HIGH
        );
    }

    private void createReplayChannelIfMissing(
            NotificationManager nm,
            String id,
            String name,
            int importance
    ) {
        if (nm.getNotificationChannel(id) != null) {
            return;
        }
        NotificationChannel created = new NotificationChannel(id, name, importance);
        created.setDescription("Notifications re-posted after local filtering");
        created.enableVibration(importance >= NotificationManager.IMPORTANCE_DEFAULT);
        created.enableLights(importance >= NotificationManager.IMPORTANCE_DEFAULT);
        nm.createNotificationChannel(created);
    }

    private String replayChannelIdForImportance(int importance) {
        if (importance >= NotificationManager.IMPORTANCE_HIGH) {
            return REPLAY_CHANNEL_ID_HIGH;
        }
        if (importance <= NotificationManager.IMPORTANCE_LOW) {
            return REPLAY_CHANNEL_ID_LOW;
        }
        return REPLAY_CHANNEL_ID_DEFAULT;
    }

    private int resolveImportance(StatusBarNotification sbn) {
        Ranking ranking = new Ranking();
        RankingMap current = getCurrentRanking();
        if (current != null && current.getRanking(sbn.getKey(), ranking)) {
            return ranking.getImportance();
        }
        return NotificationManager.IMPORTANCE_DEFAULT;
    }
}
