package com.example.timerpower;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // 重启后，重新挂载未来最近的开关机计划
        ScheduleManager.applySchedules(context);
    }
}
