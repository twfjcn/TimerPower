package com.example.timerpower;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;
import java.util.List;

public class ScheduleAdapter extends BaseAdapter {
    private Context ctx;
    private List<ScheduleItem> list;

    public ScheduleAdapter(Context ctx, List<ScheduleItem> list) {
        this.ctx = ctx;
        this.list = list;
    }

    @Override public int getCount() { return list.size(); }
    @Override public Object getItem(int i) { return list.get(i); }
    @Override public long getItemId(int i) { return list.get(i).id; }

    @Override
    public View getView(int i, View view, ViewGroup parent) {
        if (view == null) {
            view = LayoutInflater.from(ctx).inflate(R.layout.item_schedule, parent, false);
        }
        ScheduleItem item = list.get(i);
        TextView tvWake = view.findViewById(R.id.tv_wake);
        TextView tvShut = view.findViewById(R.id.tv_shut);
        TextView tvDays = view.findViewById(R.id.tv_days);

        tvWake.setText(String.format("开机: %02d:%02d", item.wakeHour, item.wakeMinute));
        tvShut.setText(String.format("关机: %02d:%02d", item.shutHour, item.shutMinute));

        if (item.daily) {
            tvDays.setText("每天");
        } else {
            StringBuilder sb = new StringBuilder();
            String[] names = {"一", "二", "三", "四", "五", "六", "日"};
            for (int d = 0; d < 7; d++) {
                if (item.days[d]) sb.append(names[d]).append(" ");
            }
            tvDays.setText(sb.toString().trim());
        }
        return view;
    }
}
