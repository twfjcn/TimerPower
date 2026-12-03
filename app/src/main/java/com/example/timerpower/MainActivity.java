package com.example.timerpower;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private List<ScheduleItem> scheduleList;
    private List<ScheduleItem> displayList;
    private ScheduleAdapter adapter;
    private ListView listView;
    private TextView tvNextInfo;
    private int filterType = 0;
    private int lastFocusedFilterId = R.id.rb_cur; // 记录最后聚焦的筛选按钮ID

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        listView = findViewById(R.id.list_view);
        tvNextInfo = findViewById(R.id.tv_next_info);

        findViewById(R.id.btn_add).setOnClickListener(v -> showAddDialog());
        findViewById(R.id.btn_reset).setOnClickListener(v -> showResetDialog());

        loadData();
        setupFilter();
        setupListActions();
    }

    private void setupFilter() {
        int[] rbIds = {R.id.rb_cur, R.id.rb_daily, R.id.rb_mon, R.id.rb_tue, R.id.rb_wed, R.id.rb_thu, R.id.rb_fri, R.id.rb_sat, R.id.rb_sun};
        for (int i = 0; i < rbIds.length; i++) {
            final int type = i;
            RadioButton rb = findViewById(rbIds[i]);
            rb.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) {
                    // 记录当前获得焦点的按钮ID
                    lastFocusedFilterId = rb.getId();
                    rb.setChecked(true);
                    filterType = type;
                    refreshList();
                }
            });
        }
    }

    private void setupListActions() {
        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            showDeleteDialog(position);
            return true;
        });
    }

    /** 
     * 拦截按键事件：
     * 1. 菜单键删除计划
     * 2. 从列表第一项按上键时，强制回到记录的那个筛选按钮
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            // 处理菜单键删除
            if (event.getKeyCode() == KeyEvent.KEYCODE_MENU) {
                View focusedView = getCurrentFocus();
                if (focusedView != null && focusedView.getParent() == listView) {
                    int pos = listView.getPositionForView(focusedView);
                    if (pos != ListView.INVALID_POSITION) {
                        showDeleteDialog(pos);
                        return true;
                    }
                }
            }
            
            // 处理列表最上方按上键回到原处
            if (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP) {
                View currentFocus = getCurrentFocus();
                if (currentFocus != null && currentFocus.getParent() == listView) {
                    int pos = listView.getPositionForView(currentFocus);
                    if (pos == 0) { // 如果当前焦点在列表的第一项
                        View target = findViewById(lastFocusedFilterId);
                        if (target != null) {
                            target.requestFocus();
                            return true; // 拦截事件，直接跳到原筛选按钮
                        }
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void showDeleteDialog(int pos) {
        ScheduleItem item = displayList.get(pos);
        new AlertDialog.Builder(this)
                .setTitle("删除计划")
                .setMessage(String.format("确定删除这条计划吗？\n(开机: %02d:%02d, 关机: %02d:%02d)", item.wakeHour, item.wakeMinute, item.shutHour, item.shutMinute))
                .setPositiveButton("删除", (d, w) -> {
                    scheduleList.remove(item);
                    updateAll();
                }).setNegativeButton("取消", null).show();
    }

    private void showResetDialog() {
        new AlertDialog.Builder(this)
                .setTitle("重置计划")
                .setMessage("警告：此操作将清除所有定时开关机计划，并取消已设定的系统闹钟。确认重置吗？")
                .setPositiveButton("确认重置", (d, w) -> {
                    scheduleList.clear();
                    updateAll();
                    Toast.makeText(this, "所有计划已重置", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void loadData() {
        scheduleList = ScheduleManager.loadList(this);
        displayList = new ArrayList<>();
        adapter = new ScheduleAdapter(this, displayList);
        listView.setAdapter(adapter);
        refreshList();
    }

    private void refreshList() {
        displayList.clear();
        for (ScheduleItem item : scheduleList) {
            if (filterType == 0) {
                displayList.add(item);
            } else if (filterType == 1 && item.daily) {
                displayList.add(item);
            } else if (filterType >= 2 && filterType <= 8) {
                int dayIdx = filterType - 2;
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

        final int[] wakeTime = {9, 0};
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

        // 加减按钮逻辑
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
