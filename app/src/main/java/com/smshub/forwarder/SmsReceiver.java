package com.smshub.forwarder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import java.util.LinkedHashMap;
import java.util.Map;

public class SmsReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(i.getAction())) return;
        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(i);
        if (parts == null) return;
        // join multi-part SMS per sender
        Map<String, StringBuilder> bySender = new LinkedHashMap<>();
        for (SmsMessage m : parts) {
            String from = m.getDisplayOriginatingAddress();
            if (!bySender.containsKey(from)) bySender.put(from, new StringBuilder());
            bySender.get(from).append(m.getMessageBody());
        }
        for (Map.Entry<String, StringBuilder> e : bySender.entrySet())
            SendWorker.enqueue(c, e.getKey(), e.getValue().toString());
    }
}
