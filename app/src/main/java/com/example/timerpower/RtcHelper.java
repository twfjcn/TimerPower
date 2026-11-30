package com.example.timerpower;

import android.util.Log;

import java.io.DataOutputStream;
import java.io.IOException;

public class RtcHelper {

    private static final String TAG = "TimerPower";

    /**
     * 进入 suspend-to-RAM，并在 secondsFromNow 秒后由 RTC 唤醒。
     *
     * 优先使用 rtcwake -m mem -s N。
     * 如果固件没有内置 rtcwake，回退到：
     *   1. 写入 /sys/class/rtc/rtc0/wakealarm
     *   2. echo mem > /sys/power/state
     */
    public static boolean suspendUntil(long secondsFromNow) {
        if (secondsFromNow <= 0) {
            Log.w(TAG, "suspendUntil: secondsFromNow <= 0, 跳过 suspend");
            return false;
        }

        // 方案 A: rtcwake（首选）
        String rtcwakeCmd = "rtcwake -m mem -s " + secondsFromNow + " -v";
        if (execSu(rtcwakeCmd)) {
            Log.i(TAG, "rtcwake 成功，suspend " + secondsFromNow + " 秒");
            return true;
        }

        // 方案 B: 手动写 wakealarm + /sys/power/state
        Log.w(TAG, "rtcwake 不可用，尝试手动写入 wakealarm + /sys/power/state");
        return manualSuspend(secondsFromNow);
    }

    /**
     * 保底方案：先清除旧闹钟，再写入未来时间戳，最后进入 mem suspend。
     * 节点优先使用 /sys/class/rtc/rtc0，如果不存在则尝试 rtc1。
     */
    private static boolean manualSuspend(long secondsFromNow) {
        long wakeTimestamp = System.currentTimeMillis() / 1000 + secondsFromNow;

        String cmd =
                "RTC=/sys/class/rtc/rtc0; " +
                "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                "[ -f \"$RTC/wakealarm\" ] || { echo 'no wakealarm node'; exit 1; }; " +
                "echo 0 > $RTC/wakealarm; " +
                "echo " + wakeTimestamp + " > $RTC/wakealarm; " +
                "echo mem > /sys/power/state";

        boolean ok = execSu(cmd);
        Log.i(TAG, "manualSuspend 结果: " + ok);
        return ok;
    }

    // 保留给 MainActivity 使用（设置开机时间时可选写入 RTC，作为冗余）
    public static boolean setRtcWake(long timestampSeconds) {
        String cmd =
                "RTC=/sys/class/rtc/rtc0; " +
                "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                "[ -f \"$RTC/wakealarm\" ] || exit 1; " +
                "echo 0 > $RTC/wakealarm; " +
                "echo " + timestampSeconds + " > $RTC/wakealarm";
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
            int exitCode = process.exitValue();
            Log.i(TAG, "execSu exitCode=" + exitCode + ", cmd=" + command);
            return exitCode == 0;
        } catch (IOException | InterruptedException e) {
            Log.e(TAG, "execSu 异常", e);
            return false;
        } finally {
            try { if (os != null) os.close(); } catch (IOException ignored) {}
            if (process != null) process.destroy();
        }
    }
}
