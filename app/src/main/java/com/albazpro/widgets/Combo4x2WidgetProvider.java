package com.albazpro.widgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.widget.RemoteViews;

import java.util.Calendar;

public class Combo4x2WidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateWidgets(context, appWidgetManager, appWidgetIds);
        WidgetUpdater.scheduleAlarms(context);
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
        } else {
            WidgetUpdater.updateAll(context);
        }
    }

    public static void updateWidgets(Context ctx, AppWidgetManager awm, int[] ids) {
        Prefs p = new Prefs(ctx);
        boolean ar = p.isWidgetArabic();
        boolean use24 = p.isUse24h();

        // Render background scaled nicely to stay well below RemoteViews Binder memory limit
        Bitmap bg = GlassRenderer.renderCombo4x2Bg(ctx, 680);

        Calendar cal = Calendar.getInstance();
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        int month = cal.get(Calendar.MONTH);

        String weatherTxt = p.getWeatherText();
        String dowTxt = GlassRenderer.getDayOfWeekName(dow, ar);
        String dayWords = GlassRenderer.dayToWords(day, ar);
        String monthTxt = GlassRenderer.getMonthName(month, ar);

        String hourFmt = use24 ? "HH" : "hh";
        String minFmt = "mm";

        for (int id : ids) {
            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_combo_4x2);
            rv.setImageViewBitmap(R.id.combo_bg_img, bg);
            rv.setTextViewText(R.id.combo_weather_txt, weatherTxt);
            rv.setTextViewText(R.id.combo_dow_txt, dowTxt);
            rv.setTextViewText(R.id.combo_day_words, dayWords);
            rv.setTextViewText(R.id.combo_month_txt, monthTxt);
            rv.setCharSequence(R.id.combo_hour_clock, "setFormat12Hour", hourFmt);
            rv.setCharSequence(R.id.combo_hour_clock, "setFormat24Hour", hourFmt);
            rv.setCharSequence(R.id.combo_min_clock, "setFormat12Hour", minFmt);
            rv.setCharSequence(R.id.combo_min_clock, "setFormat24Hour", minFmt);
            rv.setOnClickPendingIntent(R.id.widget_root, WidgetUpdater.openAppPendingIntent(ctx, 104));
            awm.updateAppWidget(id, rv);
        }
    }
}
