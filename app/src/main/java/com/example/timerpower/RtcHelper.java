package com.example.timerpower;

import android.util.Log;

import java.io.DataOutputStream;
import java.io.IOException;

public class RtcHelper {

    private static final String TAG = "TimerPower";

    /** 写入 RTC 唤醒时间（Unix 秒），供 MainActivity / BootReceiver 使用。写完立即返回。 */
    public static boolean setRtcWake(long timestampSeconds) {
        String cmd =
                "RTC=/sys/class/rtc/rtc0; " +
                "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                "[ -f \"$RTC/wakealarm\" ] || { echo 'no wakealarm node'; exit 1; }; " +
                "echo 0 > $RTC/wakealarm; " +
                "echo " + timestampSeconds + " > $RTC/wakealarm; " +
                "echo enabled > $RTC/device/power/wakeup 2>/dev/null";
        boolean ok = execSu(cmd);
        Log.i(TAG, "setRtcWake(" + timestampSeconds + ") -> " + ok);
        return ok;
    }

    /**
     * 一次 su 调用完成：写 RTC 唤醒 → shell 内 sleep 1 秒等待持久化 → 关机。
     * shell 内 sleep 不会让 BroadcastReceiver 超时（总耗时约 1~2 秒）。
     * wakeSeconds <= 0 时只关机。
     */
    public static boolean shutdownWithWake(long wakeSeconds) {
        String cmd;
        if (wakeSeconds > 0) {
            cmd = "RTC=/sys/class/rtc/rtc0; " +
                  "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                  "[ -f \"$RTC/wakealarm\" ] || { reboot -p; exit 0; }; " +
                  "echo 0 > $RTC/wakealarm; " +
                  "echo " + wakeSeconds + " > $RTC/wakealarm; " +
                  "echo enabled > $RTC/device/power/wakeup 2>/dev/null; " +
                  "sleep 1; " +
                  "reboot -p";
        } else {
            cmd = "reboot -p";
        }
        boolean ok = execSu(cmd);
        Log.i(TAG, "shutdownWithWake(" + wakeSeconds + ") -> " + ok);
        return ok;
    }

    /** 单独关机（保留兼容旧调用） */
    public static boolean shutdown() {
        return execSu("reboot -p\n");
    }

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
            Log.i(TAG, "execSu code=" + code);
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
