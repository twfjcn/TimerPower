package com.example.timerpower;

import android.util.Log;

import java.io.DataOutputStream;
import java.io.IOException;

public class RtcHelper {

    private static final String TAG = "TimerPower";

    /** 写入 RTC 唤醒时间（Unix 时间戳，秒），并确保唤醒使能 */
    public static boolean setRtcWake(long timestampSeconds) {
        String cmd =
                "RTC=/sys/class/rtc/rtc0; " +
                "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                "[ -f \"$RTC/wakealarm\" ] || { echo 'no wakealarm node'; exit 1; }; " +
                "echo 0 > $RTC/wakealarm; " +
                "echo " + timestampSeconds + " > $RTC/wakealarm; " +
                "echo enabled > $RTC/device/power/wakeup 2>/dev/null";
        return execSu(cmd);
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
            Log.i(TAG, "execSu code=" + code + " cmd=" + command);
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
