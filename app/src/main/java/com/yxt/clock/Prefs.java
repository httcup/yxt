package com.yxt.clock;

import android.content.Context;
import android.content.SharedPreferences;

/** 设置项读写。全部存本机 SharedPreferences，不上传。 */
public final class Prefs {

    public static final int ALIGN_TOP = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_BOTTOM = 2;

    public static final int LAYOUT_STANDARD = 0;
    public static final int LAYOUT_COMPACT = 1;

    private static final String FILE = "yxt_clock";

    private static final String KEY_BG = "bg_path";
    private static final String KEY_VEIL = "bg_veil";
    private static final String KEY_ALIGN = "align";
    private static final String KEY_LAYOUT = "layout";
    private static final String KEY_OFFSET_X = "offset_x";
    private static final String KEY_OFFSET_Y = "offset_y";
    private static final String KEY_KEEP_ON = "keep_screen_on";
    private static final String KEY_AUTOSTART = "auto_start";
    private static final String KEY_IMMERSIVE = "immersive";
    private static final String KEY_LAST_DIR = "last_dir";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** 背景路径：null 表示用内置默认图；"" 表示用户明确选了纯白底 */
    public static String getBgPath(Context c) {
        return sp(c).getString(KEY_BG, null);
    }

    public static void setBgPath(Context c, String path) {
        sp(c).edit().putString(KEY_BG, path).apply();
    }

    public static int getVeil(Context c) {
        return sp(c).getInt(KEY_VEIL, 8);
    }

    public static void setVeil(Context c, int veil) {
        sp(c).edit().putInt(KEY_VEIL, veil).apply();
    }

    public static int getAlign(Context c) {
        return sp(c).getInt(KEY_ALIGN, ALIGN_TOP);
    }

    public static void setAlign(Context c, int align) {
        sp(c).edit().putInt(KEY_ALIGN, align).apply();
    }

    public static int getLayout(Context c) {
        return sp(c).getInt(KEY_LAYOUT, LAYOUT_COMPACT);
    }

    public static void setLayout(Context c, int layout) {
        sp(c).edit().putInt(KEY_LAYOUT, layout).apply();
    }

    /** 微调偏移，单位：480 宽基准下的像素（正数向下 / 向右） */
    public static int getOffsetX(Context c) {
        return sp(c).getInt(KEY_OFFSET_X, 0);
    }

    public static int getOffsetY(Context c) {
        return sp(c).getInt(KEY_OFFSET_Y, 0);
    }

    public static void setOffset(Context c, int x, int y) {
        sp(c).edit().putInt(KEY_OFFSET_X, x).putInt(KEY_OFFSET_Y, y).apply();
    }

    public static String getLastDir(Context c) {
        return sp(c).getString(KEY_LAST_DIR, null);
    }

    public static void setLastDir(Context c, String path) {
        sp(c).edit().putString(KEY_LAST_DIR, path).apply();
    }

    public static boolean isKeepScreenOn(Context c) {
        return sp(c).getBoolean(KEY_KEEP_ON, true);
    }

    public static void setKeepScreenOn(Context c, boolean on) {
        sp(c).edit().putBoolean(KEY_KEEP_ON, on).apply();
    }

    public static boolean isAutoStart(Context c) {
        return sp(c).getBoolean(KEY_AUTOSTART, false);
    }

    public static void setAutoStart(Context c, boolean on) {
        sp(c).edit().putBoolean(KEY_AUTOSTART, on).apply();
    }

    public static boolean isImmersive(Context c) {
        return sp(c).getBoolean(KEY_IMMERSIVE, true);
    }

    public static void setImmersive(Context c, boolean on) {
        sp(c).edit().putBoolean(KEY_IMMERSIVE, on).apply();
    }
}
