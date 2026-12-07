package com.example.forwardsms;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public final class SmsForwarder {

    private static final String TAG = "SmsForwarder";

    private SmsForwarder() {
    }

    public static void processIncomingMessage(Context context, String sender, String fullBody) {
        if (context == null || sender == null || sender.trim().isEmpty()) {
            return;
        }
        if (!AppPreferences.isForwardingEnabled(context)) {
            return;
        }

        DatabaseHelper db = new DatabaseHelper(context);
        List<ForwardRule> activeRules = db.getEnabledRules();
        List<RuleMatcher.ForwardAction> actions = RuleMatcher.findMatchingActions(activeRules, sender, fullBody);
        if (actions.isEmpty()) {
            return;
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            String error = context.getString(R.string.error_send_sms_permission);
            for (RuleMatcher.ForwardAction action : actions) {
                String dest = PhoneMatcher.sanitizeDialNumber(action.getDestination());
                db.insertLog(new ForwardLog(
                        sender,
                        dest,
                        action.getFormattedMessage(),
                        System.currentTimeMillis(),
                        ForwardLog.STATUS_FAILED,
                        error
                ));
                NotificationHelper.showForwardedNotification(context, sender, dest, false, error);
            }
            ForwardUpdateNotifier.notifyUpdated();
            return;
        }

        SmsManager smsManager = obtainSmsManager(context);
        for (RuleMatcher.ForwardAction action : actions) {
            String destination = PhoneMatcher.sanitizeDialNumber(action.getDestination());
            String messageToSend = action.getFormattedMessage();
            long timestamp = System.currentTimeMillis();

            try {
                ArrayList<String> parts = smsManager.divideMessage(messageToSend);
                if (parts != null && parts.size() > 1) {
                    smsManager.sendMultipartTextMessage(destination, null, parts, null, null);
                } else {
                    smsManager.sendTextMessage(destination, null, messageToSend, null, null);
                }
                db.insertLog(new ForwardLog(
                        sender,
                        destination,
                        messageToSend,
                        timestamp,
                        ForwardLog.STATUS_SENT,
                        ""
                ));
                NotificationHelper.showForwardedNotification(context, sender, destination, true, "");
            } catch (Exception e) {
                Log.e(TAG, "Failed to forward SMS to " + destination, e);
                String detail = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                db.insertLog(new ForwardLog(
                        sender,
                        destination,
                        messageToSend,
                        timestamp,
                        ForwardLog.STATUS_FAILED,
                        detail
                ));
                NotificationHelper.showForwardedNotification(context, sender, destination, false, detail);
            }
        }

        ForwardUpdateNotifier.notifyUpdated();
    }

    private static SmsManager obtainSmsManager(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SmsManager manager = context.getSystemService(SmsManager.class);
            if (manager != null) {
                return manager;
            }
        }
        return getDefaultSmsManager();
    }

    @SuppressWarnings("deprecation")
    private static SmsManager getDefaultSmsManager() {
        return SmsManager.getDefault();
    }
}
