package com.albazpro.widgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.widget.RemoteViews;

public class WeatherWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateWidgets(context, appWidgetManager, appWidgetIds);
        WidgetUpdater.scheduleAlarms(context);
        // Fetch fresh weather if older than 20 minutes
        Prefs p = new Prefs(context);
        if (System.currentTimeMillis() - p.getWeatherUpdated() > 20 * 60 * 1000L) {
            WeatherFetcher.fetchAsync(context, null);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent != null ? intent.getAction() : "";
        if (WidgetUpdater.ACTION_REFRESH_WEATHER.equals(action)) {
            WeatherFetcher.fetchAsync(context, null);
        } else if (WidgetUpdater.ACTION_UPDATE_ALL.equals(action)) {
            WidgetUpdater.updateAll(context);
        }
    }

    public static void updateWidgets(Context ctx, AppWidgetManager awm, int[] ids) {
        Bitmap bmp = GlassRenderer.renderWeatherBitmap(ctx, 440);
        for (int id : ids) {
            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_image_only);
            rv.setImageViewBitmap(R.id.widget_image, bmp);
            rv.setOnClickPendingIntent(R.id.widget_root, WidgetUpdater.openAppPendingIntent(ctx, 101));
            awm.updateAppWidget(id, rv);
        }
    }
}
