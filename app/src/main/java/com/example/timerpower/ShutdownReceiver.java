package com.example.timerpower;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;

public class ShutdownReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TimerPower:Standby");
        wl.acquire(10_000);
        try {
            // 模拟遥控器电源键：进入睡眠待机
            RtcHelper.standby();
            // 重新调度未来的闹钟
            ScheduleManager.applySchedules(context);
        } finally {
            if (wl.isHeld()) wl.release();
        }
    }
}
