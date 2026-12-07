package com.example.forwardsms;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.CopyOnWriteArrayList;

public final class ForwardUpdateNotifier {

    private static final CopyOnWriteArrayList<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private ForwardUpdateNotifier() {
    }

    public static void register(Runnable listener) {
        if (listener != null) {
            LISTENERS.addIfAbsent(listener);
        }
    }

    public static void unregister(Runnable listener) {
        if (listener != null) {
            LISTENERS.remove(listener);
        }
    }

    public static void notifyUpdated() {
        MAIN_HANDLER.post(() -> {
            for (Runnable listener : LISTENERS) {
                listener.run();
            }
        });
    }
}
