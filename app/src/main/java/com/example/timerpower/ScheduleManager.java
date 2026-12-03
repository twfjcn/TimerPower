package com.example.timerpower;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class ScheduleManager {
    public static final String PREFS = "timer_power";
    private static final String KEY_LIST = "schedule_list";

    public static List<ScheduleItem> loadList(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String json = sp.getString(KEY_LIST, "[]");
        List<ScheduleItem> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                ScheduleItem item = ScheduleItem.fromJson(arr.getString(i));
                if (item != null) list.add(item);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static void saveList(Context ctx, List<ScheduleItem> list) {
        JSONArray arr = new JSONArray();
        for (ScheduleItem item : list) arr.put(item.toJson());
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
           .edit().putString(KEY_LIST, arr.toString()).apply();
    }

    /** 计算未来最近的一次关机时间 */
    public static long getNextShutdownMillis(Context ctx) {
        List<ScheduleItem> list = loadList(ctx);
        long now = System.currentTimeMillis();
        long minTime = Long.MAX_VALUE;

        for (ScheduleItem item : list) {
            for (int i = 0; i < 8; i++) {
                Calendar cal = Calendar.getInstance();
                cal.add(Calendar.DAY_OF_YEAR, i);
                int idx = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;
                if (!item.daily && !item.days[idx]) continue;

                cal.set(Calendar.HOUR_OF_DAY, item.shutHour);
                cal.set(Calendar.MINUTE, item.shutMinute);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);

                if (cal.getTimeInMillis() > now) {
                    if (cal.getTimeInMillis() < minTime) minTime = cal.getTimeInMillis();
                    break;
                }
            }
        }
        return minTime == Long.MAX_VALUE ? -1 : minTime;
    }

    /** 计算未来最近的一次开机时间 */
    public static long getNextWakeMillis(Context ctx) {
        List<ScheduleItem> list = loadList(ctx);
        long now = System.currentTimeMillis();
        long minTime = Long.MAX_VALUE;

        for (ScheduleItem item : list) {
            for (int i = 0; i < 8; i++) {
                Calendar cal = Calendar.getInstance();
                cal.add(Calendar.DAY_OF_YEAR, i);
                int idx = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;
                if (!item.daily && !item.days[idx]) continue;

                cal.set(Calendar.HOUR_OF_DAY, item.wakeHour);
                cal.set(Calendar.MINUTE, item.wakeMinute);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);

                if (cal.getTimeInMillis() > now) {
                    if (cal.getTimeInMillis() < minTime) minTime = cal.getTimeInMillis();
                    break;
                }
            }
        }
        return minTime == Long.MAX_VALUE ? -1 : minTime;
    }

    /** 重新调度全局闹钟（替代原 ScheduleHelper.applyNextWake/Shutdown） */
    public static void applySchedules(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);

        Intent shutIntent = new Intent(ctx, ShutdownReceiver.class);
        PendingIntent shutPi = PendingIntent.getBroadcast(ctx, 1001, shutIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(shutPi);
        long nextShut = getNextShutdownMillis(ctx);
        if (nextShut > 0) {
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextShut, shutPi);
            else am.setExact(AlarmManager.RTC_WAKEUP, nextShut, shutPi);
        }

        Intent wakeIntent = new Intent(ctx, WakeReceiver.class);
        PendingIntent wakePi = PendingIntent.getBroadcast(ctx, 1002, wakeIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(wakePi);
        long nextWake = getNextWakeMillis(ctx);
        if (nextWake > 0) {
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextWake, wakePi);
            else am.setExact(AlarmManager.RTC_WAKEUP, nextWake, wakePi);
        }
    }
}
