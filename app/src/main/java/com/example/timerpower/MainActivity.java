package com.example.timerpower;

import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Typeface;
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

    // slot 0 = 每天；slot 1..7 = 周一..周日（dayOfWeekIdx = slot - 1）
    private final Button[] wakeButtons = new Button[8];
    private final Button[] shutdownButtons = new Button[8];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sp = getSharedPreferences(ScheduleHelper.PREFS, MODE_PRIVATE);
        daysContainer = findViewById(R.id.days_container);

        buildRows();
        refreshAllButtons();
        reapplySchedulesOnLaunch();
    }

    /** 每次打开 App 重新对齐 RTC 和关机闹钟，并检测写入是否成功 */
    private void reapplySchedulesOnLaunch() {
        long nextWake = ScheduleHelper.getNextWakeSeconds(this);
        if (nextWake > 0 && !RtcHelper.setRtcWake(nextWake)) {
            Toast.makeText(this, "RTC 唤醒写入失败，请确认已授予 root 权限",
                    Toast.LENGTH_LONG).show();
        }
        if (ScheduleHelper.getNextShutdownMillis(this) > 0) {
            ScheduleHelper.applyNextShutdown(this);
        }
    }

    private void buildRows() {
        LayoutInflater inflater = LayoutInflater.from(this);

        // ===== 第一组：每天 =====
        TextView dailyHeader = createSectionHeader("每天（统一时间）");
        daysContainer.addView(dailyHeader);

        View dailyRow = inflater.inflate(R.layout.item_day, daysContainer, false);
        ((TextView) dailyRow.findViewById(R.id.day_label)).setText("每天");
        bindRow(dailyRow, 0, -1);
        daysContainer.addView(dailyRow);

        // ===== 分隔黑线 + 说明 =====
        daysContainer.addView(createSectionDivider(
                "按周单独设置（与「每天」互斥，设置后「每天」会被清空）"));

        // ===== 第二组：周一~周日 =====
        for (int i = 0; i < 7; i++) {
            View row = inflater.inflate(R.layout.item_day, daysContainer, false);
            ((TextView) row.findViewById(R.id.day_label)).setText(DAY_NAMES[i]);
            bindRow(row, i + 1, i);
            daysContainer.addView(row);
        }
    }

    /** 分组标题（小号加粗深色文字） */
    private TextView createSectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(0xFF37474F);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setFocusable(false);
        int pad = (int) (getResources().getDisplayMetrics().density * 6);
        tv.setPadding(0, pad, 0, pad);
        return tv;
    }

    /** 分隔块：黑色细线 + 灰色说明文字 */
    private View createSectionDivider(String note) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setFocusable(false);

        // 黑线
        View line = new View(this);
        LinearLayout.LayoutParams lineLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) getResources().getDisplayMetrics().density);
        lineLp.topMargin = (int) (getResources().getDisplayMetrics().density * 12);
        line.setLayoutParams(lineLp);
        line.setBackgroundColor(0xFF000000);
        line.setFocusable(false);

        // 说明文字
        TextView tv = new TextView(this);
        tv.setText(note);
        tv.setTextSize(12);
        tv.setTextColor(0xFF757575);
        tv.setFocusable(false);
        int pad = (int) (getResources().getDisplayMetrics().density * 6);
        tv.setPadding(0, pad, 0, pad);

        box.addView(line);
        box.addView(tv);
        return box;
    }

    private void bindRow(View row, int slotIdx, int dayOfWeekIdx) {
        Button btnWake = row.findViewById(R.id.btn_wake);
        Button btnShutdown = row.findViewById(R.id.btn_shutdown);

        btnWake.setOnClickListener(v -> showTimePicker(true, slotIdx, dayOfWeekIdx));
        btnShutdown.setOnClickListener(v -> showTimePicker(false, slotIdx, dayOfWeekIdx));

        wakeButtons[slotIdx] = btnWake;
        shutdownButtons[slotIdx] = btnShutdown;
    }

    private void showTimePicker(boolean isWake, int slotIdx, int dayOfWeekIdx) {
        int initHour, initMin;
        if (slotIdx == 0) {
            initHour = sp.getInt(isWake ? "daily_wake_hour" : "daily_shutdown_hour",
                    Calendar.getInstance().get(Calendar.HOUR_OF_DAY));
            initMin = sp.getInt(isWake ? "daily_wake_min" : "daily_shutdown_min", 0);
        } else {
            initHour = sp.getInt((isWake ? "wake_hour_" : "shutdown_hour_") + dayOfWeekIdx,
                    Calendar.getInstance().get(Calendar.HOUR_OF_DAY));
            initMin = sp.getInt((isWake ? "wake_min_" : "shutdown_min_") + dayOfWeekIdx, 0);
        }

        TimePickerDialog dialog = new TimePickerDialog(this, (view, hour, min) -> {
            if (isWake) {
                saveWake(slotIdx, dayOfWeekIdx, hour, min);
            } else {
                saveShutdown(slotIdx, dayOfWeekIdx, hour, min);
            }
        }, initHour, initMin, true);

        String title = slotIdx == 0 ? "每天" : DAY_NAMES[dayOfWeekIdx];
        dialog.setTitle((isWake ? "设置开机时间 · " : "设置关机时间 · ") + title);
        dialog.show();
    }

    private void saveWake(int slotIdx, int dayOfWeekIdx, int hour, int min) {
        SharedPreferences.Editor e = sp.edit();
        if (slotIdx == 0) {
            e.putInt("daily_wake_hour", hour).putInt("daily_wake_min", min);
            clearAllWeekly(e);
        } else {
            e.putInt("wake_hour_" + dayOfWeekIdx, hour)
             .putInt("wake_min_" + dayOfWeekIdx, min);
            clearDaily(e);
        }
        e.apply();

        boolean ok = ScheduleHelper.applyNextWake(this);
        refreshAllButtons();
        String label = (slotIdx == 0 ? "每天" : DAY_NAMES[dayOfWeekIdx]) + " 开机时间";
        if (ok) {
            Toast.makeText(this, label + "已设置并写入 RTC", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, label + "已保存，但 RTC 写入失败，请检查 root 权限",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void saveShutdown(int slotIdx, int dayOfWeekIdx, int hour, int min) {
        SharedPreferences.Editor e = sp.edit();
        if (slotIdx == 0) {
            e.putInt("daily_shutdown_hour", hour).putInt("daily_shutdown_min", min);
            clearAllWeekly(e);
        } else {
            e.putInt("shutdown_hour_" + dayOfWeekIdx, hour)
             .putInt("shutdown_min_" + dayOfWeekIdx, min);
            clearDaily(e);
        }
        e.apply();

        boolean ok = ScheduleHelper.applyNextShutdown(this);
        refreshAllButtons();
        String label = (slotIdx == 0 ? "每天" : DAY_NAMES[dayOfWeekIdx]) + " 关机时间";
        Toast.makeText(this, ok ? label + "已设置" : label + "保存失败", Toast.LENGTH_SHORT).show();
    }

    private void clearAllWeekly(SharedPreferences.Editor e) {
        for (int i = 0; i < 7; i++) {
            e.remove("wake_hour_" + i).remove("wake_min_" + i)
             .remove("shutdown_hour_" + i).remove("shutdown_min_" + i);
        }
    }

    private void clearDaily(SharedPreferences.Editor e) {
        e.remove("daily_wake_hour").remove("daily_wake_min")
         .remove("daily_shutdown_hour").remove("daily_shutdown_min");
    }

    private void refreshAllButtons() {
        // 每天
        int dh = sp.getInt("daily_wake_hour", -1);
        int dm = sp.getInt("daily_wake_min", -1);
        wakeButtons[0].setText(dh < 0 ? "未设置（开机）"
                : String.format("%02d:%02d（开机）", dh, dm));

        int sh = sp.getInt("daily_shutdown_hour", -1);
        int sm = sp.getInt("daily_shutdown_min", -1);
        shutdownButtons[0].setText(sh < 0 ? "未设置（关机）"
                : String.format("%02d:%02d（关机）", sh, sm));

        // 周一~周日
        for (int i = 0; i < 7; i++) {
            int wh = sp.getInt("wake_hour_" + i, -1);
            int wm = sp.getInt("wake_min_" + i, -1);
            wakeButtons[i + 1].setText(wh < 0 ? "未设置（开机）"
                    : String.format("%02d:%02d（开机）", wh, wm));

            int shh = sp.getInt("shutdown_hour_" + i, -1);
            int shm = sp.getInt("shutdown_min_" + i, -1);
            shutdownButtons[i + 1].setText(shh < 0 ? "未设置（关机）"
                    : String.format("%02d:%02d（关机）", shh, shm));
        }
    }
}
