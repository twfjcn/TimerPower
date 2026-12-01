package com.example.timerpower;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.util.Log;

public class ShutdownReceiver extends BroadcastReceiver {

    private static final String TAG = "TimerPower";

    @Override
    public void onReceive(Context context, Intent intent) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK, "TimerPower:Shutdown");
        wl.acquire(15_000);
        try {
            boolean ok = ScheduleHelper.applyNextWake(context);
            Log.i(TAG, "关机前写入 RTC 唤醒: " + ok);
            if (ok) {
                // 等待 RTC 驱动把 wakealarm 持久化到硬件，再断电
                Thread.sleep(2000);
            }
            RtcHelper.shutdown();
        } catch (InterruptedException e) {
            RtcHelper.shutdown();
        } finally {
            if (wl.isHeld()) wl.release();
        }
    }
}
