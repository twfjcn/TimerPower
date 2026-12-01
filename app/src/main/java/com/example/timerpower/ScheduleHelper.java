package com.example.timerpower;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.util.Calendar;

public class ScheduleHelper {

    private static final String TAG = "TimerPower";
    public static final String PREFS = "timer_power";

    /** 下一次开机时间（Unix 秒）。优先"每天"，否则遍历周一~周日。无设置返回 -1。 */
    public static long getNextWakeSeconds(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long nowMillis = System.currentTimeMillis();

        int dailyHour = sp.getInt("daily_wake_hour", -1);
        if (dailyHour >= 0) {
            int dailyMin = sp.getInt("daily_wake_min", 0);
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, dailyHour);
            cal.set(Calendar.MINUTE, dailyMin);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            long t = cal.getTimeInMillis();
            if (t <= nowMillis) {
                cal.add(Calendar.DAY_OF_MONTH, 1);
                t = cal.getTimeInMillis();
            }
            long sec = t / 1000;
            Log.i(TAG, "next wake(daily)=" + sec);
            return sec;
        }

        for (int i = 0; i < 8; i++) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_YEAR, i);
            int idx = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;

            int hour = sp.getInt("wake_hour_" + idx, -1);
            int min  = sp.getInt("wake_min_" + idx, -1);
            if (hour < 0) continue;

            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, min);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            long t = cal.getTimeInMillis();
            if (t > nowMillis) {
                long sec = t / 1000;
                Log.i(TAG, "next wake(weekly idx=" + idx + ")=" + sec);
                return sec;
            }
        }
        return -1;
    }

    /** 下一次关机时间（毫秒）。优先"每天"，否则遍历周一~周日。无设置返回 -1。 */
    public static long getNextShutdownMillis(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long nowMillis = System.currentTimeMillis();

        int dailyHour = sp.getInt("daily_shutdown_hour", -1);
        if (dailyHour >= 0) {
            int dailyMin = sp.getInt("daily_shutdown_min", 0);
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, dailyHour);
            cal.set(Calendar.MINUTE, dailyMin);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            long t = cal.getTimeInMillis();
            if (t <= nowMillis) {
                cal.add(Calendar.DAY_OF_MONTH, 1);
                t = cal.getTimeInMillis();
            }
            Log.i(TAG, "next shutdown(daily)=" + t);
            return t;
        }

        for (int i = 0; i < 8; i++) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_YEAR, i);
            int idx = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;

            int hour = sp.getInt("shutdown_hour_" + idx, -1);
            int min  = sp.getInt("shutdown_min_" + idx, -1);
            if (hour < 0) continue;

            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, min);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            long t = cal.getTimeInMillis();
            if (t > nowMillis) {
                Log.i(TAG, "next shutdown(weekly idx=" + idx + ")=" + t);
                return t;
            }
        }
        return -1;
    }

    public static boolean applyNextWake(Context ctx) {
        long seconds = getNextWakeSeconds(ctx);
        if (seconds > 0) {
            return RtcHelper.setRtcWake(seconds);
        }
        return false;
    }

    public static boolean applyNextShutdown(Context ctx) {
        long millis = getNextShutdownMillis(ctx);
        if (millis > 0) {
            AlarmScheduler.scheduleShutdown(ctx, millis);
            return true;
        }
        return false;
    }
}
