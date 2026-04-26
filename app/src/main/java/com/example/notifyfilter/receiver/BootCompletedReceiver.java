package com.example.notifyfilter.receiver;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.service.notification.NotificationListenerService;
import android.util.Log;

import com.example.notifyfilter.service.NotifyFilterListenerService;

public class BootCompletedReceiver extends BroadcastReceiver {

    private static final String TAG = "NotifyFilterBoot";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }

        ComponentName listener = new ComponentName(context, NotifyFilterListenerService.class);
        try {
            NotificationListenerService.requestRebind(listener);
            Log.i(TAG, "requested listener rebind on action=" + action);
        } catch (Throwable t) {
            Log.w(TAG, "failed to request listener rebind on action=" + action, t);
        }
    }
}
