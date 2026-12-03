package com.example.timerpower;

import org.json.JSONException;
import org.json.JSONObject;

public class ScheduleItem {
    public int id;
    public int wakeHour, wakeMinute;
    public int shutHour, shutMinute;
    public boolean[] days = new boolean[7]; // 0=周一 ... 6=周日
    public boolean daily = false;

    public ScheduleItem() {}

    public String toJson() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("id", id);
            obj.put("wh", wakeHour); obj.put("wm", wakeMinute);
            obj.put("sh", shutHour); obj.put("sm", shutMinute);
            obj.put("daily", daily);
            for (int i = 0; i < 7; i++) obj.put("d" + i, days[i]);
        } catch (JSONException e) { e.printStackTrace(); }
        return obj.toString();
    }

    public static ScheduleItem fromJson(String str) {
        try {
            JSONObject obj = new JSONObject(str);
            ScheduleItem item = new ScheduleItem();
            item.id = obj.optInt("id");
            item.wakeHour = obj.optInt("wh"); item.wakeMinute = obj.optInt("wm");
            item.shutHour = obj.optInt("sh"); item.shutMinute = obj.optInt("sm");
            item.daily = obj.optBoolean("daily");
            for (int i = 0; i < 7; i++) item.days[i] = obj.optBoolean("d" + i);
            return item;
        } catch (JSONException e) { return null; }
    }
}
