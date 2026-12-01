package com.example.timerpower;

import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    private static final String[] DAY_NAMES = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private SharedPreferences sp;
    private LinearLayout daysContainer;
    // 保存每行按钮引用，便于刷新
    private final Button[] wakeButtons = new Button[7];
    private final Button[] shutdownButtons = new Button[7];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sp = getSharedPreferences(ScheduleHelper.PREFS, MODE_PRIVATE);
        daysContainer = findViewById(R.id.days_container);

        buildDayRows();
        refreshAllButtons();

        // 打开 App 时刷新一次下一次调度，避免上次运行后被系统清掉
        ScheduleHelper.applyNextWake(this);
        ScheduleHelper.applyNextShutdown(this);
    }

    private void buildDayRows() {
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < 7; i++) {
            View row = inflater.inflate(R.layout.item_day, daysContainer, false);
            ((TextView) row.findViewById(R.id.day_label)).setText(DAY_NAMES[i]);

            final int idx = i;
            Button btnWake = row.findViewById(R.id.btn_wake);
            Button btnShutdown = row.findViewById(R.id.btn_shutdown);

            btnWake.setOnClickListener(v -> showTimePicker(true, idx));
            btnShutdown.setOnClickListener(v -> showTimePicker(false, idx));

            wakeButtons[i] = btnWake;
            shutdownButtons[i] = btnShutdown;

            daysContainer.addView(row);
        }
    }

    private void showTimePicker(boolean isWake, int dayIdx) {
        int initHour = sp.getInt((isWake ? "wake_hour_" : "shutdown_hour_") + dayIdx,
                Calendar.getInstance().get(Calendar.HOUR_OF_DAY));
        int initMin = sp.getInt((isWake ? "wake_min_" : "shutdown_min_") + dayIdx, 0);

        TimePickerDialog dialog = new TimePickerDialog(this, (view, hour, min) -> {
            if (isWake) {
                saveWake(dayIdx, hour, min);
            } else {
                saveShutdown(dayIdx, hour, min);
            }
        }, initHour, initMin, true);

        dialog.setTitle((isWake ? "设置开机时间 · " : "设置关机时间 · ") + DAY_NAMES[dayIdx]);
        dialog.show();
    }

    private void saveWake(int dayIdx, int hour, int min) {
        sp.edit()
                .putInt("wake_hour_" + dayIdx, hour)
                .putInt("wake_min_" + dayIdx, min)
                .apply();

        // 重新计算下一次开机时间并写入 RTC
        ScheduleHelper.applyNextWake(this);
        refreshAllButtons();
        Toast.makeText(this, DAY_NAMES[dayIdx] + " 开机时间已更新", Toast.LENGTH_SHORT).show();
    }

    private void saveShutdown(int dayIdx, int hour, int min) {
        sp.edit()
                .putInt("shutdown_hour_" + dayIdx, hour)
                .putInt("shutdown_min_" + dayIdx, min)
                .apply();

        // 重新计算下一次关机时间并调度
        ScheduleHelper.applyNextShutdown(this);
        refreshAllButtons();
        Toast.makeText(this, DAY_NAMES[dayIdx] + " 关机时间已更新", Toast.LENGTH_SHORT).show();
    }

    private void refreshAllButtons() {
        for (int i = 0; i < 7; i++) {
            int wakeHour = sp.getInt("wake_hour_" + i, -1);
            int wakeMin = sp.getInt("wake_min_" + i, -1);
            wakeButtons[i].setText(wakeHour < 0 ? "未设置"
                    : String.format("%02d:%02d", wakeHour, wakeMin));

            int shHour = sp.getInt("shutdown_hour_" + i, -1);
            int shMin = sp.getInt("shutdown_min_" + i, -1);
            shutdownButtons[i].setText(shHour < 0 ? "未设置"
                    : String.format("%02d:%02d", shHour, shMin));
        }
    }
}
