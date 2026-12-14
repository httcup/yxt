package com.yxt.clock;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/**
 * 时钟屏保全屏页。整屏一页，无状态栏、无导航栏，每分钟刷新一次以省电、少残影。
 */
public class ClockActivity extends Activity implements ClockView.Listener {

    private ClockView clock;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (clock != null) {
                clock.refresh();
            }
            handler.postDelayed(this, millisToNextMinute());
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setBackgroundDrawableResource(android.R.color.white);
        clock = new ClockView(this);
        clock.setListener(this);
        setContentView(clock);
        applyWindowFlags();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyWindowFlags();
        clock.applyPrefs();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyWindowFlags();
        }
    }

    private void applyWindowFlags() {
        Window window = getWindow();
        if (Prefs.isKeepScreenOn(this)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        if (Prefs.isImmersive(this)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                // 不用 IMMERSIVE_STICKY，避免系统首次弹出「向下滑动退出全屏」提示
                window.getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_FULLSCREEN);
            }
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            }
        }
    }

    private static long millisToNextMinute() {
        long now = System.currentTimeMillis();
        return 60000L - (now % 60000L) + 60L;
    }

    @Override
    public void onUnlockRequested() {
        startActivity(new Intent(this, SettingsActivity.class));
        overridePendingTransition(0, 0);
    }
}
