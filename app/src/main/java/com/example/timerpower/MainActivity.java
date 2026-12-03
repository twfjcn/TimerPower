package com.example.timerpower;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private List<ScheduleItem> scheduleList;
    private ScheduleAdapter adapter;
    private ListView listView;
    private TextView tvNextInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        listView = findViewById(R.id.list_view);
        tvNextInfo = findViewById(R.id.tv_next_info);

        loadData();

        findViewById(R.id.btn_add).setOnClickListener(v -> showAddDialog());
        findViewById(R.id.btn_clear).setOnClickListener(v -> resetAll());
        findViewById(R.id.btn_shutdown_now).setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                .setTitle("立即待机")
                .setMessage("确定要让盒子立即进入睡眠待机吗？")
                .setPositiveButton("确定", (d, w) -> RtcHelper.standby())
                .setNegativeButton("取消", null).show();
        });

        // 长按列表项删除计划
        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            new AlertDialog.Builder(this)
                    .setTitle("删除计划")
                    .setMessage("确定删除这条开关机计划吗？")
                    .setPositiveButton("删除", (d, w) -> {
                        scheduleList.remove(position);
                        updateAll();
                    }).setNegativeButton("取消", null).show();
            return true;
        });
    }

    private void loadData() {
        scheduleList = ScheduleManager.loadList(this);
        adapter = new ScheduleAdapter(this, scheduleList);
        listView.setAdapter(adapter);
        updateAll();
    }

    private void updateAll() {
        ScheduleManager.saveList(this, scheduleList);
        adapter.notifyDataSetChanged();

        long nextShut = ScheduleManager.getNextShutdownMillis(this);
        long nextWake = ScheduleManager.getNextWakeMillis(this);

        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());
        String strShut = nextShut > 0 ? sdf.format(new Date(nextShut)) : "无";
        String strWake = nextWake > 0 ? sdf.format(new Date(nextWake)) : "无";

        tvNextInfo.setText("系统开关机信息:\n关机: " + strShut + "\n开机: " + strWake);

        // 立即刷新系统闹钟
        ScheduleManager.applySchedules(this);
    }

    private void resetAll() {
        scheduleList.clear();
        updateAll();
        Toast.makeText(this, "已清除所有计划", Toast.LENGTH_SHORT).show();
    }

    private void showAddDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_schedule, null);

        Button btnWakeTime = view.findViewById(R.id.btn_wake_time);
        Button btnShutTime = view.findViewById(R.id.btn_shut_time);
        CheckBox cbDaily = view.findViewById(R.id.cb_daily);
        CheckBox[] dayCbs = new CheckBox[]{
            view.findViewById(R.id.cb_mon), view.findViewById(R.id.cb_tue),
            view.findViewById(R.id.cb_wed), view.findViewById(R.id.cb_thu),
            view.findViewById(R.id.cb_fri), view.findViewById(R.id.cb_sat),
            view.findViewById(R.id.cb_sun)
        };

        final int[] wake = {9, 0};
        final int[] shut = {12, 0};

        btnWakeTime.setText(String.format("开机: %02d:%02d", wake[0], wake[1]));
        btnShutTime.setText(String.format("关机: %02d:%02d", shut[0], shut[1]));

        btnWakeTime.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            wake[0] = h; wake[1] = m;
            btnWakeTime.setText(String.format("开机: %02d:%02d", h, m));
        }, wake[0], wake[1], true).show());

        btnShutTime.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            shut[0] = h; shut[1] = m;
            btnShutTime.setText(String.format("关机: %02d:%02d", h, m));
        }, shut[0], shut[1], true).show());

        cbDaily.setOnCheckedChangeListener((btn, checked) -> {
            for (CheckBox cb : dayCbs) {
                cb.setEnabled(!checked);
                if (checked) cb.setChecked(false);
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("添加开关机计划")
                .setView(view)
                .setPositiveButton("保存", null)
                .setNegativeButton("取消", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button pos = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            pos.setOnClickListener(v -> {
                ScheduleItem item = new ScheduleItem();
                item.id = (int) System.currentTimeMillis();
                item.wakeHour = wake[0]; item.wakeMinute = wake[1];
                item.shutHour = shut[0]; item.shutMinute = shut[1];
                item.daily = cbDaily.isChecked();

                boolean hasDay = false;
                for (int i = 0; i < 7; i++) {
                    item.days[i] = dayCbs[i].isChecked();
                    if (item.days[i]) hasDay = true;
                }

                if (!item.daily && !hasDay) {
                    Toast.makeText(this, "请勾选『每天』或选择具体星期", Toast.LENGTH_SHORT).show();
                    return;
                }

                scheduleList.add(item);
                updateAll();
                dialog.dismiss();
            });
        });
        dialog.show();
    }
}
