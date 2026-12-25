package com.albazpro.widgets;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.Calendar;

public class GlassRenderer {

    private static Bitmap sWeatherGlass, sWeatherBezel;
    private static Bitmap sBatteryGlass, sBatteryBezel;
    private static Bitmap sRoundGlass, sRoundBezel;
    private static Bitmap sComboGlass, sComboBezel;
    private static Bitmap sSigClock;

    private static synchronized void ensureLoaded(Context ctx) {
        if (sWeatherGlass == null) {
            BitmapFactory.Options opt = new BitmapFactory.Options();
            opt.inScaled = false;
            opt.inPreferredConfig = Bitmap.Config.ARGB_8888;
            sWeatherGlass = decodeSafe(ctx, R.drawable.widget_weather_glass, opt);
            sWeatherBezel = decodeSafe(ctx, R.drawable.widget_weather_bezel, opt);
            sBatteryGlass = decodeSafe(ctx, R.drawable.widget_battery_glass, opt);
            sBatteryBezel = decodeSafe(ctx, R.drawable.widget_battery_bezel, opt);
            sRoundGlass = decodeSafe(ctx, R.drawable.widget_round_glass, opt);
            sRoundBezel = decodeSafe(ctx, R.drawable.widget_round_bezel, opt);
            sComboGlass = decodeSafe(ctx, R.drawable.widget_combo_glass, opt);
            sComboBezel = decodeSafe(ctx, R.drawable.widget_combo_bezel, opt);
            sSigClock = decodeSafe(ctx, R.drawable.widget_signature_clock, opt);
        }
    }

    private static Bitmap decodeSafe(Context ctx, int resId, BitmapFactory.Options opt) {
        return BitmapFactory.decodeResource(ctx.getResources(), resId, opt);
    }

    public static int[] getTintColor(int tintId) {
        switch (tintId) {
            case Prefs.TINT_FROST:    return new int[]{185, 212, 240}; // Ice Frost
            case Prefs.TINT_OBSIDIAN: return new int[]{24, 28, 36};    // Obsidian Dark
            case Prefs.TINT_EMERALD:  return new int[]{18, 92, 86};    // Emerald Glass
            case Prefs.TINT_AMBER:    return new int[]{96, 68, 34};    // Warm Bronze/Amber
            default:                  return new int[]{24, 54, 90};    // Classic ALBAZ Navy
        }
    }

    /**
     * Applies dynamic frosted-glass blur diffusion, tint, opacity, and diagonal crystal gloss
     * to a glass layer while keeping the metallic steel bezel 100% razor sharp on top.
     */
    private static Bitmap buildGlassAndBezel(Bitmap glassSrc, Bitmap bezelSrc, int outW, int outH, Prefs p) {
        Bitmap out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);

        float blurFrac = p.getBlur() / 100f;       // 0..1
        float opacityFrac = p.getOpacity() / 100f; // 0.22..1
        float glossFrac = p.getGloss() / 100f;     // 0..1
        int[] tint = getTintColor(p.getTint());

        // 1. Optional fast downscale-upscale blur on the glass texture itself when blur > 0
        Bitmap blurredGlass = glassSrc;
        if (blurFrac > 0.05f) {
            float scale = Math.max(0.06f, 0.45f - blurFrac * 0.37f);
            int bw = Math.max(12, Math.round(outW * scale));
            int bh = Math.max(12, Math.round(outH * scale));
            Bitmap tiny = Bitmap.createScaledBitmap(glassSrc, bw, bh, true);
            blurredGlass = Bitmap.createScaledBitmap(tiny, outW, outH, true);
            if (tiny != glassSrc && tiny != blurredGlass) tiny.recycle();
        }

        // 2. Draw glass layer with user opacity + subtle tint
        Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        int glassAlpha = Math.round(255 * (0.20f + opacityFrac * 0.80f));
        gp.setAlpha(glassAlpha);
        Rect dst = new Rect(0, 0, outW, outH);
        c.drawBitmap(blurredGlass, null, dst, gp);

