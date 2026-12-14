package com.yxt.clock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 开机自动进入屏保（默认关闭，需在设置页打开） */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        if (!Prefs.isAutoStart(context)) {
            return;
        }
        try {
            Intent launch = new Intent(context, ClockActivity.class);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(launch);
        } catch (Exception ignored) {
            // 部分系统禁止后台启动界面，忽略即可
        }
    }
}
