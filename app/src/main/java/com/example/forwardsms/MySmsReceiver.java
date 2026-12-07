package com.example.forwardsms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MySmsReceiver extends BroadcastReceiver {

    private static final String TAG = "MySmsReceiver";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) {
            return;
        }
        if (!AppPreferences.isForwardingEnabled(context)) {
            return;
        }

        SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (messages == null || messages.length == 0) {
            return;
        }

        Map<String, StringBuilder> groupedBySender = new LinkedHashMap<>();
        for (SmsMessage sms : messages) {
            if (sms == null) {
                continue;
            }
            String sender = sms.getOriginatingAddress();
            if (sender == null || sender.trim().isEmpty()) {
                sender = sms.getDisplayOriginatingAddress();
            }
            if (sender == null || sender.trim().isEmpty()) {
                continue;
            }
            String trimmedSender = sender.trim();
            String body = sms.getMessageBody();
            StringBuilder combined = groupedBySender.get(trimmedSender);
            if (combined == null) {
                combined = new StringBuilder();
                groupedBySender.put(trimmedSender, combined);
            }
            if (body != null) {
                combined.append(body);
            }
        }

        if (groupedBySender.isEmpty()) {
            return;
        }

        final Context appContext = context.getApplicationContext();
        final PendingResult pendingResult = goAsync();
        EXECUTOR.execute(() -> {
            try {
                for (Map.Entry<String, StringBuilder> entry : groupedBySender.entrySet()) {
                    SmsForwarder.processIncomingMessage(
                            appContext,
                            entry.getKey(),
                            entry.getValue().toString()
                    );
                }
            } catch (Exception e) {
                Log.e(TAG, "Error processing incoming SMS", e);
            } finally {
                pendingResult.finish();
            }
        });
    }
}