        // 3. Apply frosted milky haze + tint overlay masked strictly to the glass alpha
        Bitmap fx = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas fc = new Canvas(fx);
        // Tint glaze
        int tintAlpha = Math.round((p.getTint() == Prefs.TINT_FROST ? 95 : 70) * (0.35f + blurFrac * 0.65f));
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(Color.argb(tintAlpha, tint[0], tint[1], tint[2]));
        fc.drawRect(0, 0, outW, outH, tp);

        // Frosted white diffusion sheen proportional to blur slider
        if (blurFrac > 0.02f) {
            int frostAlphaTop = Math.round(86 * blurFrac);
            int frostAlphaBot = Math.round(30 * blurFrac);
            Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
            fp.setShader(new LinearGradient(0, 0, outW, outH,
                    Color.argb(frostAlphaTop, 226, 238, 255),
                    Color.argb(frostAlphaBot, 190, 210, 235),
                    Shader.TileMode.CLAMP));
            fc.drawRect(0, 0, outW, outH, fp);

            // Subtle inner bright frosted rim glow
            Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
            rim.setShader(new RadialGradient(outW * 0.25f, outH * 0.18f, outW * 0.72f,
                    Color.argb(Math.round(58 * blurFrac), 255, 255, 255),
                    Color.TRANSPARENT, Shader.TileMode.CLAMP));
            fc.drawRect(0, 0, outW, outH, rim);
        }

        // Diagonal crystal specular highlight proportional to gloss slider
        if (glossFrac > 0.03f) {
            Path sheen = new Path();
            sheen.moveTo(0, 0);
            sheen.lineTo(outW * 0.44f, 0);
            sheen.lineTo(outW * 0.16f, outH);
            sheen.lineTo(0, outH);
            sheen.close();
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            sp.setShader(new LinearGradient(0, 0, outW * 0.42f, outH * 0.65f,
                    Color.argb(Math.round(72 * glossFrac), 255, 255, 255),
                    Color.argb(Math.round(8 * glossFrac), 255, 255, 255),
                    Shader.TileMode.CLAMP));
            fc.drawPath(sheen, sp);
        }

        // Mask FX strictly to glass silhouette
        Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        mp.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        fc.drawBitmap(glassSrc, null, dst, mp);
        c.drawBitmap(fx, 0, 0, null);
        fx.recycle();
        if (blurredGlass != glassSrc) blurredGlass.recycle();

