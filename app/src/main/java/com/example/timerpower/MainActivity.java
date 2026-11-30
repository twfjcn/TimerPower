package com.example.timerpower;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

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

        // 显示已保存的时间
        updateButtonText(btnWake, sp.getInt("wake_hour", -1), sp.getInt("wake_min", -1));
        updateButtonText(btnShutdown, sp.getInt("shutdown_hour", -1), sp.getInt("shutdown_min", -1));
    }

    private void showTimePicker(boolean isWake) {
        Calendar now = Calendar.getInstance();
        new TimePickerDialog(this, (view, hour, min) -> {
            if (isWake) {
                saveAndApplyWake(hour, min);
            } else {
                saveAndApplyShutdown(hour, min);
            }
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show();
    }

    private void saveAndApplyWake(int hour, int min) {
        sp.edit().putInt("wake_hour", hour).putInt("wake_min", min).apply();
        long trigger = nextTriggerMillis(hour, min);
        long timestampSeconds = trigger / 1000;

        boolean ok = RtcHelper.setRtcWake(timestampSeconds);
        if (ok) {
            Toast.makeText(this, "定时开机已写入 RTC", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "写入 RTC 失败，请确认 root 权限和节点路径", Toast.LENGTH_LONG).show();
        }
        updateButtonText(findViewById(R.id.btn_wake), hour, min);
    }

    private void saveAndApplyShutdown(int hour, int min) {
        sp.edit().putInt("shutdown_hour", hour).putInt("shutdown_min", min).apply();
        long trigger = nextTriggerMillis(hour, min);
        scheduleShutdownAlarm(trigger);
        updateButtonText(findViewById(R.id.btn_shutdown), hour, min);
        Toast.makeText(this, "定时关机已设置", Toast.LENGTH_SHORT).show();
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

    private void updateButtonText(Button btn, int hour, int min) {
        if (hour < 0) {
            btn.setText(btn.getId() == R.id.btn_wake ? "设置开机时间" : "设置关机时间");
        } else {
            btn.setText(String.format("%02d:%02d", hour, min));
        }
    }
}
