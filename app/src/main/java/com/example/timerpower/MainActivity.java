package com.example.timerpower;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private List<ScheduleItem> scheduleList;   // 全部计划
    private List<ScheduleItem> displayList;    // 当前过滤后展示的计划
    private ScheduleAdapter adapter;
    private ListView listView;
    private TextView tvNextInfo;
    private RadioGroup rgFilter;
    private int filterType = 0; // 0=当前(全部), 1=每天, 2~8=周一~周日

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        listView = findViewById(R.id.list_view);
        tvNextInfo = findViewById(R.id.tv_next_info);
        rgFilter = findViewById(R.id.rg_filter);

        loadData();

        findViewById(R.id.btn_add).setOnClickListener(v -> showAddDialog());

        // 筛选逻辑
        rgFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_cur) filterType = 0;
            else if (checkedId == R.id.rb_daily) filterType = 1;
            else if (checkedId == R.id.rb_mon) filterType = 2;
            else if (checkedId == R.id.rb_tue) filterType = 3;
            else if (checkedId == R.id.rb_wed) filterType = 4;
            else if (checkedId == R.id.rb_thu) filterType = 5;
            else if (checkedId == R.id.rb_fri) filterType = 6;
            else if (checkedId == R.id.rb_sat) filterType = 7;
            else if (checkedId == R.id.rb_sun) filterType = 8;
            refreshList();
        });

        // 菜单键删除
        listView.setOnItemClickListener((parent, view, position, id) -> {
            // 什么都不做，留给 KeyListener
        });
    }

    private void loadData() {
        scheduleList = ScheduleManager.loadList(this);
        displayList = new ArrayList<>();
        adapter = new ScheduleAdapter(this, displayList);
        listView.setAdapter(adapter);
        
        // 给ListView中的每一项绑定菜单键监听
        listView.setOnHierarchyChangeListener(new android.view.ViewGroup.OnHierarchyChangeListener() {
            @Override
            public void onChildViewAdded(View parent, View child) {
                child.setOnKeyListener((v, keyCode, event) -> {
                    if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_MENU) {
                        int pos = listView.getPositionForView(v);
                        if (pos != ListView.INVALID_POSITION) {
                            showDeleteDialog(pos);
                        }
                        return true;
                    }
                    return false;
                });
            }
            @Override
            public void onChildViewRemoved(View parent, View child) {}
        });

        refreshList();
    }

    private void showDeleteDialog(int pos) {
        ScheduleItem item = displayList.get(pos);
        new AlertDialog.Builder(this)
                .setTitle("删除计划")
                .setMessage(String.format("确定删除这条开关机计划吗？\n(开机: %02d:%02d, 关机: %02d:%02d)", item.wakeHour, item.wakeMinute, item.shutHour, item.shutMinute))
                .setPositiveButton("删除", (d, w) -> {
                    scheduleList.remove(item);
                    updateAll();
                }).setNegativeButton("取消", null).show();
    }

    private void refreshList() {
        displayList.clear();
        for (ScheduleItem item : scheduleList) {
            if (filterType == 0) {
                displayList.add(item);
            } else if (filterType == 1 && item.daily) {
                displayList.add(item);
            } else if (filterType >= 2 && filterType <= 8) {
                int dayIdx = filterType - 2; // 0=周一
                if (item.days[dayIdx]) displayList.add(item);
            }
        }
        adapter.notifyDataSetChanged();
        updateInfoText();
    }

    private void updateAll() {
        ScheduleManager.saveList(this, scheduleList);
        refreshList();
        ScheduleManager.applySchedules(this);
    }

    private void updateInfoText() {
        long nextShut = ScheduleManager.getNextShutdownMillis(this);
        long nextWake = ScheduleManager.getNextWakeMillis(this);

        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());
        String strShut = nextShut > 0 ? sdf.format(new Date(nextShut)) : "无";
        String strWake = nextWake > 0 ? sdf.format(new Date(nextWake)) : "无";

        tvNextInfo.setText("将执行的开关机信息:\n关机: " + strShut + "\n开机: " + strWake);
    }

    private void showAddDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_schedule, null);

        // 开机时间数组 (时, 分)
        final int[] wakeTime = {9, 0};
        // 关机时间数组 (时, 分)
        final int[] shutTime = {12, 0};

        TextView tvWakeH = view.findViewById(R.id.tv_wake_h);
        TextView tvWakeM = view.findViewById(R.id.tv_wake_m);
        TextView tvShutH = view.findViewById(R.id.tv_shut_h);
        TextView tvShutM = view.findViewById(R.id.tv_shut_m);
        CheckBox cbDaily = view.findViewById(R.id.cb_daily);
        CheckBox[] dayCbs = new CheckBox[]{
            view.findViewById(R.id.cb_mon), view.findViewById(R.id.cb_tue),
            view.findViewById(R.id.cb_wed), view.findViewById(R.id.cb_thu),
            view.findViewById(R.id.cb_fri), view.findViewById(R.id.cb_sat),
            view.findViewById(R.id.cb_sun)
        };

        // --- 时间加减逻辑 ---
        view.findViewById(R.id.btn_wake_h_plus).setOnClickListener(v -> {
            wakeTime[0] = (wakeTime[0] + 1) % 24;
            tvWakeH.setText(String.format("%02d", wakeTime[0]));
        });
        view.findViewById(R.id.btn_wake_h_minus).setOnClickListener(v -> {
            wakeTime[0] = (wakeTime[0] - 1 + 24) % 24;
            tvWakeH.setText(String.format("%02d", wakeTime[0]));
        });
        view.findViewById(R.id.btn_wake_m_plus).setOnClickListener(v -> {
            wakeTime[1] = (wakeTime[1] + 1) % 60;
            tvWakeM.setText(String.format("%02d", wakeTime[1]));
        });
        view.findViewById(R.id.btn_wake_m_minus).setOnClickListener(v -> {
            wakeTime[1] = (wakeTime[1] - 1 + 60) % 60;
            tvWakeM.setText(String.format("%02d", wakeTime[1]));
        });

        view.findViewById(R.id.btn_shut_h_plus).setOnClickListener(v -> {
            shutTime[0] = (shutTime[0] + 1) % 24;
            tvShutH.setText(String.format("%02d", shutTime[0]));
        });
        view.findViewById(R.id.btn_shut_h_minus).setOnClickListener(v -> {
            shutTime[0] = (shutTime[0] - 1 + 24) % 24;
            tvShutH.setText(String.format("%02d", shutTime[0]));
        });
        view.findViewById(R.id.btn_shut_m_plus).setOnClickListener(v -> {
            shutTime[1] = (shutTime[1] + 1) % 60;
            tvShutM.setText(String.format("%02d", shutTime[1]));
        });
        view.findViewById(R.id.btn_shut_m_minus).setOnClickListener(v -> {
            shutTime[1] = (shutTime[1] - 1 + 60) % 60;
            tvShutM.setText(String.format("%02d", shutTime[1]));
        });

        // 每天勾选联动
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
                item.wakeHour = wakeTime[0]; item.wakeMinute = wakeTime[1];
                item.shutHour = shutTime[0]; item.shutMinute = shutTime[1];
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
