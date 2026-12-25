package com.albazpro.widgets;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_LOC = 501;

    private Prefs prefs;
    private ImageView pvWeather, pvBattery, pvRound, pvCombo;
    private TextView txtBlurVal, txtOpacityVal, txtGlossVal, txtWeatherStatus;
    private FrameLayout previewStage;
    private int selectedBg = 0;
    private TextView[] tintViews = new TextView[5];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        WidgetUpdater.scheduleAlarms(this);

        // Force crisp Arabic RTL UI for the companion studio
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#060D17"));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(36));
        scroll.addView(root);

        // ---------------- HEADER ----------------
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4), dp(4), dp(4), dp(16));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams lpLogo = new LinearLayout.LayoutParams(dp(56), dp(56));
        lpLogo.setMarginEnd(dp(12));
        header.addView(logo, lpLogo);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("ALBAZ PRO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setLetterSpacing(0.08f);
        titleBox.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("استوديو الودجت الزجاجية الفاخرة");
        subtitle.setTextColor(Color.parseColor("#90B4D8"));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        titleBox.addView(subtitle);
        header.addView(titleBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView badge = makePill("LIVE", "#183B5E", "#6CC2FF");
        header.addView(badge);
        root.addView(header);

        // ---------------- LIVE PREVIEW STAGE ----------------
        previewStage = new FrameLayout(this);
        previewStage.setPadding(dp(10), dp(14), dp(10), dp(14));
        applyStageWallpaper(selectedBg);

        LinearLayout stageCol = new LinearLayout(this);
        stageCol.setOrientation(LinearLayout.VERTICAL);
        stageCol.setGravity(Gravity.CENTER_HORIZONTAL);

        // Row 1: Weather (2x2) + Battery (2x2) + Round Clock (2x2)
        LinearLayout rowTop = new LinearLayout(this);
        rowTop.setOrientation(LinearLayout.HORIZONTAL);
        rowTop.setGravity(Gravity.CENTER);
        rowTop.setPadding(0, 0, 0, dp(10));

        pvWeather = new ImageView(this);
        pvWeather.setScaleType(ImageView.ScaleType.FIT_CENTER);
        rowTop.addView(pvWeather, new LinearLayout.LayoutParams(0, dp(104), 1f));

        pvBattery = new ImageView(this);
        pvBattery.setScaleType(ImageView.ScaleType.FIT_CENTER);
        rowTop.addView(pvBattery, new LinearLayout.LayoutParams(0, dp(104), 1f));

        pvRound = new ImageView(this);
        pvRound.setScaleType(ImageView.ScaleType.FIT_CENTER);
        rowTop.addView(pvRound, new LinearLayout.LayoutParams(0, dp(104), 1f));
        stageCol.addView(rowTop, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Row 2: Wide 4x2 Combo preview
        pvCombo = new ImageView(this);
        pvCombo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        stageCol.addView(pvCombo, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(128)));

        // Wallpaper test switcher strip
        LinearLayout bgBar = new LinearLayout(this);
        bgBar.setOrientation(LinearLayout.HORIZONTAL);
        bgBar.setGravity(Gravity.CENTER);
        bgBar.setPadding(0, dp(10), 0, 0);
        String[] bgNames = {"أزرق محيطي", "سديم أرجواني", "رمال ذهبية", "داكن فاخر"};
        for (int i = 0; i < bgNames.length; i++) {
            final int idx = i;
            TextView ch = makePill(bgNames[i], "#5008121E", "#E6F0FA");
            ch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            ch.setPadding(dp(9), dp(4), dp(9), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(3), 0, dp(3), 0);
            ch.setOnClickListener(v -> {
                selectedBg = idx;
                applyStageWallpaper(idx);
            });
            bgBar.addView(ch, lp);
        }
        stageCol.addView(bgBar);

        previewStage.addView(stageCol);
        LinearLayout.LayoutParams stageLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stageLp.setMargins(0, 0, 0, dp(14));
        root.addView(previewStage, stageLp);

        // ---------------- BLUR & GLASS CONTROLS CARD ----------------
        LinearLayout glassCard = makeCard();
        glassCard.addView(makeSectionTitle("التحكم في البلور والزجاج"));

        // Blur intensity slider
        txtBlurVal = new TextView(this);
        glassCard.addView(makeSliderRow("درجة البلور (Frost Blur)", prefs.getBlur(), txtBlurVal, (val, fromDone) -> {
            prefs.setBlur(val);
            txtBlurVal.setText(val + "%");
            refreshPreviews();
            if (fromDone) WidgetUpdater.updateAll(this);
        }));

        // Glass opacity / translucency slider
        txtOpacityVal = new TextView(this);
        glassCard.addView(makeSliderRow("كثافة الزجاج / الشفافية", prefs.getOpacity(), txtOpacityVal, (val, fromDone) -> {
            int clamped = Math.max(22, val);
            prefs.setOpacity(clamped);
            txtOpacityVal.setText(clamped + "%");
            refreshPreviews();
            if (fromDone) WidgetUpdater.updateAll(this);
        }));

        // Crystal gloss slider
        txtGlossVal = new TextView(this);
        glassCard.addView(makeSliderRow("لمعة الكريستال (Specular)", prefs.getGloss(), txtGlossVal, (val, fromDone) -> {
            prefs.setGloss(val);
            txtGlossVal.setText(val + "%");
            refreshPreviews();
            if (fromDone) WidgetUpdater.updateAll(this);
        }));

        // Tint swatches
        TextView tintLbl = new TextView(this);
        tintLbl.setText("لون الزجاج");
        tintLbl.setTextColor(Color.parseColor("#C6D8EC"));
        tintLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tintLbl.setPadding(0, dp(10), 0, dp(6));
        glassCard.addView(tintLbl);

        HorizontalScrollView tintScroll = new HorizontalScrollView(this);
        tintScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tintRow = new LinearLayout(this);
        tintRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] tintLabels = {"كحلي كلاسيكي", "ثلجي شفاف", "أوبسيديان", "زمردي", "برونزي"};
        String[] tintHex = {"#1E4674", "#98BEE0", "#222731", "#146B62", "#755228"};
        for (int i = 0; i < tintLabels.length; i++) {
            final int id = i;
            TextView tv = makePill(tintLabels[i], tintHex[i], "#FFFFFF");
            tv.setPadding(dp(12), dp(7), dp(12), dp(7));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(dp(8));
            tv.setOnClickListener(v -> {
                prefs.setTint(id);
                updateTintSelection();
                refreshPreviews();
                WidgetUpdater.updateAll(this);
            });
            tintViews[i] = tv;
            tintRow.addView(tv, lp);
        }
        tintScroll.addView(tintRow);
        glassCard.addView(tintScroll);
        updateTintSelection();

        Button btnApply = makePrimaryButton("تطبيق الإعدادات على جميع الودجت");
        LinearLayout.LayoutParams applyLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        applyLp.setMargins(0, dp(14), 0, 0);
        btnApply.setOnClickListener(v -> {
            WidgetUpdater.updateAll(this);
            Toast.makeText(this, "تم تحديث جميع الودجت على الشاشة الرئيسية ✨", Toast.LENGTH_SHORT).show();
        });
        glassCard.addView(btnApply, applyLp);
        root.addView(glassCard);

        // ---------------- ADD WIDGETS GALLERY ----------------
        LinearLayout galleryCard = makeCard();
        galleryCard.addView(makeSectionTitle("إضافة الودجت إلى الشاشة الرئيسية"));

        galleryCard.addView(makeWidgetRow(
                "الطقس الزجاجي (المربع)",
                "الحجم 2×2 • طقس مباشر من مدينتك أو GPS",
                WeatherWidgetProvider.class,
                R.drawable.widget_weather_full));

        galleryCard.addView(makeWidgetRow(
                "شحن البطارية (سباعي الأضلاع)",
                "الحجم 2×2 • مؤشر سباعي حي ونسبة الشحن والحرارة",
                BatteryWidgetProvider.class,
                R.drawable.widget_battery_full));

        galleryCard.addView(makeWidgetRow(
                "الساعة الدائرية بالتاريخ",
                "الحجم 2×2 • عقارب حقيقية + رقم اليوم داخل المربع الأبيض",
                RoundClockWidgetProvider.class,
                R.drawable.widget_round_clock_dial));

        galleryCard.addView(makeWidgetRow(
                "الساعة والوقت والتاريخ والطقس",
                "الحجم 4×2 • مستطيل فاخر متكامل كما صممته تماماً",
                Combo4x2WidgetProvider.class,
                R.drawable.widget_combo_preview));

        galleryCard.addView(makeWidgetRow(
                "ساعة ALBAZ PRO الملكية",
                "الحجم 2×2 • تصميم الشعار الفاخر كأداة إضافية",
                SignatureClockWidgetProvider.class,
                R.drawable.widget_signature_clock));

        TextView tip = new TextView(this);
        tip.setText("ملاحظة: يمكنك أيضاً إضافة أي ودجت يدوياً بالضغط المطوّل على الشاشة الرئيسية ثم اختيار «الأدوات / Widgets» ← «ALBAZ PRO».");
        tip.setTextColor(Color.parseColor("#8FAAC6"));
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tip.setPadding(dp(2), dp(8), dp(2), 0);
        galleryCard.addView(tip);
        root.addView(galleryCard);

        // ---------------- WEATHER & CLOCK SETTINGS CARD ----------------
        LinearLayout cfgCard = makeCard();
        cfgCard.addView(makeSectionTitle("إعدادات الطقس والوقت"));

        txtWeatherStatus = new TextView(this);
        txtWeatherStatus.setTextColor(Color.parseColor("#7BC4FF"));
        txtWeatherStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        txtWeatherStatus.setPadding(0, 0, 0, dp(8));
        updateWeatherStatusText();
        cfgCard.addView(txtWeatherStatus);

        LinearLayout cityRow = new LinearLayout(this);
        cityRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText edtCity = new EditText(this);
        edtCity.setHint("اكتب اسم المدينة (مثال: Tripoli أو Benghazi)");
        edtCity.setHintTextColor(Color.parseColor("#6E87A3"));
        edtCity.setTextColor(Color.WHITE);
        edtCity.setInputType(InputType.TYPE_CLASS_TEXT);
        edtCity.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        GradientDrawable edBg = new GradientDrawable();
        edBg.setColor(Color.parseColor("#0B1726"));
        edBg.setCornerRadius(dp(10));
        edBg.setStroke(dp(1), Color.parseColor("#2A486B"));
        edtCity.setBackground(edBg);
        edtCity.setPadding(dp(12), dp(10), dp(12), dp(10));
        cityRow.addView(edtCity, new LinearLayout.LayoutParams(0, dp(44), 1f));

        Button btnSearch = makeSmallButton("بحث");
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(dp(74), dp(44));
        sbLp.setMarginStart(dp(8));
        btnSearch.setOnClickListener(v -> {
            String q = edtCity.getText().toString().trim();
            if (q.isEmpty()) return;
            txtWeatherStatus.setText("جاري البحث عن " + q + "...");
            WeatherFetcher.searchCityAndFetchAsync(this, q, (ok, msg) -> {
                updateWeatherStatusText();
                refreshPreviews();
                Toast.makeText(this, ok ? "تم تحديث الطقس بنجاح ✓" : ("خطأ: " + msg), Toast.LENGTH_SHORT).show();
            });
        });
        cityRow.addView(btnSearch, sbLp);
        cfgCard.addView(cityRow);

        // Quick city chips
        HorizontalScrollView qcScroll = new HorizontalScrollView(this);
        qcScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout qcRow = new LinearLayout(this);
        qcRow.setOrientation(LinearLayout.HORIZONTAL);
        qcRow.setPadding(0, dp(10), 0, dp(8));
        String[][] quickCities = {
                {"Tripoli", "طرابلس", "32.8872", "13.1913"},
                {"Benghazi", "بنغازي", "32.1194", "20.0868"},
                {"Misrata", "مصراتة", "32.3754", "15.0925"},
                {"Sabha", "سبها", "27.0377", "14.4283"},
                {"Cairo", "القاهرة", "30.0444", "31.2357"},
                {"Riyadh", "الرياض", "24.7136", "46.6753"},
                {"Dubai", "دبي", "25.2048", "55.2708"},
                {"Istanbul", "إسطنبول", "41.0082", "28.9784"}
        };
        for (String[] c : quickCities) {
            TextView chip = makePill(c[1], "#152B44", "#D8E8F8");
            chip.setPadding(dp(11), dp(6), dp(11), dp(6));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.setMarginEnd(dp(6));
            chip.setOnClickListener(v -> {
                prefs.setLocation(c[0], c[1], Double.parseDouble(c[2]), Double.parseDouble(c[3]));
                txtWeatherStatus.setText("جاري تحديث طقس " + c[1] + "...");
                WeatherFetcher.fetchAsync(this, (ok, msg) -> {
                    updateWeatherStatusText();
                    refreshPreviews();
                    Toast.makeText(this, ok ? ("تم ضبط " + c[1] + " ✓") : "تعذر جلب الطقس (تحقق من الإنترنت)", Toast.LENGTH_SHORT).show();
                });
            });
            qcRow.addView(chip, cp);
        }
        qcScroll.addView(qcRow);
        cfgCard.addView(qcScroll);

        // Action row: GPS + Refresh
        LinearLayout actRow = new LinearLayout(this);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnGps = makeSmallButton("موقعي التلقائي (GPS)");
        btnGps.setOnClickListener(v -> requestGpsLocation());
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        gLp.setMarginEnd(dp(8));
        actRow.addView(btnGps, gLp);

        Button btnRef = makeSmallButton("تحديث الطقس الآن");
        btnRef.setOnClickListener(v -> {
            txtWeatherStatus.setText("جاري التحديث...");
            WeatherFetcher.fetchAsync(this, (ok, msg) -> {
                updateWeatherStatusText();
                refreshPreviews();
                Toast.makeText(this, ok ? "تم التحديث ✓" : "فشل التحديث - تأكد من الاتصال", Toast.LENGTH_SHORT).show();
            });
        });
        actRow.addView(btnRef, new LinearLayout.LayoutParams(0, dp(42), 1f));
        cfgCard.addView(actRow);

        // Toggle switches
        cfgCard.addView(makeSwitchRow("نظام 24 ساعة (14:30 بدل 02:30)", prefs.isUse24h(), checked -> {
            prefs.setUse24h(checked);
            refreshPreviews();
            WidgetUpdater.updateAll(this);
        }));
        cfgCard.addView(makeSwitchRow("وحدة الحرارة فهرنهايت (°F)", prefs.isUseFahrenheit(), checked -> {
            prefs.setUseFahrenheit(checked);
            updateWeatherStatusText();
            refreshPreviews();
            WidgetUpdater.updateAll(this);
        }));
        cfgCard.addView(makeSwitchRow("لغة نصوص الودجت بالعربية", prefs.isWidgetArabic(), checked -> {
            prefs.setWidgetArabic(checked);
            updateWeatherStatusText();
            refreshPreviews();
            WidgetUpdater.updateAll(this);
        }));

        root.addView(cfgCard);

        // Footer
        TextView foot = new TextView(this);
        foot.setText("ALBAZ PRO v1.0 • جميع الحقوق محفوظة لتصاميمك الأصلية");
        foot.setTextColor(Color.parseColor("#627B96"));
        foot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(8), 0, dp(8));
        root.addView(foot);

        setContentView(scroll);

        // Initial render + silent weather refresh
        refreshPreviews();
        WeatherFetcher.fetchAsync(this, (ok, msg) -> {
            if (ok) {
                updateWeatherStatusText();
                refreshPreviews();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPreviews();
    }

    private void refreshPreviews() {
        int[] bat = WidgetUpdater.getBatteryInfo(this);
        pvWeather.setImageBitmap(GlassRenderer.renderWeatherBitmap(this, 360));
        pvBattery.setImageBitmap(GlassRenderer.renderBatteryBitmap(this, 360, bat[0], bat[1] == 1, bat[2] / 10f));

        // Compose round clock preview WITH hands drawn on top so user sees the real finished clock!
        Bitmap rDial = GlassRenderer.renderRoundClockDial(this, 360);
        pvRound.setImageBitmap(compositePreviewHands(rDial, R.drawable.hand_round_hour, R.drawable.hand_round_minute, R.drawable.hand_round_second, 180f, 180f, 360f));

        // Compose 4x2 combo preview WITH hands + live text overlay!
        Bitmap cBg = GlassRenderer.renderCombo4x2Bg(this, 680);
        pvCombo.setImageBitmap(compositeComboPreview(cBg));
    }

    private Bitmap compositePreviewHands(Bitmap dial, int hRes, int mRes, int sRes, float cx, float cy, float size) {
        Bitmap out = dial.copy(Bitmap.Config.ARGB_8888, true);
        Canvas c = new Canvas(out);
        Calendar cal = Calendar.getInstance();
        float hr = cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f;
        float mn = cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60f;
        float sc = cal.get(Calendar.SECOND);

        drawHand(c, hRes, cx, cy, size, hr * 30f);
        drawHand(c, mRes, cx, cy, size, mn * 6f);
        drawHand(c, sRes, cx, cy, size, sc * 6f);
        return out;
    }

    private Bitmap compositeComboPreview(Bitmap bg) {
        Bitmap out = bg.copy(Bitmap.Config.ARGB_8888, true);
        Canvas c = new Canvas(out);
        float s = out.getWidth() / 1000f;
        Calendar cal = Calendar.getInstance();
        float hr = cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f;
        float mn = cal.get(Calendar.MINUTE);
        float sc = cal.get(Calendar.SECOND);

        float cx = 244f * s, cy = 234f * s, sz = 308f * s;
        drawHand(c, R.drawable.hand_combo_hour, cx, cy, sz, hr * 30f);
        drawHand(c, R.drawable.hand_combo_minute, cx, cy, sz, mn * 6f);
        drawHand(c, R.drawable.hand_combo_second, cx, cy, sz, sc * 6f);

        boolean ar = prefs.isWidgetArabic();
        int hDisp = prefs.isUse24h() ? cal.get(Calendar.HOUR_OF_DAY) : (cal.get(Calendar.HOUR) == 0 ? 12 : cal.get(Calendar.HOUR));
        String hhStr = String.format(Locale.US, "%02d", hDisp);
        String mmStr = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE));
        String wTxt = prefs.getWeatherText();
        String dowTxt = GlassRenderer.getDayOfWeekName(cal.get(Calendar.DAY_OF_WEEK), ar);
        String dayW = GlassRenderer.dayToWords(cal.get(Calendar.DAY_OF_MONTH), ar);
        String monTxt = GlassRenderer.getMonthName(cal.get(Calendar.MONTH), ar);

        Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
        big.setColor(Color.WHITE);
        big.setTextSize(48f * s);
        big.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        big.setShadowLayer(6f * s, 0, 2f * s, Color.argb(140, 0, 10, 22));

        Paint sm = new Paint(Paint.ANTI_ALIAS_FLAG);
        sm.setColor(Color.argb(235, 240, 246, 255));
        sm.setTextSize(23f * s);
        sm.setShadowLayer(4f * s, 0, 2f * s, Color.argb(130, 0, 10, 22));

        float divX = 682f * s;
        // Vertical bar
        Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        bar.setColor(Color.WHITE);
        bar.setStrokeWidth(3.8f * s);
        c.drawLine(divX, 198f * s, divX, 270f * s, bar);

        // Hours left of bar, Minutes right of bar
        big.setTextAlign(Paint.Align.RIGHT);
        c.drawText(hhStr, divX - 12f * s, 252f * s, big);
        big.setTextAlign(Paint.Align.LEFT);
        c.drawText(mmStr, divX + 12f * s, 252f * s, big);

        // Weather + Day left of hours
        sm.setTextAlign(Paint.Align.RIGHT);
        float wRight = divX - 84f * s;
        c.drawText(wTxt, wRight, 226f * s, sm);
        c.drawText(dowTxt, wRight, 256f * s, sm);

        // Day words + Month right of minutes
        sm.setTextAlign(Paint.Align.LEFT);
        float mLeft = divX + 84f * s;
        c.drawText(dayW, mLeft, 226f * s, sm);
        c.drawText(monTxt, mLeft, 256f * s, sm);

        return out;
    }

    private void drawHand(Canvas c, int resId, float cx, float cy, float size, float deg) {
        Bitmap h = android.graphics.BitmapFactory.decodeResource(getResources(), resId);
        if (h == null) return;
        c.save();
        c.translate(cx, cy);
        c.rotate(deg);
        float half = size * 0.5f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        c.drawBitmap(h, null, new android.graphics.RectF(-half, -half, half, half), p);
        c.restore();
        h.recycle();
    }

    private void applyStageWallpaper(int idx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(20));
        gd.setStroke(dp(1), Color.parseColor("#2A4462"));
        switch (idx) {
            case 1:
                gd.setColors(new int[]{Color.parseColor("#2B194D"), Color.parseColor("#6D2D6E"), Color.parseColor("#1D2E5E")});
                break;
            case 2:
                gd.setColors(new int[]{Color.parseColor("#3E2817"), Color.parseColor("#B87A3D"), Color.parseColor("#25364A")});
                break;
            case 3:
                gd.setColors(new int[]{Color.parseColor("#11161E"), Color.parseColor("#1F2A38"), Color.parseColor("#0A0E14")});
                break;
            default:
                gd.setColors(new int[]{Color.parseColor("#0B2A4A"), Color.parseColor("#1D5F8A"), Color.parseColor("#0E223A")});
                break;
        }
        gd.setOrientation(GradientDrawable.Orientation.TL_BR);
        previewStage.setBackground(gd);
    }

    private void updateTintSelection() {
        int cur = prefs.getTint();
        String[] tintHex = {"#1E4674", "#98BEE0", "#222731", "#146B62", "#755228"};
        for (int i = 0; i < tintViews.length; i++) {
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(Color.parseColor(tintHex[i]));
            gd.setCornerRadius(dp(18));
            if (i == cur) {
                gd.setStroke(dp(2), Color.parseColor("#75CAFF"));
            } else {
                gd.setStroke(dp(1), Color.parseColor("#33FFFFFF"));
            }
            tintViews[i].setBackground(gd);
            tintViews[i].setTextColor(i == Prefs.TINT_FROST ? Color.parseColor("#0D223B") : Color.WHITE);
        }
    }

    private void updateWeatherStatusText() {
        String city = prefs.getCityAr() + " (" + prefs.getCity() + ")";
        int t = prefs.displayTemp(prefs.getTempC());
        txtWeatherStatus.setText("المدينة الحالية: " + city + "  •  " + t + prefs.tempUnit() + "  •  " + prefs.getWeatherAr());
    }

    private void requestGpsLocation() {
        if (Build.VERSION.SDK_INT >= 23 &&
                checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC);
            return;
        }
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            Location loc = null;
            if (lm != null) {
                loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (loc == null) loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (loc == null) {
                Toast.makeText(this, "لم يتم تحديد الموقع بعد، جرب كتابة اسم المدينة", Toast.LENGTH_SHORT).show();
                return;
            }
            final double lat = loc.getLatitude();
            final double lon = loc.getLongitude();
            String cityEn = "My Location";
            String cityAr = "موقعي";
            try {
                Geocoder gc = new Geocoder(this, Locale.ENGLISH);
                List<Address> list = gc.getFromLocation(lat, lon, 1);
                if (list != null && !list.isEmpty() && list.get(0).getLocality() != null) {
                    cityEn = list.get(0).getLocality();
                }
                Geocoder gcAr = new Geocoder(this, new Locale("ar"));
                List<Address> listAr = gcAr.getFromLocation(lat, lon, 1);
                if (listAr != null && !listAr.isEmpty() && listAr.get(0).getLocality() != null) {
                    cityAr = listAr.get(0).getLocality();
                } else {
                    cityAr = cityEn;
                }
            } catch (Exception ignored) {}
            prefs.setLocation(cityEn, cityAr, lat, lon);
            txtWeatherStatus.setText("جاري تحديث الطقس لموقعك...");
            WeatherFetcher.fetchAsync(this, (ok, msg) -> {
                updateWeatherStatusText();
                refreshPreviews();
                Toast.makeText(this, ok ? "تم تحديث الطقس من موقعك ✓" : "تعذر تحديث الطقس", Toast.LENGTH_SHORT).show();
            });
        } catch (SecurityException e) {
            Toast.makeText(this, "يرجى السماح بصلاحية الموقع", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQ_LOC && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            requestGpsLocation();
        } else {
            Toast.makeText(this, "تم رفض صلاحية الموقع — يمكنك البحث عن مدينتك يدوياً", Toast.LENGTH_SHORT).show();
        }
    }

    private void pinWidget(Class<?> providerClass, String label) {
        AppWidgetManager awm = AppWidgetManager.getInstance(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && awm.isRequestPinAppWidgetSupported()) {
            ComponentName cn = new ComponentName(this, providerClass);
            boolean ok = awm.requestPinAppWidget(cn, null, null);
            if (ok) {
                Toast.makeText(this, "أكّد إضافة «" + label + "» إلى الشاشة الرئيسية", Toast.LENGTH_LONG).show();
                return;
            }
        }
        Toast.makeText(this, "اضغط مطولاً على الشاشة الرئيسية ← الأدوات ← ALBAZ PRO لإضافة " + label, Toast.LENGTH_LONG).show();
    }

    // ---------------- UI BUILDER HELPERS ----------------
    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor("#0F1E31"));
        gd.setCornerRadius(dp(18));
        gd.setStroke(dp(1), Color.parseColor("#233D5C"));
        card.setBackground(gd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(lp);
        return card;
    }

    private TextView makeSectionTitle(String txt) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        tv.setPadding(0, 0, 0, dp(10));
        return tv;
    }

    private interface SliderCb { void onChange(int val, boolean done); }

    private View makeSliderRow(String label, int initVal, TextView valTv, SliderCb cb) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(4), 0, dp(6));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(Color.parseColor("#D6E4F4"));
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        top.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        valTv.setText(initVal + "%");
        valTv.setTextColor(Color.parseColor("#75CAFF"));
        valTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        valTv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        top.addView(valTv);
        box.addView(top);

        SeekBar sb = new SeekBar(this);
        sb.setMax(100);
        sb.setProgress(initVal);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) cb.onChange(progress, false);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                cb.onChange(seekBar.getProgress(), true);
            }
        });
        box.addView(sb);
        return box;
    }

    private View makeWidgetRow(String title, String sub, Class<?> cls, int thumbRes) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(10), dp(10), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#132840"));
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), Color.parseColor("#254566"));
        row.setBackground(bg);

        ImageView thumb = new ImageView(this);
        thumb.setImageResource(thumbRes);
        thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(dp(58), dp(48));
        tLp.setMarginEnd(dp(10));
        row.addView(thumb, tLp);

        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = new TextView(this);
        t1.setText(title);
        t1.setTextColor(Color.WHITE);
        t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        t1.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        txt.addView(t1);

        TextView t2 = new TextView(this);
        t2.setText(sub);
        t2.setTextColor(Color.parseColor("#96B2CE"));
        t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        txt.addView(t2);
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button addBtn = makeSmallButton("إضافة +");
        addBtn.setOnClickListener(v -> pinWidget(cls, title));
        row.addView(addBtn, new LinearLayout.LayoutParams(dp(74), dp(36)));

        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.setMargins(0, 0, 0, dp(8));
        row.setLayoutParams(rLp);
        return row;
    }

    private interface SwitchCb { void onToggle(boolean checked); }

    private View makeSwitchRow(String label, boolean checked, SwitchCb cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(4));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.parseColor("#D8E6F5"));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((b, isChecked) -> cb.onToggle(isChecked));
        row.addView(sw);
        return row;
    }

    private Button makePrimaryButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        b.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#1B6FB8"), Color.parseColor("#3598E6")});
        gd.setCornerRadius(dp(12));
        b.setBackground(gd);
        return b;
    }

    private Button makeSmallButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor("#1E4B78"));
        gd.setCornerRadius(dp(10));
        gd.setStroke(dp(1), Color.parseColor("#3E7AB3"));
        b.setBackground(gd);
        b.setPadding(dp(8), 0, dp(8), 0);
        return b;
    }

    private TextView makePill(String text, String bgHex, String fgHex) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor(fgHex));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        tv.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(bgHex));
        gd.setCornerRadius(dp(16));
        gd.setStroke(dp(1), Color.parseColor("#33FFFFFF"));
        tv.setBackground(gd);
        return tv;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
