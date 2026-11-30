package com.example.timerpower;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.PowerManager;
import android.util.Log;

import java.util.Calendar;

public class ShutdownReceiver extends BroadcastReceiver {

    private static final String TAG = "TimerPower";

    @Override
    public void onReceive(Context context, Intent intent) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK, "TimerPower:Suspend");
        wl.acquire(10_000);
        try {
            long wakeMillis = getNextWakeMillis(context);
            if (wakeMillis > System.currentTimeMillis()) {
                long secondsToSleep = (wakeMillis - System.currentTimeMillis()) / 1000;
                Log.i(TAG, "关机时间到，进入 suspend，计划 " + secondsToSleep + " 秒后唤醒");

                // 可选：先写入 RTC wakealarm 作为冗余，再 suspend
                RtcHelper.setRtcWake(wakeMillis / 1000);

                boolean ok = RtcHelper.suspendUntil(secondsToSleep);
                if (!ok) {
                    Log.e(TAG, "suspendUntil 失败，请检查 root / rtcwake / wakealarm 节点");
                }
            } else {
                Log.w(TAG, "关机时间到，但未设置有效的开机时间，直接进入 suspend（需手动按键唤醒）");
                RtcHelper.suspendUntil(0);
            }
        } finally {
            if (wl.isHeld()) wl.release();
        }
    }

    private long getNextWakeMillis(Context context) {
        SharedPreferences sp = context.getSharedPreferences("timer_power", Context.MODE_PRIVATE);
        int hour = sp.getInt("wake_hour", -1);
        int min = sp.getInt("wake_min", -1);
        if (hour < 0) return -1;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, min);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        return cal.getTimeInMillis();
    }
}
