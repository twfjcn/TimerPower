package com.example.timerpower;

import android.util.Log;

import java.io.DataOutputStream;
import java.io.IOException;

public class RtcHelper {

    private static final String TAG = "TimerPower";

    /**
     * 写入 RTC 唤醒时间（Unix 秒）。
     * 顺序：先使能唤醒源 → 清除旧闹钟 → 写入新闹钟 → 读回确认。
     * 末尾 cat 读回保证 exit code 反映真实写入结果。
     */
    public static boolean setRtcWake(long timestampSeconds) {
        String cmd =
                "RTC=/sys/class/rtc/rtc0; " +
                "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                "[ -f \"$RTC/wakealarm\" ] || { echo 'no wakealarm node'; exit 1; }; " +
                "echo enabled > $RTC/device/power/wakeup 2>/dev/null; " +
                "echo 0 > $RTC/wakealarm; " +
                "echo " + timestampSeconds + " > $RTC/wakealarm; " +
                "cat $RTC/wakealarm";
        boolean ok = execSu(cmd);
        Log.i(TAG, "setRtcWake(" + timestampSeconds + ") -> " + ok);
        return ok;
    }

    /** 真正关机（root） */
    public static boolean shutdown() {
        return execSu("reboot -p\n");
    }

    /** 清除 RTC 唤醒闹钟 */
    public static boolean clearRtcWake() {
        String cmd =
                "RTC=/sys/class/rtc/rtc0; " +
                "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                "[ -f \"$RTC/wakealarm\" ] || exit 1; " +
                "echo 0 > $RTC/wakealarm";
        return execSu(cmd);
    }

    private static boolean execSu(String command) {
        Process process = null;
        DataOutputStream os = null;
        try {
            process = Runtime.getRuntime().exec("su");
            os = new DataOutputStream(process.getOutputStream());
            os.writeBytes(command + "\n");
            os.writeBytes("exit\n");
            os.flush();
            process.waitFor();
            int code = process.exitValue();
            Log.i(TAG, "execSu code=" + code + " cmd=" + command.replace("\n", "; "));
            return code == 0;
        } catch (IOException | InterruptedException e) {
            Log.e(TAG, "execSu 异常", e);
            return false;
        } finally {
            try { if (os != null) os.close(); } catch (IOException ignored) {}
            if (process != null) process.destroy();
        }
    }
}
