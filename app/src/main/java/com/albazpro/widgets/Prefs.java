package com.albazpro.widgets;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    public static final String PREF_NAME = "albaz_pro_prefs";

    public static final String KEY_BLUR = "blur_intensity";       // 0..100
    public static final String KEY_OPACITY = "glass_opacity";     // 25..100
    public static final String KEY_GLOSS = "glass_gloss";         // 0..100
    public static final String KEY_TINT = "glass_tint";           // 0=Navy, 1=Ice Frost, 2=Obsidian, 3=Emerald, 4=Amber
    public static final String KEY_USE_24H = "use_24h";
    public static final String KEY_USE_F = "use_fahrenheit";
    public static final String KEY_WIDGET_AR = "widget_arabic";
    public static final String KEY_CITY = "city_name";
    public static final String KEY_CITY_AR = "city_name_ar";
    public static final String KEY_LAT = "lat";
    public static final String KEY_LON = "lon";

    public static final String KEY_TEMP_C = "temp_c";
    public static final String KEY_TEMP_MIN_C = "temp_min_c";
    public static final String KEY_TEMP_MAX_C = "temp_max_c";
    public static final String KEY_HUMIDITY = "humidity";
    public static final String KEY_WIND_KMH = "wind_kmh";
    public static final String KEY_WEATHER_CODE = "weather_code";
    public static final String KEY_WEATHER_EN = "weather_en";
    public static final String KEY_WEATHER_AR = "weather_ar";
    public static final String KEY_WEATHER_UPDATED = "weather_updated";

    public static final int TINT_NAVY = 0;
    public static final int TINT_FROST = 1;
    public static final int TINT_OBSIDIAN = 2;
    public static final int TINT_EMERALD = 3;
    public static final int TINT_AMBER = 4;

    private final SharedPreferences sp;

    public Prefs(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public int getBlur() { return sp.getInt(KEY_BLUR, 38); }
    public void setBlur(int v) { sp.edit().putInt(KEY_BLUR, clamp(v, 0, 100)).apply(); }

    public int getOpacity() { return sp.getInt(KEY_OPACITY, 78); }
    public void setOpacity(int v) { sp.edit().putInt(KEY_OPACITY, clamp(v, 22, 100)).apply(); }

    public int getGloss() { return sp.getInt(KEY_GLOSS, 62); }
    public void setGloss(int v) { sp.edit().putInt(KEY_GLOSS, clamp(v, 0, 100)).apply(); }

    public int getTint() { return sp.getInt(KEY_TINT, TINT_NAVY); }
    public void setTint(int v) { sp.edit().putInt(KEY_TINT, clamp(v, 0, 4)).apply(); }

    public boolean isUse24h() { return sp.getBoolean(KEY_USE_24H, false); }
    public void setUse24h(boolean v) { sp.edit().putBoolean(KEY_USE_24H, v).apply(); }

    public boolean isUseFahrenheit() { return sp.getBoolean(KEY_USE_F, false); }
    public void setUseFahrenheit(boolean v) { sp.edit().putBoolean(KEY_USE_F, v).apply(); }

    public boolean isWidgetArabic() { return sp.getBoolean(KEY_WIDGET_AR, false); }
    public void setWidgetArabic(boolean v) { sp.edit().putBoolean(KEY_WIDGET_AR, v).apply(); }

    public String getCity() { return sp.getString(KEY_CITY, "Tripoli"); }
    public String getCityAr() { return sp.getString(KEY_CITY_AR, "طرابلس"); }
    public double getLat() { return Double.longBitsToDouble(sp.getLong(KEY_LAT, Double.doubleToRawLongBits(32.8872))); }
    public double getLon() { return Double.longBitsToDouble(sp.getLong(KEY_LON, Double.doubleToRawLongBits(13.1913))); }

    public void setLocation(String city, String cityAr, double lat, double lon) {
        sp.edit()
            .putString(KEY_CITY, city)
            .putString(KEY_CITY_AR, cityAr)
            .putLong(KEY_LAT, Double.doubleToRawLongBits(lat))
            .putLong(KEY_LON, Double.doubleToRawLongBits(lon))
            .apply();
    }

    public float getTempC() { return sp.getFloat(KEY_TEMP_C, 21.0f); }
    public float getTempMinC() { return sp.getFloat(KEY_TEMP_MIN_C, 15.0f); }
    public float getTempMaxC() { return sp.getFloat(KEY_TEMP_MAX_C, 24.0f); }
    public int getHumidity() { return sp.getInt(KEY_HUMIDITY, 58); }
    public float getWindKmh() { return sp.getFloat(KEY_WIND_KMH, 14.0f); }
    public int getWeatherCode() { return sp.getInt(KEY_WEATHER_CODE, 2); }
    public String getWeatherEn() { return sp.getString(KEY_WEATHER_EN, "scattered clouds"); }
    public String getWeatherAr() { return sp.getString(KEY_WEATHER_AR, "سحب متفرقة"); }
    public long getWeatherUpdated() { return sp.getLong(KEY_WEATHER_UPDATED, 0L); }

    public void setWeather(float tempC, float minC, float maxC, int humidity, float windKmh, int code, String en, String ar) {
        sp.edit()
            .putFloat(KEY_TEMP_C, tempC)
            .putFloat(KEY_TEMP_MIN_C, minC)
            .putFloat(KEY_TEMP_MAX_C, maxC)
            .putInt(KEY_HUMIDITY, humidity)
            .putFloat(KEY_WIND_KMH, windKmh)
            .putInt(KEY_WEATHER_CODE, code)
            .putString(KEY_WEATHER_EN, en)
            .putString(KEY_WEATHER_AR, ar)
            .putLong(KEY_WEATHER_UPDATED, System.currentTimeMillis())
            .apply();
    }

    public int displayTemp(float c) {
        return Math.round(isUseFahrenheit() ? (c * 9f / 5f + 32f) : c);
    }

    public String tempUnit() {
        return isUseFahrenheit() ? "°F" : "°C";
    }

    public String getWeatherText() {
        return isWidgetArabic() ? getWeatherAr() : getWeatherEn();
    }

    public String getCityDisplay() {
        return isWidgetArabic() ? getCityAr() : getCity();
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
