package com.example.timerpower;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

public class ScheduleHelper {

    public static final String PREFS = "timer_power";
    // RTC 唤醒实测延迟约 1 分钟，写入时提前补偿；后续按实测结果微调
    public static final long RTC_WAKE_COMPENSATION_SECONDS = 60;

    /** 返回下一次开机时间的 Unix 秒（已补偿）。无设置返回 -1。 */
    public static long getNextWakeSeconds(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long nowMillis = System.currentTimeMillis();
        long nowSeconds = nowMillis / 1000;

        for (int i = 0; i < 8; i++) { // 8 天，确保跨周覆盖
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_YEAR, i);
            int idx = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7; // 0=周一, 6=周日

            int hour = sp.getInt("wake_hour_" + idx, -1);
            int min  = sp.getInt("wake_min_" + idx, -1);
            if (hour < 0) continue;

            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, min);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            long t = cal.getTimeInMillis();
            if (t > nowMillis + 60_000) { // 至少未来 1 分钟
                long seconds = t / 1000 - RTC_WAKE_COMPENSATION_SECONDS;
                return Math.max(seconds, nowSeconds + 1); // 兜底，不能是过去
            }
        }
        return -1;
    }

    /** 返回下一次关机时间的毫秒时间戳。无设置返回 -1。 */
    public static long getNextShutdownMillis(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long nowMillis = System.currentTimeMillis();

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
            if (t > nowMillis + 60_000) {
                return t;
            }
        }
        return -1;
    }

    /** 重新计算并写入下一次 RTC 唤醒（调用方需保证有 root 权限） */
    public static void applyNextWake(Context ctx) {
        long seconds = getNextWakeSeconds(ctx);
        if (seconds > 0) {
            RtcHelper.setRtcWake(seconds);
        }
    }

    /** 重新调度下一次关机闹钟 */
    public static void applyNextShutdown(Context ctx) {
        long millis = getNextShutdownMillis(ctx);
        if (millis > 0) {
            AlarmScheduler.scheduleShutdown(ctx, millis);
        }
    }
}
