package com.example.timerpower;

import android.util.Log;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

public class RtcHelper {

    private static final String TAG = "TimerPower";

    /**
     * 系统关机命令。
     * svc power shutdown 直接调用 Android PowerManager 服务，比 am start 权限限制少，
     * 且走框架层电源管理，避免 reboot -p 的内核直接断电路径。
     * 备选（如果 svc 不可用）："input keyevent 26" 或回退 "reboot -p"。
     */
    private static final String SHUTDOWN_CMD = "svc power shutdown";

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
     * 一次 su 调用完成：写 RTC 唤醒 → sleep 1 等待持久化 → 请求系统关机。
     * wakeSeconds <= 0 时仅请求关机。
     */
    public static boolean shutdownWithWake(long wakeSeconds) {
        String cmd;
        if (wakeSeconds > 0) {
            cmd = "RTC=/sys/class/rtc/rtc0; " +
                  "[ -f \"$RTC/wakealarm\" ] || RTC=/sys/class/rtc/rtc1; " +
                  "[ -f \"$RTC/wakealarm\" ] || { " + SHUTDOWN_CMD + "; exit 0; }; " +
                  "echo 0 > $RTC/wakealarm; " +
                  "echo " + wakeSeconds + " > $RTC/wakealarm; " +
                  "echo enabled > $RTC/device/power/wakeup 2>/dev/null; " +
                  "sleep 1; " +
                  SHUTDOWN_CMD;
        } else {
            cmd = SHUTDOWN_CMD;
        }
        boolean ok = execSu(cmd);
        Log.i(TAG, "shutdownWithWake(" + wakeSeconds + ") -> " + ok);
        return ok;
    }

    /** 单独关机（保留兼容，同样走系统关机流程） */
    public static boolean shutdown() {
        return execSu(SHUTDOWN_CMD);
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
     * 便于在 adb logcat -s TimerPower 中看到 svc / am 的真实报错。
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
