package com.example.timerpower;

import java.io.DataOutputStream;
import java.io.IOException;

public class RtcHelper {

    // 写入 RTC 唤醒时间（Unix 时间戳，单位：秒）
    public static boolean setRtcWake(long timestampSeconds) {
        String cmd = "echo 0 > /sys/class/rtc/rtc0/wakealarm\n" +
                "echo " + timestampSeconds + " > /sys/class/rtc/rtc0/wakealarm\n" +
                "echo enabled > /sys/class/rtc/rtc0/device/power/wakeup\n";
        return execSu(cmd);
    }

    // 执行真正的关机（root）
    public static boolean shutdown() {
        return execSu("reboot -p\n");
    }

    // 清除 RTC 唤醒（可选，避免冲突）
    public static boolean clearRtcWake() {
        return execSu("echo 0 > /sys/class/rtc/rtc0/wakealarm\n");
    }

    private static boolean execSu(String command) {
        Process process = null;
        DataOutputStream os = null;
        try {
            process = Runtime.getRuntime().exec("su");
            os = new DataOutputStream(process.getOutputStream());
            os.writeBytes(command);
            os.writeBytes("exit\n");
            os.flush();
            process.waitFor();
            return process.exitValue() == 0;
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
            return false;
        } finally {
            try { if (os != null) os.close(); } catch (IOException ignored) {}
            if (process != null) process.destroy();
        }
    }
}
