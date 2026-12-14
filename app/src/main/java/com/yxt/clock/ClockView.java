package com.yxt.clock;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;

import java.io.File;
import java.util.Calendar;

/**
 * 主屏保视图：黑字白底（或自定义背景图），左侧巨型镂空数字时间 + 右侧中文台历块。
 * 版式以 480 宽为基准，按控件实际宽度等比缩放，因此在任意分辨率/横竖屏下比例一致。
 */
public class ClockView extends View {

    public interface Listener {
        /** 连续点击时间 5 次后回调，用于进入设置页 */
        void onUnlockRequested();
    }

    private static final String[] WEEK_NAMES = {"日", "一", "二", "三", "四", "五", "六"};

    private final Paint pTime = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pYear = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pLunar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pDay = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pLine = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF timeHit = new RectF();
    private final Calendar cal = Calendar.getInstance();

    private Bitmap background;
    private String loadedPath = "@init";

    private int veilPercent = 55;
    private int align = Prefs.ALIGN_CENTER;
    private int layoutMode = Prefs.LAYOUT_STANDARD;

    private Listener listener;
    private int taps;
    private long firstTapAt;

    private float timeFontSize;
    private float timeWidth;
    private String timeText = "";

    public ClockView(Context context) {
        super(context);
        Typeface stencil = Typeface.createFromAsset(context.getAssets(), "SairaStencilOne-Regular.ttf");
        Typeface cjkBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
        Typeface cjkRegular = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL);

        pTime.setTypeface(stencil);
        pTime.setColor(Color.BLACK);
        pDay.setTypeface(stencil);
        pDay.setColor(Color.BLACK);
        pDay.setTextAlign(Paint.Align.RIGHT);
        pYear.setTypeface(cjkBold);
        pYear.setColor(Color.BLACK);
        pLunar.setTypeface(cjkRegular);
        pLunar.setColor(Color.BLACK);
        pLine.setColor(Color.BLACK);

        setBackgroundColor(Color.WHITE);
        setClickable(true);
        setContentDescription("时钟屏保");
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    /** 从 Prefs 读取设置并刷新 */
    public void applyPrefs() {
        veilPercent = Prefs.getVeil(getContext());
        align = Prefs.getAlign(getContext());
        layoutMode = Prefs.getLayout(getContext());

        String path = Prefs.getBgPath(getContext());
        if (!TextUtils.equals(path, loadedPath)) {
            if (background != null) {
                background.recycle();
                background = null;
            }
            loadedPath = path;
            if (path == null) {
                // 未设置 → 用内置默认背景图（名片）
                try {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inPreferredConfig = Bitmap.Config.RGB_565;
                    background = BitmapFactory.decodeStream(
                            getContext().getAssets().open("default_background.png"), null, o);
                } catch (Throwable ignored) {
                    background = null;
                }
            } else if (!TextUtils.isEmpty(path)) {
                File f = new File(path);
                if (f.exists()) {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inPreferredConfig = Bitmap.Config.RGB_565;
                    background = BitmapFactory.decodeFile(path, o);
                }
            }
        }
        invalidate();
    }

    public void refresh() {
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        drawBackground(canvas, w, h);

        final float s = w / 480f;
        final float pad = 34f * s;

        cal.setTimeInMillis(System.currentTimeMillis());
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        int minute = cal.get(Calendar.MINUTE);
        timeText = two(hour) + ":" + two(minute);
        Lunar.Info lunar = Lunar.of(cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));

        int dx = Math.round(Prefs.getOffsetX(getContext()) * s);
        int dy = Math.round(Prefs.getOffsetY(getContext()) * s);

