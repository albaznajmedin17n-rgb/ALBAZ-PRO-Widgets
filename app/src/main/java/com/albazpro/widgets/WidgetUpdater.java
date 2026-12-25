package com.albazpro.widgets;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

import java.util.Calendar;

public class WidgetUpdater {
    public static final String ACTION_REFRESH_WEATHER = "com.albazpro.widgets.ACTION_REFRESH_WEATHER";
    public static final String ACTION_UPDATE_ALL = "com.albazpro.widgets.ACTION_UPDATE_ALL";
    public static final String ACTION_MIDNIGHT_DATE = "com.albazpro.widgets.ACTION_MIDNIGHT_DATE";
    public static final String ACTION_TICK_UPDATE = "com.albazpro.widgets.ACTION_TICK_UPDATE";

    public static void updateAll(Context ctx) {
        Context app = ctx.getApplicationContext();
        AppWidgetManager awm = AppWidgetManager.getInstance(app);

        int[] weatherIds = awm.getAppWidgetIds(new ComponentName(app, WeatherWidgetProvider.class));
        if (weatherIds.length > 0) WeatherWidgetProvider.updateWidgets(app, awm, weatherIds);

        int[] batteryIds = awm.getAppWidgetIds(new ComponentName(app, BatteryWidgetProvider.class));
        if (batteryIds.length > 0) BatteryWidgetProvider.updateWidgets(app, awm, batteryIds);

        int[] roundIds = awm.getAppWidgetIds(new ComponentName(app, RoundClockWidgetProvider.class));
        if (roundIds.length > 0) RoundClockWidgetProvider.updateWidgets(app, awm, roundIds);

        int[] comboIds = awm.getAppWidgetIds(new ComponentName(app, Combo4x2WidgetProvider.class));
        if (comboIds.length > 0) Combo4x2WidgetProvider.updateWidgets(app, awm, comboIds);

        int[] sigIds = awm.getAppWidgetIds(new ComponentName(app, SignatureClockWidgetProvider.class));
        if (sigIds.length > 0) SignatureClockWidgetProvider.updateWidgets(app, awm, sigIds);
    }

    public static int[] getBatteryInfo(Context ctx) {
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent bat = ctx.registerReceiver(null, filter);
        int level = 85;
        boolean charging = false;
        int tempTenths = 310;
        if (bat != null) {
            int rawLevel = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (rawLevel >= 0 && scale > 0) level = Math.round(rawLevel * 100f / scale);
            int status = bat.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            charging = (status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL);
            tempTenths = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300);
        }
        return new int[]{level, charging ? 1 : 0, tempTenths};
    }

    public static PendingIntent openAppPendingIntent(Context ctx, int reqCode) {
        Intent i = new Intent(ctx, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, reqCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static PendingIntent refreshWeatherPendingIntent(Context ctx, int reqCode) {
        Intent i = new Intent(ctx, WidgetSystemReceiver.class);
        i.setAction(ACTION_REFRESH_WEATHER);
        return PendingIntent.getBroadcast(ctx, reqCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void scheduleAlarms(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        // 1. Midnight date refresh (updates white date square & combo text right at 00:00!)
        Calendar mid = Calendar.getInstance();
        mid.add(Calendar.DAY_OF_YEAR, 1);
        mid.set(Calendar.HOUR_OF_DAY, 0);
        mid.set(Calendar.MINUTE, 0);
        mid.set(Calendar.SECOND, 5);
        mid.set(Calendar.MILLISECOND, 0);
        PendingIntent midPi = PendingIntent.getBroadcast(ctx, 701,
                new Intent(ctx, WidgetSystemReceiver.class).setAction(ACTION_MIDNIGHT_DATE),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC, mid.getTimeInMillis(), midPi);
        } catch (Exception ignored) {}

        // 2. Periodic 30-min weather + battery sync
        PendingIntent wPi = PendingIntent.getBroadcast(ctx, 702,
                new Intent(ctx, WidgetSystemReceiver.class).setAction(ACTION_REFRESH_WEATHER),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            am.setInexactRepeating(AlarmManager.RTC,
                    System.currentTimeMillis() + 30 * 60 * 1000L,
                    30 * 60 * 1000L, wPi);
        } catch (Exception ignored) {}
    }
}
