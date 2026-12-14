package com.yxt.clock;

import android.content.Context;
import android.content.SharedPreferences;

/** 设置项读写。全部存本机 SharedPreferences，不上传。 */
public final class Prefs {

    public static final int ALIGN_TOP = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_BOTTOM = 2;

    private static final String FILE = "yxt_clock";

    private static final String KEY_BG = "bg_path";
    private static final String KEY_VEIL = "bg_veil";
    private static final String KEY_ALIGN = "align";
    private static final String KEY_KEEP_ON = "keep_screen_on";
    private static final String KEY_AUTOSTART = "auto_start";
    private static final String KEY_IMMERSIVE = "immersive";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String getBgPath(Context c) {
        return sp(c).getString(KEY_BG, null);
    }

    public static void setBgPath(Context c, String path) {
        sp(c).edit().putString(KEY_BG, path).apply();
    }

    public static int getVeil(Context c) {
        return sp(c).getInt(KEY_VEIL, 55);
    }

    public static void setVeil(Context c, int veil) {
        sp(c).edit().putInt(KEY_VEIL, veil).apply();
    }

    public static int getAlign(Context c) {
        return sp(c).getInt(KEY_ALIGN, ALIGN_CENTER);
    }

    public static void setAlign(Context c, int align) {
        sp(c).edit().putInt(KEY_ALIGN, align).apply();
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
