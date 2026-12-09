package com.smshub.forwarder;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.*;
import java.util.concurrent.TimeUnit;

/** Keeps the device shown as Connected in the panel. */
public class PingWorker extends Worker {
    public PingWorker(@NonNull Context c, @NonNull WorkerParameters p) { super(c, p); }

    public static void schedule(Context c) {
        PeriodicWorkRequest r = new PeriodicWorkRequest.Builder(PingWorker.class, 15, TimeUnit.MINUTES)
            .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build();
        WorkManager.getInstance(c).enqueueUniquePeriodicWork("ping", ExistingPeriodicWorkPolicy.UPDATE, r);
    }

    @NonNull @Override public Result doWork() {
        Api.post(getApplicationContext(), "ping.php", "{}", null);
        return Result.success();
    }
}
