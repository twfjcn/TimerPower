package com.example.timerpower;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;

public class WakeReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK, "TimerPower:Reboot");
        wl.acquire(10_000);
        try {
            // 重启系统，模拟“开机”。重启后遥控器/USB 恢复正常
            RtcHelper.rebootSystem();
        } finally {
            if (wl.isHeld()) wl.release();
        }
    }
}
