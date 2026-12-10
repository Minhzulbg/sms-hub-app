package com.smshub.forwarder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class SmsReceiver extends BroadcastReceiver {
    private static final String TAG = "SmsHubReceiver";

    // Whitelist senders (MFS, Wallets, and Bangladesh Commercial Banks)
    private static final String[] WHITELIST_SENDERS = new String[]{
        "bkash", "16216", "nagad", "16167", "rocket", "16222", "upay",
        "cellfin", "ipay", "tap", "tallypay", "dgepay", "vf-cash", "pathaopay",
        "16269", "ab bank", "bank asia", "brac", "city bank", "dhaka bank",
        "ebl", "ibbl", "islamibank", "prime bank", "pubali", "ucb", "al-arafah",
        "southeast", "standard chartered", "scb", "mtb", "midland", "trust bank"
    };

    // Sensitive security keywords to NEVER forward
    private static final String[] SECURITY_DROP_WORDS = new String[]{
        "otp", "verification code", "security code", "password", "secret code",
        "do not share", "dont share", "don't share", "login code", "auth code"
    };

    // Keywords indicating money came in
    private static final String[] MONEY_IN_WORDS = new String[]{
        "received", "cash in", "credited", "deposited", "deposit", "money received",
        "paid you", "credit", "transfer received", "add money"
    };

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) {
            return;
        }

        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null || parts.length == 0) return;

        // Join multi-part SMS per sender
        Map<String, StringBuilder> bySender = new LinkedHashMap<>();
        for (SmsMessage m : parts) {
            if (m == null) continue;
            String from = m.getDisplayOriginatingAddress();
            if (from == null) from = "";
            from = from.trim();
            if (!bySender.containsKey(from)) {
                bySender.put(from, new StringBuilder());
            }
            String body = m.getMessageBody();
            if (body != null) {
                bySender.get(from).append(body);
            }
        }

        // Filter and enqueue only valid payment/credit SMS
        for (Map.Entry<String, StringBuilder> entry : bySender.entrySet()) {
            String sender = entry.getKey();
            String fullBody = entry.getValue().toString().trim();

            if (isValidPaymentSms(sender, fullBody)) {
                Log.d(TAG, "Forwarding valid payment SMS from " + sender);
                SendWorker.enqueue(context, sender, fullBody);
            } else {
                Log.d(TAG, "Dropped irrelevant/security SMS from " + sender);
            }
        }
    }

    private static boolean isValidPaymentSms(String sender, String body) {
        if (sender == null || body == null || sender.isEmpty() || body.isEmpty()) {
            return false;
        }

        String senderLower = sender.toLowerCase(Locale.ROOT);
        String bodyLower = body.toLowerCase(Locale.ROOT);

        // 1. Check Sender Whitelist
        boolean senderAllowed = false;
        for (String allowed : WHITELIST_SENDERS) {
            if (senderLower.contains(allowed)) {
                senderAllowed = true;
                break;
            }
        }
        if (!senderAllowed) {
            return false; // Skip SIM offers, promotional SMS, personal SMS
        }

        // 2. Reject OTP / Login codes / Passwords (CRITICAL SECURITY)
        for (String dropWord : SECURITY_DROP_WORDS) {
            if (bodyLower.contains(dropWord)) {
                return false; // Drop immediately
            }
        }

        // 3. Must contain money received / deposit / credited keyword
        boolean hasMoneyKeyword = false;
        for (String moneyWord : MONEY_IN_WORDS) {
            if (bodyLower.contains(moneyWord)) {
                hasMoneyKeyword = true;
                break;
            }
        }
        if (!hasMoneyKeyword) {
            return false; // Skip balance inquiries, generic bank notices, outgoing payments
        }

        return true;
    }
}
