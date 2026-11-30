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
            RtcHelper.shutdown(); // root 执行 reboot -p
        } finally {
            if (wl.isHeld()) wl.release();
        }
    }
}
