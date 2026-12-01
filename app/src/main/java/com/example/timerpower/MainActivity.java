package com.example.timerpower;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "TimerPower";

    // RTC 唤醒实测延迟约 1 分钟，写入时提前补偿；后续按实测结果微调此值
    private static final long RTC_WAKE_COMPENSATION_SECONDS = 60;

    private SharedPreferences sp;
    private AlarmManager alarmManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sp = getSharedPreferences("timer_power", MODE_PRIVATE);
        alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        Button btnWake = findViewById(R.id.btn_wake);
        Button btnShutdown = findViewById(R.id.btn_shutdown);

        btnWake.setOnClickListener(v -> showTimePicker(true));
        btnShutdown.setOnClickListener(v -> showTimePicker(false));

        refreshButtons();
    }

    private void showTimePicker(boolean isWake) {
        Calendar now = Calendar.getInstance();
        TimePickerDialog dialog = new TimePickerDialog(this, (view, hour, min) -> {
            if (isWake) {
                saveAndApplyWake(hour, min);
            } else {
                saveAndApplyShutdown(hour, min);
            }
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true);
        // 弹窗标题直接写明是哪一个时间，避免选错
        dialog.setTitle(isWake ? "选择开机时间" : "选择关机时间");
        dialog.show();
    }

    private void saveAndApplyWake(int hour, int min) {
        sp.edit().putInt("wake_hour", hour).putInt("wake_min", min).apply();

        long trigger = nextTriggerMillis(hour, min);
        long timestampSeconds = trigger / 1000;

        // 补偿：提前 60 秒写入，抵消 RTC 唤醒延迟
        long compensated = timestampSeconds - RTC_WAKE_COMPENSATION_SECONDS;

        // 保护：补偿后必须仍是未来时间，否则跳过补偿，避免写入过去时间戳
        long nowSeconds = System.currentTimeMillis() / 1000;
        if (compensated > nowSeconds) {
            timestampSeconds = compensated;
        } else {
            Log.w(TAG, "补偿后时间已过去，跳过补偿，使用原始时间戳");
        }

        boolean ok = RtcHelper.setRtcWake(timestampSeconds);
        if (ok) {
            Toast.makeText(this, "开机时间已写入 RTC", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "写入 RTC 失败，请确认 root 权限和节点路径", Toast.LENGTH_LONG).show();
        }
        refreshButtons();
    }

    private void saveAndApplyShutdown(int hour, int min) {
        sp.edit().putInt("shutdown_hour", hour).putInt("shutdown_min", min).apply();
        long trigger = nextTriggerMillis(hour, min);
        scheduleShutdownAlarm(trigger);
        refreshButtons();
        Toast.makeText(this, "关机时间已设置", Toast.LENGTH_SHORT).show();
    }

    private void scheduleShutdownAlarm(long triggerAtMillis) {
        Intent intent = new Intent(this, ShutdownReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, 1001, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        }
    }

    private long nextTriggerMillis(int hour, int min) {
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

    private void refreshButtons() {
        Button btnWake = findViewById(R.id.btn_wake);
        Button btnShutdown = findViewById(R.id.btn_shutdown);
        updateButtonText(btnWake, sp.getInt("wake_hour", -1), sp.getInt("wake_min", -1));
        updateButtonText(btnShutdown, sp.getInt("shutdown_hour", -1), sp.getInt("shutdown_min", -1));
    }

    private void updateButtonText(Button btn, int hour, int min) {
        boolean isWake = btn.getId() == R.id.btn_wake;
        String label = isWake ? "开机时间" : "关机时间";
        if (hour < 0) {
            btn.setText(label + "：未设置（点击设置）");
        } else {
            btn.setText(String.format("%s：%02d:%02d（点击修改）", label, hour, min));
        }
    }
}
