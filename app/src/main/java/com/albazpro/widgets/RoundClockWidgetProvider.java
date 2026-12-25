package com.albazpro.widgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.widget.RemoteViews;

public class RoundClockWidgetProvider extends AppWidgetProvider {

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
        Bitmap dialBmp = GlassRenderer.renderRoundClockDial(ctx, 440);
        for (int id : ids) {
            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_round_clock);
            rv.setImageViewBitmap(R.id.round_dial_bg, dialBmp);
            rv.setOnClickPendingIntent(R.id.widget_root, WidgetUpdater.openAppPendingIntent(ctx, 103));
            awm.updateAppWidget(id, rv);
        }
    }
}