        // 4. Composite razor-sharp brushed steel metallic bezel on top (always 100% opaque!)
        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        c.drawBitmap(bezelSrc, null, dst, bp);
        return out;
    }

    // =========================================================================
    // 1. SQUARE WEATHER WIDGET (2x2)
    // =========================================================================
    public static Bitmap renderWeatherBitmap(Context ctx, int size) {
        ensureLoaded(ctx);
        Prefs p = new Prefs(ctx);
        Bitmap bm = buildGlassAndBezel(sWeatherGlass, sWeatherBezel, size, size, p);
        Canvas c = new Canvas(bm);
        float s = size / 440f;

        // Soft inner subtle vignette card highlight for contrast
        boolean isFrost = (p.getTint() == Prefs.TINT_FROST && p.getBlur() > 55);
        int textMain = isFrost ? Color.rgb(14, 28, 48) : Color.WHITE;
        int textSub = isFrost ? Color.argb(215, 24, 48, 76) : Color.argb(215, 214, 228, 245);
        int shadowCol = isFrost ? Color.argb(55, 255, 255, 255) : Color.argb(145, 0, 10, 22);

        // City name pill at top
        Paint cityP = new Paint(Paint.ANTI_ALIAS_FLAG);
        cityP.setColor(textSub);
        cityP.setTextSize(26f * s);
        cityP.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        cityP.setTextAlign(Paint.Align.CENTER);
        cityP.setShadowLayer(4f * s, 0, 2f * s, shadowCol);
        String city = p.getCityDisplay().toUpperCase();
        if (city.length() > 14) city = city.substring(0, 13) + "…";
        c.drawText(city, size * 0.5f, 84f * s, cityP);

        // Vector weather icon in upper-left/center
        drawWeatherIcon(c, size * 0.34f, 178f * s, 56f * s, p.getWeatherCode());

        // Large temperature next to icon
        Paint tempP = new Paint(Paint.ANTI_ALIAS_FLAG);
        tempP.setColor(textMain);
        tempP.setTextSize(92f * s);
        tempP.setTypeface(Typeface.create("sans-serif-light", Typeface.BOLD));
        tempP.setTextAlign(Paint.Align.LEFT);
        tempP.setShadowLayer(8f * s, 0, 3f * s, shadowCol);
        String tempStr = p.displayTemp(p.getTempC()) + "°";
        c.drawText(tempStr, size * 0.49f, 208f * s, tempP);

        // Condition description
        Paint condP = new Paint(Paint.ANTI_ALIAS_FLAG);
        condP.setColor(textMain);
        condP.setTextSize(27f * s);
        condP.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        condP.setTextAlign(Paint.Align.CENTER);
        condP.setShadowLayer(4f * s, 0, 2f * s, shadowCol);
        c.drawText(capitalize(p.getWeatherText()), size * 0.5f, 272f * s, condP);

        // Thin divider line
        Paint divP = new Paint(Paint.ANTI_ALIAS_FLAG);
        divP.setColor(isFrost ? Color.argb(65, 18, 36, 62) : Color.argb(65, 220, 236, 255));
        divP.setStrokeWidth(1.5f * s);
        c.drawLine(78f * s, 304f * s, size - 78f * s, 304f * s, divP);

        // Bottom metrics row: H/L & Humidity
        Paint metaP = new Paint(Paint.ANTI_ALIAS_FLAG);
        metaP.setColor(textSub);
        metaP.setTextSize(23f * s);
        metaP.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        metaP.setTextAlign(Paint.Align.CENTER);
        String hiLo = "↑" + p.displayTemp(p.getTempMaxC()) + "°  ↓" + p.displayTemp(p.getTempMinC()) + "°";
        String hum = "💧" + p.getHumidity() + "%";
        c.drawText(hiLo + "   " + hum, size * 0.5f, 348f * s, metaP);

        // Tiny subtle branding
        Paint brandP = new Paint(Paint.ANTI_ALIAS_FLAG);
        brandP.setColor(isFrost ? Color.argb(120, 20, 40, 68) : Color.argb(110, 180, 204, 230));
        brandP.setTextSize(15f * s);
        brandP.setTextAlign(Paint.Align.CENTER);
        brandP.setLetterSpacing(0.18f);
        c.drawText("ALBAZ PRO", size * 0.5f, 388f * s, brandP);
        return bm;
    }

    private static void drawWeatherIcon(Canvas c, float cx, float cy, float r, int code) {
        boolean isRain = (code >= 51 && code <= 67) || (code >= 80 && code <= 82);
        boolean isStorm = (code >= 95);
        boolean isSnow = (code >= 71 && code <= 77) || code == 85 || code == 86;
        boolean isClear = (code == 0 || code == 1);
        boolean isFog = (code == 45 || code == 48);
        boolean isOvercast = (code == 3);

        // Check night time
        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        boolean night = (hr >= 19 || hr < 6);

        if (isClear) {
            if (night) {
                Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG);
                mp.setColor(Color.rgb(232, 240, 255));
                mp.setShadowLayer(r * 0.35f, 0, 0, Color.argb(130, 150, 200, 255));
                c.drawCircle(cx, cy, r * 0.62f, mp);
                Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
                cut.setColor(Color.rgb(20, 42, 70));
                c.drawCircle(cx + r * 0.28f, cy - r * 0.16f, r * 0.52f, cut);
            } else {
                Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
                glow.setShader(new RadialGradient(cx, cy, r * 0.95f,
                        Color.argb(150, 255, 206, 86), Color.TRANSPARENT, Shader.TileMode.CLAMP));
                c.drawCircle(cx, cy, r * 0.95f, glow);
                Paint sun = new Paint(Paint.ANTI_ALIAS_FLAG);
                sun.setShader(new LinearGradient(cx - r * 0.5f, cy - r * 0.5f, cx + r * 0.5f, cy + r * 0.5f,
                        Color.rgb(255, 232, 118), Color.rgb(255, 168, 42), Shader.TileMode.CLAMP));
                c.drawCircle(cx, cy, r * 0.54f, sun);
            }
            return;
        }

        // Small sun peeking for partly cloudy
        if (!isOvercast && !isStorm && !isFog && !night) {
            Paint sun = new Paint(Paint.ANTI_ALIAS_FLAG);
            sun.setShader(new LinearGradient(cx - r * 0.2f, cy - r * 0.7f, cx + r * 0.5f, cy,
                    Color.rgb(255, 232, 120), Color.rgb(255, 165, 45), Shader.TileMode.CLAMP));
            c.drawCircle(cx - r * 0.22f, cy - r * 0.26f, r * 0.36f, sun);
        }

        // Cloud body
        Paint cl = new Paint(Paint.ANTI_ALIAS_FLAG);
        cl.setShader(new LinearGradient(cx, cy - r * 0.35f, cx, cy + r * 0.42f,
                isStorm ? Color.rgb(200, 210, 224) : Color.rgb(248, 251, 255),
                isStorm ? Color.rgb(122, 138, 158) : Color.rgb(190, 206, 226),
                Shader.TileMode.CLAMP));
        cl.setShadowLayer(r * 0.16f, 0, r * 0.08f, Color.argb(95, 0, 10, 24));
        Path cp = new Path();
        float yBase = cy + r * 0.26f;
        cp.addRoundRect(new RectF(cx - r * 0.68f, cy - r * 0.08f, cx + r * 0.68f, yBase), r * 0.24f, r * 0.24f, Path.Direction.CW);
        cp.addCircle(cx - r * 0.18f, cy - r * 0.12f, r * 0.34f, Path.Direction.CW);
        cp.addCircle(cx + r * 0.22f, cy - r * 0.04f, r * 0.26f, Path.Direction.CW);
        c.drawPath(cp, cl);

        if (isRain) {
            Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
            rp.setColor(Color.rgb(106, 198, 255));
            rp.setStrokeWidth(r * 0.09f);
            rp.setStrokeCap(Paint.Cap.ROUND);
            for (int i = -1; i <= 1; i++) {
                float dx = cx + i * r * 0.28f;
                c.drawLine(dx, yBase + r * 0.12f, dx - r * 0.08f, yBase + r * 0.38f, rp);
            }
        } else if (isStorm) {
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
            bp.setColor(Color.rgb(255, 218, 72));
            Path bolt = new Path();
            bolt.moveTo(cx + r * 0.05f, yBase - r * 0.02f);
            bolt.lineTo(cx - r * 0.16f, yBase + r * 0.25f);
            bolt.lineTo(cx + r * 0.02f, yBase + r * 0.25f);
            bolt.lineTo(cx - r * 0.10f, yBase + r * 0.50f);
            bolt.lineTo(cx + r * 0.20f, yBase + r * 0.18f);
            bolt.lineTo(cx + r * 0.02f, yBase + r * 0.18f);
            bolt.close();
            c.drawPath(bolt, bp);
        } else if (isSnow) {
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            sp.setColor(Color.WHITE);
            for (int i = -1; i <= 1; i++) {
                c.drawCircle(cx + i * r * 0.28f, yBase + r * 0.24f, r * 0.08f, sp);
            }
        } else if (isFog) {
            Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
            fp.setColor(Color.argb(190, 222, 234, 246));
            fp.setStrokeWidth(r * 0.08f);
            fp.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(cx - r * 0.48f, yBase + r * 0.14f, cx + r * 0.48f, yBase + r * 0.14f, fp);
            c.drawLine(cx - r * 0.34f, yBase + r * 0.30f, cx + r * 0.38f, yBase + r * 0.30f, fp);
        }
    }

    // =========================================================================
    // 2. HEPTAGON BATTERY WIDGET (2x2) — Exact 7-sided glowing gauge!
    // =========================================================================
    public static Bitmap renderBatteryBitmap(Context ctx, int size, int level, boolean charging, float tempC) {
        ensureLoaded(ctx);
        Prefs p = new Prefs(ctx);
        Bitmap bm = buildGlassAndBezel(sBatteryGlass, sBatteryBezel, size, size, p);
        Canvas c = new Canvas(bm);
        float s = size / 640f;

        // Exact heptagon center & inner radius measured from user's frame!
        float cx = 320f * s;
        float cy = 335.3f * s;
        float rOuter = 250f * s;

        int gaugeColor;
        if (charging) {
            gaugeColor = Color.rgb(74, 210, 255); // Electric cyan
        } else if (level >= 50) {
            gaugeColor = Color.rgb(52, 224, 152); // Emerald
        } else if (level >= 20) {
            gaugeColor = Color.rgb(255, 194, 72); // Amber
        } else {
            gaugeColor = Color.rgb(255, 88, 92);  // Coral red
        }

        // Build closed 7-sided heptagon track path starting from top vertex (-90 deg)
        Path hepTrack = new Path();
        float[] vx = new float[8];
        float[] vy = new float[8];
        for (int i = 0; i <= 7; i++) {
            double ang = -Math.PI / 2.0 + (i % 7) * (2.0 * Math.PI / 7.0);
            vx[i] = cx + (float) Math.cos(ang) * rOuter;
            vy[i] = cy + (float) Math.sin(ang) * rOuter;
            if (i == 0) hepTrack.moveTo(vx[i], vy[i]);
            else hepTrack.lineTo(vx[i], vy[i]);
        }

        // Background track
        Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackP.setStyle(Paint.Style.STROKE);
        trackP.setStrokeWidth(16f * s);
        trackP.setStrokeJoin(Paint.Join.ROUND);
        trackP.setStrokeCap(Paint.Cap.ROUND);
        trackP.setColor(Color.argb(55, 210, 228, 248));
        c.drawPath(hepTrack, trackP);

        // Partial progress heptagon path along exact 7 sides!
        float frac = Math.max(0f, Math.min(1f, level / 100f));
        if (frac > 0.005f) {
            float totalSegs = frac * 7f;
            int fullSegs = (int) totalSegs;
            float rem = totalSegs - fullSegs;
            Path prog = new Path();
            prog.moveTo(vx[0], vy[0]);
            for (int i = 0; i < Math.min(7, fullSegs); i++) {
                prog.lineTo(vx[i + 1], vy[i + 1]);
            }
            if (fullSegs < 7 && rem > 0.001f) {
                float px = vx[fullSegs] + (vx[fullSegs + 1] - vx[fullSegs]) * rem;
                float py = vy[fullSegs] + (vy[fullSegs + 1] - vy[fullSegs]) * rem;
                prog.lineTo(px, py);
            }

            // Outer glow halo
            Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
            glowP.setStyle(Paint.Style.STROKE);
            glowP.setStrokeWidth(26f * s);
            glowP.setStrokeJoin(Paint.Join.ROUND);
            glowP.setStrokeCap(Paint.Cap.ROUND);
            glowP.setColor(Color.argb(90, Color.red(gaugeColor), Color.green(gaugeColor), Color.blue(gaugeColor)));
            glowP.setMaskFilter(new BlurMaskFilter(12f * s, BlurMaskFilter.Blur.NORMAL));
            c.drawPath(prog, glowP);

            // Crisp active gauge line
            Paint actP = new Paint(Paint.ANTI_ALIAS_FLAG);
            actP.setStyle(Paint.Style.STROKE);
            actP.setStrokeWidth(15f * s);
            actP.setStrokeJoin(Paint.Join.ROUND);
            actP.setStrokeCap(Paint.Cap.ROUND);
            actP.setColor(gaugeColor);
            c.drawPath(prog, actP);
        }

        boolean isFrost = (p.getTint() == Prefs.TINT_FROST && p.getBlur() > 55);
        int textMain = isFrost ? Color.rgb(14, 28, 48) : Color.WHITE;
        int textSub = isFrost ? Color.argb(210, 22, 42, 68) : Color.argb(215, 206, 224, 244);

        // Top charging bolt OR battery label
        if (charging) {
            Path bolt = new Path();
            float bx = cx, by = cy - 110f * s;
            bolt.moveTo(bx + 8f * s, by - 28f * s);
            bolt.lineTo(bx - 16f * s, by + 4f * s);
            bolt.lineTo(bx + 2f * s, by + 4f * s);
            bolt.lineTo(bx - 8f * s, by + 32f * s);
            bolt.lineTo(bx + 18f * s, by - 4f * s);
            bolt.lineTo(bx, by - 4f * s);
            bolt.close();
            Paint bPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bPaint.setColor(gaugeColor);
            bPaint.setShadowLayer(10f * s, 0, 0, gaugeColor);
            c.drawPath(bolt, bPaint);
        } else {
            Paint lbl = new Paint(Paint.ANTI_ALIAS_FLAG);
            lbl.setColor(textSub);
            lbl.setTextSize(32f * s);
            lbl.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            lbl.setTextAlign(Paint.Align.CENTER);
            c.drawText(p.isWidgetArabic() ? "البطارية" : "BATTERY", cx, cy - 88f * s, lbl);
        }

        // Giant battery percentage
        Paint pctP = new Paint(Paint.ANTI_ALIAS_FLAG);
        pctP.setColor(textMain);
        pctP.setTextSize(142f * s);
        pctP.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        pctP.setTextAlign(Paint.Align.CENTER);
        pctP.setShadowLayer(10f * s, 0, 4f * s, Color.argb(130, 0, 10, 24));
        c.drawText(String.valueOf(level), cx - 10f * s, cy + 44f * s, pctP);

        // '%' sign right next to percentage
        Paint signP = new Paint(Paint.ANTI_ALIAS_FLAG);
        signP.setColor(gaugeColor);
        signP.setTextSize(50f * s);
        signP.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        float numW = pctP.measureText(String.valueOf(level));
        c.drawText("%", cx - 8f * s + numW * 0.52f, cy - 16f * s, signP);

        // Status text below
        String status;
        if (charging) status = (level >= 100) ? (p.isWidgetArabic() ? "مكتمل الشحن" : "FULL CHARGE") : (p.isWidgetArabic() ? "جاري الشحن" : "CHARGING");
        else if (level <= 20) status = p.isWidgetArabic() ? "منخفضة" : "LOW POWER";
        else status = String.format("%.1f°C", tempC);

        Paint stP = new Paint(Paint.ANTI_ALIAS_FLAG);
        stP.setColor(charging ? gaugeColor : textSub);
        stP.setTextSize(34f * s);
        stP.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        stP.setTextAlign(Paint.Align.CENTER);
        c.drawText(status, cx, cy + 114f * s, stP);

        // Tiny subtle ALBAZ PRO footer
        Paint brP = new Paint(Paint.ANTI_ALIAS_FLAG);
        brP.setColor(isFrost ? Color.argb(115, 20, 40, 68) : Color.argb(115, 180, 204, 230));
        brP.setTextSize(20f * s);
        brP.setTextAlign(Paint.Align.CENTER);
        brP.setLetterSpacing(0.16f);
        c.drawText("ALBAZ PRO", cx, cy + 162f * s, brP);

        return bm;
    }

    // =========================================================================
    // 3. ROUND ANALOG CLOCK DIAL (2x2) with LIVE Day Number in white square!
    // =========================================================================
    public static Bitmap renderRoundClockDial(Context ctx, int size) {
        ensureLoaded(ctx);
        Prefs p = new Prefs(ctx);
        Bitmap bm = buildGlassAndBezel(sRoundGlass, sRoundBezel, size, size, p);
        Canvas c = new Canvas(bm);
        float s = size / 640f;

        // Exact white square date box center in 640px coordinates: (470, 320), box=(438,291)-(502,349)
        int day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
        Paint dp = new Paint(Paint.ANTI_ALIAS_FLAG);
        dp.setColor(Color.rgb(16, 26, 40));
        dp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        dp.setTextAlign(Paint.Align.CENTER);
        dp.setTextSize((day >= 10 ? 38f : 42f) * s);
        Paint.FontMetrics fm = dp.getFontMetrics();
        float textY = 320f * s - (fm.ascent + fm.descent) / 2f;
        c.drawText(String.valueOf(day), 470f * s, textY, dp);
        return bm;
    }

    // =========================================================================
    // 4. WIDE RECTANGLE COMBO (4x2) — Background with live Day Number in clock!
    // =========================================================================
    public static Bitmap renderCombo4x2Bg(Context ctx, int width) {
        ensureLoaded(ctx);
        Prefs p = new Prefs(ctx);
        int height = Math.round(width * 459f / 1000f);
        Bitmap bm = buildGlassAndBezel(sComboGlass, sComboBezel, width, height, p);
        Canvas c = new Canvas(bm);
        float s = width / 1000f;

        // Exact black clock rounded date window center in 1000x459 space: (320, 234)
        int day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
        Paint dp = new Paint(Paint.ANTI_ALIAS_FLAG);
        dp.setColor(Color.WHITE);
        dp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        dp.setTextAlign(Paint.Align.CENTER);
        dp.setTextSize((day >= 10 ? 30f : 32f) * s);
        Paint.FontMetrics fm = dp.getFontMetrics();
        float textY = 234f * s - (fm.ascent + fm.descent) / 2f;
        c.drawText(String.valueOf(day), 320f * s, textY, dp);
        return bm;
    }

    // =========================================================================
    // 5. BONUS: ALBAZ PRO Signature Square Clock (2x2)
    // =========================================================================
    public static Bitmap renderSignatureClock(Context ctx, int size) {
        ensureLoaded(ctx);
        Prefs p = new Prefs(ctx);
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        bp.setAlpha(Math.round(255 * (0.45f + (p.getOpacity() / 100f) * 0.55f)));
        c.drawBitmap(sSigClock, null, new Rect(0, 0, size, size), bp);
        return out;
    }

    public static String capitalize(String str) {
        if (str == null || str.isEmpty()) return "";
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    public static String dayToWords(int day, boolean arabic) {
        if (arabic) return "اليوم " + day;
        String[] ones = {"", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
                "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
                "Seventeen", "Eighteen", "Nineteen"};
        String[] tens = {"", "", "Twenty", "Thirty"};
        if (day < 20) return ones[Math.max(0, day)];
        int t = day / 10;
        int o = day % 10;
        return o == 0 ? tens[t] : tens[t] + " " + ones[o];
    }

    public static String getDayOfWeekName(int calDow, boolean arabic) {
        if (arabic) {
            String[] ar = {"", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
            return ar[calDow];
        }
        String[] en = {"", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};
        return en[calDow];
    }

    public static String getMonthName(int calMonth, boolean arabic) {
        if (arabic) {
            String[] ar = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
                    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
            return ar[calMonth];
        }
        String[] en = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        return en[calMonth];
    }
}
