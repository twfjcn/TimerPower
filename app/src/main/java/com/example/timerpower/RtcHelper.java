package com.example.timerpower;

import android.util.Log;

import java.io.DataOutputStream;
import java.io.IOException;

public class RtcHelper {

    private static final String TAG = "TimerPower";

    /** 系统关机请求：模拟遥控器关机，走框架层电源管理流程，避免 reboot -p 触发 Amlogic 固件异常 */
    private static final String AM_SHUTDOWN =
            "am start -a android.intent.action.ACTION_REQUEST_SHUTDOWN " +
            "--ez android.intent.extra.KEY_CONFIRM false";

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
     * 一次 su 调用完成：写 RTC 唤醒 → 请求系统关机（模拟遥控器流程）。
     * 使用 am start 触发 ACTION_REQUEST_SHUTDOWN，走框架层电源管理，
     * 避免 reboot -p 直接断电触发 Amlogic BL301 的异常唤醒定时器。
     * wakeSeconds <= 0 时仅请求关机。
     */
    public static boolean shutdownWithWake(long wakeSeconds) {
        String cmd;
        if (wakeSeconds > 0) {
            cmd = "RTC=/sys/class/rtc/rtc0; " +
                  "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                  "[ -f \"$RTC/wakealarm\" ] || { " + AM_SHUTDOWN + "; exit 0; }; " +
                  "echo 0 > $RTC/wakealarm; " +
                  "echo " + wakeSeconds + " > $RTC/wakealarm; " +
                  "echo enabled > $RTC/device/power/wakeup 2>/dev/null; " +
                  "sleep 1; " +
                  AM_SHUTDOWN;
        } else {
            cmd = AM_SHUTDOWN;
        }
        boolean ok = execSu(cmd);
        Log.i(TAG, "shutdownWithWake(" + wakeSeconds + ") -> " + ok);
        return ok;
    }

    /** 单独关机（保留兼容，同样走系统关机流程） */
    public static boolean shutdown() {
        return execSu(AM_SHUTDOWN);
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
