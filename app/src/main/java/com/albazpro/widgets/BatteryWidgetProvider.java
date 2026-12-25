package com.albazpro.widgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.widget.RemoteViews;

public class BatteryWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateWidgets(context, appWidgetManager, appWidgetIds);
        WidgetUpdater.scheduleAlarms(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        WidgetUpdater.updateAll(context);
    }

    public static void updateWidgets(Context ctx, AppWidgetManager awm, int[] ids) {
        int[] bat = WidgetUpdater.getBatteryInfo(ctx);
        int level = bat[0];
        boolean charging = bat[1] == 1;
        float tempC = bat[2] / 10f;
        Bitmap bmp = GlassRenderer.renderBatteryBitmap(ctx, 440, level, charging, tempC);
        for (int id : ids) {
            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_image_only);
            rv.setImageViewBitmap(R.id.widget_image, bmp);
            rv.setOnClickPendingIntent(R.id.widget_root, WidgetUpdater.openAppPendingIntent(ctx, 102));
            awm.updateAppWidget(id, rv);
        }
    }
}
