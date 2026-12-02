package com.example.timerpower;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;

public class ShutdownReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK, "TimerPower:Standby");
        wl.acquire(10_000);
        try {
            // 模拟遥控器电源键：关闭屏幕/待机，系统保持运行
            RtcHelper.standby();
            // 调度下一次关机 + 开机
            ScheduleHelper.applyNextShutdown(context);
            ScheduleHelper.applyNextWake(context);
        } finally {
            if (wl.isHeld()) wl.release();
        }
    }
}
