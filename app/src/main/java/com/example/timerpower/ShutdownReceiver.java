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
                PowerManager.PARTIAL_WAKE_LOCK, "TimerPower:Shutdown");
        wl.acquire(10_000);
        try {
            // 关机前，把“下一次开机时间”写入 RTC
            ScheduleHelper.applyNextWake(context);
            // 执行真正的关机
            RtcHelper.shutdown();
        } finally {
            if (wl.isHeld()) wl.release();
        }
    }
}