        if (layoutMode == Prefs.LAYOUT_COMPACT) {
            drawCompact(canvas, w, h, s, pad, lunar, dx, dy);
        } else {
            drawStandard(canvas, w, h, s, pad, lunar, dx, dy);
        }
    }

    /** 标准竖排版式：大时间在上、日期块与农历在下 */
    private void drawStandard(Canvas canvas, int w, int h, float s, float pad,
                              Lunar.Info lunar, int dx, int dy) {
        // ---- 时间字号：按当前文字真实宽度铺满版心，并对高度做上限保护
        pTime.setTextSize(100f);
        float unitWidth = Math.max(1f, pTime.measureText(timeText));
        timeFontSize = 100f * (w - pad * 2f) / unitWidth;
        float cap = h * 0.30f;
        if (timeFontSize > cap) {
            timeFontSize = cap;
        }
        pTime.setTextSize(timeFontSize);
        timeWidth = pTime.measureText(timeText);

        float yearSize = w * 0.0583f;
        float lunarSize = w * 0.0437f;
        float daySize = timeFontSize * 0.63f;
        pYear.setTextSize(yearSize);
        pLunar.setTextSize(lunarSize);
        pDay.setTextSize(daySize);

        Paint.FontMetrics fmT = pTime.getFontMetrics();
        Paint.FontMetrics fmY = pYear.getFontMetrics();
        Paint.FontMetrics fmL = pLunar.getFontMetrics();

        float timeH = fmT.descent - fmT.ascent;
        float gapTime = timeFontSize * 0.30f;
        float yearRow = yearSize * 1.42f;
        float gapRule = yearSize * 0.62f;
        float gapLunar = yearSize * 0.92f;

        float baselineTime = -fmT.ascent;
        float yDateTop = timeH + gapTime;
        float baselineYear = yDateTop - fmY.ascent;
        float baselineWeek = baselineYear + yearRow;
        float ruleY = baselineWeek + fmY.descent + gapRule;
        float yLunarTop = ruleY + gapLunar;
        float baselineLunar1 = yLunarTop - fmL.ascent;
        float baselineLunar2 = baselineLunar1 + lunarSize * 1.55f;
        float blockH = baselineLunar2 + fmL.descent;

        float top;
        if (align == Prefs.ALIGN_TOP) {
            top = h * 0.085f;
        } else if (align == Prefs.ALIGN_BOTTOM) {
            top = h - blockH - h * 0.075f;
        } else {
            top = (h - blockH) / 2f;
        }
        top += dy;
        if (top < 8f) {
            top = 8f;
        }

        canvas.save();
        canvas.translate(0f, top);

        canvas.drawText(timeText, pad + dx, baselineTime, pTime);
        // 命中区：时间文字整体（左右各留一点余量，方便手指点击）
        timeHit.set(pad + dx, baselineTime + fmT.ascent, pad + dx + timeWidth,
                baselineTime + fmT.descent);
        timeHit.offset(0f, top);
        timeHit.inset(-12f * s, -14f * s);

        pLine.setStrokeWidth(Math.max(1.5f, 1.6f * s));
        canvas.drawLine(pad, ruleY, w - pad, ruleY, pLine);

        String yearLabel = cal.get(Calendar.YEAR) + "年" + (cal.get(Calendar.MONTH) + 1) + "月";
        String weekLabel = "星期" + WEEK_NAMES[cal.get(Calendar.DAY_OF_WEEK) - 1];
        canvas.drawText(yearLabel, pad, baselineYear, pYear);
        canvas.drawText(weekLabel, pad, baselineWeek, pYear);
        canvas.drawText(String.valueOf(cal.get(Calendar.DAY_OF_MONTH)), w - pad, baselineWeek, pDay);
        canvas.drawText(lunar.lunarText, pad, baselineLunar1, pLunar);
        canvas.drawText(lunar.ganzhiText, pad, baselineLunar2, pLunar);

        canvas.restore();
    }

    /**
     * 紧凑横排版式：左边大字时间，竖线右边「年月 / 星期 + 大号日号」，细线下接农历两行。
     * 适合压在图片顶部那条窄空白带里。
     */
    private void drawCompact(Canvas canvas, int w, int h, float s, float pad,
                             Lunar.Info lunar, int dx, int dy) {
        final float avail = w - pad * 2f;
        final float gapTimeDiv = 10f * s;
        final float gapDivCol = 12f * s;
        final float minCol = w * 0.31f;

        // ---- 时间：高度上限 + 保证右侧列至少 minCol 宽
        float timeSize = h * 0.155f;
        float maxByWidth = (avail - gapTimeDiv - 2f - gapDivCol - minCol) / 2.45f;
        if (timeSize > maxByWidth) {
            timeSize = maxByWidth;
        }
        if (timeSize < 20f) {
            timeSize = 20f;
        }
        pTime.setTextSize(timeSize);
        timeWidth = pTime.measureText(timeText);
        Paint.FontMetrics fmT = pTime.getFontMetrics();
        float timeH = fmT.descent - fmT.ascent;

        float divX = pad + timeWidth + gapTimeDiv;
        float colX = divX + 2f + gapDivCol;
        float colW = Math.max(minCol, w - pad - colX);

        // ---- 右列：年月 / 星期 两行 + 大号日号
        String dateLine = cal.get(Calendar.YEAR) + "年" + (cal.get(Calendar.MONTH) + 1) + "月";
        String weekLine = "星期" + WEEK_NAMES[cal.get(Calendar.DAY_OF_WEEK) - 1];
        String dayText = String.valueOf(cal.get(Calendar.DAY_OF_MONTH));

        float dateSize = w * 0.0325f;
        float daySize = timeSize * 0.62f;
        pYear.setTextSize(dateSize);
        pDay.setTextSize(daySize);
        float dateW = Math.max(pYear.measureText(dateLine), pYear.measureText(weekLine));
        float dayW = pDay.measureText(dayText);
        float rowNeeded = dateW + 6f * s + dayW;
        if (rowNeeded > colW) {
            float k = colW / rowNeeded;
            dateSize *= k;
            daySize *= k;
            pYear.setTextSize(dateSize);
            pDay.setTextSize(daySize);
        }
        Paint.FontMetrics fmY = pYear.getFontMetrics();
        Paint.FontMetrics fmD = pDay.getFontMetrics();
        float dayH = fmD.descent - fmD.ascent;
        float dateRowH = Math.max(dateSize * 2.9f, dayH + 3f * s);

        // ---- 农历两行
        float lunarSize = w * 0.0285f;
        pLunar.setTextSize(lunarSize);
        float lWidest = Math.max(pLunar.measureText(lunar.lunarText),
                pLunar.measureText(lunar.ganzhiText));
        if (lWidest > colW) {
            lunarSize *= colW / lWidest;
            pLunar.setTextSize(lunarSize);
        }
        Paint.FontMetrics fmL = pLunar.getFontMetrics();
        float lh = Math.max(lunarSize * 1.5f, (fmL.descent - fmL.ascent) + 2f);

        float gapRule = 9f * s;
        float rightH = dateRowH + gapRule + lh * 2f;
        float blockH = Math.max(timeH, rightH);

        float top;
        if (align == Prefs.ALIGN_TOP) {
            top = h * 0.105f;
        } else if (align == Prefs.ALIGN_BOTTOM) {
            top = h - blockH - h * 0.065f;
        } else {
            top = (h - blockH) / 2f;
        }
        top += dy;
        if (top < 6f) {
            top = 6f;
        }

        canvas.save();
        canvas.translate(0f, top);

        // 时间垂直居中于整块
        float baselineTime = (blockH - timeH) / 2f - fmT.ascent;
        canvas.drawText(timeText, pad + dx, baselineTime, pTime);
        timeHit.set(pad + dx, baselineTime + fmT.ascent, pad + dx + timeWidth,
                baselineTime + fmT.descent);
        timeHit.offset(0f, top);
        timeHit.inset(-12f * s, -14f * s);

        // 竖分隔线
        pLine.setStrokeWidth(Math.max(1.5f, 1.6f * s));
        canvas.drawLine(divX, 1f, divX, blockH - 1f, pLine);

        // 右列内容
        float rightTop = (blockH - rightH) / 2f;
        // 年月 / 星期 两行整体在日号那一行里垂直居中（视觉上下移一点）
        float datePairH = (fmY.descent - fmY.ascent) + dateSize * 1.42f;
        float bDate = rightTop + dateRowH * 0.62f - datePairH / 2f - fmY.ascent;
        float bWeek = bDate + dateSize * 1.42f;
        float bDay = rightTop + (dateRowH - dayH) / 2f - fmD.ascent;
        canvas.drawText(dateLine, colX + dx, bDate, pYear);
        canvas.drawText(weekLine, colX + dx, bWeek, pYear);
        pDay.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(dayText, colX + colW + dx, bDay, pDay);

        // 细线 + 农历
        float ruleY = rightTop + dateRowH + gapRule * 0.35f;
        canvas.drawLine(colX, ruleY, colX + colW, ruleY, pLine);
        float bL1 = ruleY + gapRule * 0.75f - fmL.ascent;
        float bL2 = bL1 + lh;
        canvas.drawText(lunar.lunarText, colX + dx, bL1, pLunar);
        canvas.drawText(lunar.ganzhiText, colX + dx, bL2, pLunar);

        canvas.restore();
    }

    private void drawBackground(Canvas canvas, int w, int h) {
        if (background == null || background.isRecycled()) {
            canvas.drawColor(Color.WHITE);
            return;
        }
        float scale = Math.max(w / (float) background.getWidth(), h / (float) background.getHeight());
        float dw = background.getWidth() * scale;
        float dh = background.getHeight() * scale;
        float left = (w - dw) / 2f;
        float top = (h - dh) / 2f;
        canvas.drawBitmap(background, null, new RectF(left, top, left + dw, top + dh), null);
        int alpha = Math.round(Math.max(0, Math.min(100, veilPercent)) * 2.55f);
        if (alpha > 0) {
            canvas.drawColor(Color.argb(alpha, 255, 255, 255));
        }
    }

    private static String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            return true;
        }
        if (e.getAction() == MotionEvent.ACTION_UP) {
            if (timeHit.contains(e.getX(), e.getY())) {
                long now = SystemClock.uptimeMillis();
                if (taps == 0 || now - firstTapAt > 4000L) {
                    taps = 0;
                    firstTapAt = now;
                }
                taps++;
                if (taps >= 5) {
                    taps = 0;
                    if (listener != null) {
                        listener.onUnlockRequested();
                    }
                }
            } else {
                taps = 0;
            }
            return true;
        }
        return super.onTouchEvent(e);
    }
}
