package com.example.timerpower;

import android.util.Log;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

public class RtcHelper {

    private static final String TAG = "TimerPower";

    /** 模拟遥控器电源键：关闭屏幕/进入待机，系统保持运行 */
    public static boolean standby() {
        return execSu("input keyevent 26");
    }

    /** 重启系统：从头启动，遥控器和 USB 恢复正常 */
    public static boolean rebootSystem() {
        return execSu("reboot");
    }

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

            reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                Log.i(TAG, "shell: " + line);
            }

            process.waitFor();
            int code = process.exitValue();
            Log.i(TAG, "execSu code=" + code + " cmd=" + command);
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
