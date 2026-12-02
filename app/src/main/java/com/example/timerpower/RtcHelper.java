package com.example.timerpower;

import android.util.Log;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

public class RtcHelper {

    private static final String TAG = "TimerPower";

    /**
     * 进入 suspend-to-RAM 睡眠。
     * 不再使用 reboot -p / svc power shutdown / am start，
     * 避免 Amlogic 固件（BL301）在关机路径上的异常唤醒缺陷。
     * 主界面仍显示“关机时间”，但底层是睡眠，靠 RTC 唤醒。
     */
    private static final String SUSPEND_CMD = "echo mem > /sys/power/state";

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
     * 一次 su 调用完成：写 RTC 唤醒 → sleep 1 等待持久化 → 进入 suspend-to-RAM。
     * wakeSeconds <= 0 时仅进入睡眠（需手动按键唤醒）。
     */
    public static boolean shutdownWithWake(long wakeSeconds) {
        String cmd;
        if (wakeSeconds > 0) {
            cmd = "RTC=/sys/class/rtc/rtc0; " +
                  "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                  "[ -f \"$RTC/wakealarm\" ] || { " + SUSPEND_CMD + "; exit 0; }; " +
                  "echo 0 > $RTC/wakealarm; " +
                  "echo " + wakeSeconds + " > $RTC/wakealarm; " +
                  "echo enabled > $RTC/device/power/wakeup 2>/dev/null; " +
                  "sleep 1; " +
                  SUSPEND_CMD;
        } else {
            cmd = SUSPEND_CMD;
        }
        boolean ok = execSu(cmd);
        Log.i(TAG, "shutdownWithWake(" + wakeSeconds + ") [suspend mem] -> " + ok);
        return ok;
    }

    /** 单独触发睡眠（保留兼容旧调用，行为与 shutdownWithWake(0) 一致） */
    public static boolean shutdown() {
        return execSu(SUSPEND_CMD);
    }

    public static boolean clearRtcWake() {
        String cmd =
                "RTC=/sys/class/rtc/rtc0; " +
                "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                "[ -f \"$RTC/wakealarm\" ] || exit 1; " +
                "echo 0 > $RTC/wakealarm";
        return execSu(cmd);
    }

    /**
     * 执行 su 命令，并把 stdout/stderr 都写入日志，
     * 便于在 adb logcat -s TimerPower 中看到真实报错。
     */
    private static boolean execSu(String command) {
        Process process = null;
        DataOutputStream os = null;
        BufferedReader reader = null;
        try {
            process = Runtime.getRuntime().exec("su");
            os = new DataOutputStream(process.getOutputStream());
            os.writeBytes(command + "\n");
            os.writeBytes("exit\n");
            os.flush();

            // 读走 stdout+stderr，避免缓冲区满导致 waitFor 阻塞
            reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                Log.i(TAG, "shell: " + line);
            }

            process.waitFor();
            int code = process.exitValue();
            Log.i(TAG, "execSu code=" + code);
            return code == 0;
        } catch (IOException | InterruptedException e) {
            Log.e(TAG, "execSu 异常", e);
            return false;
        } finally {
            try { if (reader != null) reader.close(); } catch (IOException ignored) {}
            try { if (os != null) os.close(); } catch (IOException ignored) {}
            if (process != null) process.destroy();
        }
    }
}
