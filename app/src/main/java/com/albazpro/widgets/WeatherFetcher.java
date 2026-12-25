package com.albazpro.widgets;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WeatherFetcher {
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Callback {
        void onDone(boolean success, String message);
    }

    public static void fetchAsync(final Context ctx, final Callback cb) {
        final Context appCtx = ctx.getApplicationContext();
        EXEC.execute(() -> {
            Prefs p = new Prefs(appCtx);
            double lat = p.getLat();
            double lon = p.getLon();
            String urlStr = "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                    + "&longitude=" + lon
                    + "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m"
                    + "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1";
            try {
                String json = httpGet(urlStr);
                JSONObject root = new JSONObject(json);
                JSONObject cur = root.getJSONObject("current");
                float tempC = (float) cur.getDouble("temperature_2m");
                int hum = cur.getInt("relative_humidity_2m");
                int code = cur.getInt("weather_code");
                float wind = (float) cur.getDouble("wind_speed_10m");

                float minC = tempC - 3f;
                float maxC = tempC + 3f;
                if (root.has("daily")) {
                    JSONObject daily = root.getJSONObject("daily");
                    JSONArray mins = daily.optJSONArray("temperature_2m_min");
                    JSONArray maxs = daily.optJSONArray("temperature_2m_max");
                    if (mins != null && mins.length() > 0) minC = (float) mins.getDouble(0);
                    if (maxs != null && maxs.length() > 0) maxC = (float) maxs.getDouble(0);
                }
                String[] desc = mapWmo(code);
                p.setWeather(tempC, minC, maxC, hum, wind, code, desc[0], desc[1]);
                WidgetUpdater.updateAll(appCtx);
                if (cb != null) MAIN.post(() -> cb.onDone(true, desc[1]));
            } catch (Exception e) {
                if (cb != null) MAIN.post(() -> cb.onDone(false, e.getMessage()));
            }
        });
    }

    public static void searchCityAndFetchAsync(final Context ctx, final String query, final Callback cb) {
        final Context appCtx = ctx.getApplicationContext();
        EXEC.execute(() -> {
            try {
                String encoded = URLEncoder.encode(query.trim(), "UTF-8");
                String geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=" + encoded + "&count=1&language=en&format=json";
                String json = httpGet(geoUrl);
                JSONObject root = new JSONObject(json);
                JSONArray results = root.optJSONArray("results");
                if (results == null || results.length() == 0) {
                    if (cb != null) MAIN.post(() -> cb.onDone(false, "لم يتم العثور على المدينة"));
                    return;
                }
                JSONObject place = results.getJSONObject(0);
                String nameEn = place.getString("name");
                double lat = place.getDouble("latitude");
                double lon = place.getDouble("longitude");

                // Fetch Arabic name if available
                String nameAr = nameEn;
                try {
                    String arUrl = "https://geocoding-api.open-meteo.com/v1/search?name=" + encoded + "&count=1&language=ar&format=json";
                    JSONObject arRoot = new JSONObject(httpGet(arUrl));
                    JSONArray arRes = arRoot.optJSONArray("results");
                    if (arRes != null && arRes.length() > 0) {
                        nameAr = arRes.getJSONObject(0).optString("name", nameEn);
                    }
                } catch (Exception ignored) {}

                Prefs p = new Prefs(appCtx);
                p.setLocation(nameEn, nameAr, lat, lon);
                fetchAsync(appCtx, cb);
            } catch (Exception e) {
                if (cb != null) MAIN.post(() -> cb.onDone(false, "تعذر الاتصال بخدمة الطقس"));
            }
        });
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "ALBAZ-PRO-Widgets/1.0");
            int code = conn.getResponseCode();
            if (code != 200) throw new RuntimeException("HTTP " + code);
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return sb.toString();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static String[] mapWmo(int code) {
        switch (code) {
            case 0: return new String[]{"clear sky", "سماء صافية"};
            case 1: return new String[]{"mainly clear", "صافٍ غالباً"};
            case 2: return new String[]{"scattered clouds", "سحب متفرقة"};
            case 3: return new String[]{"overcast clouds", "غائم كلياً"};
            case 45:
            case 48: return new String[]{"misty fog", "ضباب خفيف"};
            case 51:
            case 53:
            case 55: return new String[]{"light drizzle", "رذاذ خفيف"};
            case 56:
            case 57: return new String[]{"freezing drizzle", "رذاذ بارد"};
            case 61:
            case 63: return new String[]{"moderate rain", "أمطار متوسطة"};
            case 65: return new String[]{"heavy rain", "أمطار غزيرة"};
            case 66:
            case 67: return new String[]{"freezing rain", "أمطار متجمدة"};
            case 71:
            case 73:
            case 75:
            case 77: return new String[]{"snow fall", "تساقط ثلوج"};
            case 80:
            case 81:
            case 82: return new String[]{"rain showers", "زخات مطر"};
            case 85:
            case 86: return new String[]{"snow showers", "زخات ثلج"};
            case 95:
            case 96:
            case 99: return new String[]{"thunderstorm", "عاصفة رعدية"};
            default: return new String[]{"partly cloudy", "غائم جزئياً"};
        }
    }
}
