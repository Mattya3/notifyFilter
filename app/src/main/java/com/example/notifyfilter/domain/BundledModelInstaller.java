package com.example.notifyfilter.domain;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class BundledModelInstaller {

    private static final String TAG = "NotifyFilterLLM";
    private static final String ASSET_MODEL_PATH = "models/notifyfilter.gguf";

    private BundledModelInstaller() {
    }

    public static synchronized boolean ensureInstalled(@NonNull Context context) {
        File out = new File(context.getFilesDir(), NotificationLlmRuntimeConfig.MODEL_RELATIVE_PATH);
        if (out.exists() && out.length() > 0L) {
            return true;
        }

        File parent = out.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            Log.e(TAG, "failed to create model dir: " + parent.getAbsolutePath());
            return false;
        }

        File temp = new File(out.getAbsolutePath() + ".tmp");
        try (InputStream in = context.getAssets().open(ASSET_MODEL_PATH);
             FileOutputStream fos = new FileOutputStream(temp, false)) {
            byte[] buf = new byte[8192];
            int read;
            while ((read = in.read(buf)) != -1) {
                fos.write(buf, 0, read);
            }
            fos.getFD().sync();
        } catch (IOException e) {
            Log.e(TAG, "failed to copy bundled model", e);
            if (temp.exists()) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
            }
            return false;
        }

        if (!temp.renameTo(out)) {
            Log.e(TAG, "failed to move temp model into place");
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            return false;
        }

        Log.i(TAG, "bundled model installed: " + out.getAbsolutePath());
        return true;
    }
}
