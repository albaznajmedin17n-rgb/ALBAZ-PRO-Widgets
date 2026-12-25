package com.albazpro.widgets;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class WidgetSystemReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent != null ? intent.getAction() : "";
        if (action == null) return;

        if (WidgetUpdater.ACTION_REFRESH_WEATHER.equals(action)) {
            PendingResult pr = goAsync();
            WeatherFetcher.fetchAsync(context, (ok, msg) -> {
                WidgetUpdater.updateAll(context);
                pr.finish();
            });
            return;
        }

        WidgetUpdater.updateAll(context);
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || WidgetUpdater.ACTION_MIDNIGHT_DATE.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            WidgetUpdater.scheduleAlarms(context);
        }
    }
}
