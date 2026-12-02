package com.example.timerpower;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmScheduler {

    private static final int REQ_SHUTDOWN = 1001;
    private static final int REQ_WAKE = 1002;

    public static void scheduleShutdown(Context ctx, long triggerAtMillis) {
        schedule(ctx, triggerAtMillis, ShutdownReceiver.class, REQ_SHUTDOWN);
    }

    public static void scheduleWake(Context ctx, long triggerAtMillis) {
        schedule(ctx, triggerAtMillis, WakeReceiver.class, REQ_WAKE);
    }

    private static void schedule(Context ctx, long triggerAtMillis,
                                 Class<?> receiver, int requestCode) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(ctx, receiver);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        }
    }

    public static void cancelShutdown(Context ctx) {
        cancel(ctx, ShutdownReceiver.class, REQ_SHUTDOWN);
    }

    public static void cancelWake(Context ctx) {
        cancel(ctx, WakeReceiver.class, REQ_WAKE);
    }

    private static void cancel(Context ctx, Class<?> receiver, int requestCode) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(ctx, receiver);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
    }
}
