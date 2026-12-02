package com.example.timerpower;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // 重启后重新调度下一次关机 + 开机
        ScheduleHelper.applyNextShutdown(context);
        ScheduleHelper.applyNextWake(context);
    }
}
