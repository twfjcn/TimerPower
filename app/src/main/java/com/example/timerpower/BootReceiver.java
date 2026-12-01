package com.example.timerpower;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // 开机后 AlarmManager 被清空，重新调度下一次关机
        ScheduleHelper.applyNextShutdown(context);
        // 同时刷新一次 RTC 唤醒（防止 RTC 被固件清掉）
        ScheduleHelper.applyNextWake(context);
    }
}
