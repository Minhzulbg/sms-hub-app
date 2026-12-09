package com.smshub.forwarder;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.*;
import org.json.JSONObject;
import java.util.concurrent.TimeUnit;

/** Sends one SMS to the panel; WorkManager retries until internet is back. */
public class SendWorker extends Worker {
    public SendWorker(@NonNull Context c, @NonNull WorkerParameters p) { super(c, p); }

    public static void enqueue(Context c, String sender, String message) {
        Data d = new Data.Builder().putString("sender", sender).putString("message", message).build();
        OneTimeWorkRequest r = new OneTimeWorkRequest.Builder(SendWorker.class)
            .setInputData(d)
            .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build();
        WorkManager.getInstance(c).enqueue(r);
    }

    @NonNull @Override public Result doWork() {
        try {
            JSONObject j = new JSONObject();
            j.put("sender", getInputData().getString("sender"));
            j.put("message", getInputData().getString("message"));
            int code = Api.post(getApplicationContext(), "push.php", j.toString(), null);
            Api.prefs(getApplicationContext()).edit().putString("last", "SMS পাঠানো: " + (code == 200 ? "সফল ✅" : "ব্যর্থ (" + code + ")")).apply();
            if (code == 200 || code == 422) return Result.success();
            return Result.retry(); // network error, 401 or server error -> try again later
        } catch (Exception e) { return Result.retry(); }
    }
}
