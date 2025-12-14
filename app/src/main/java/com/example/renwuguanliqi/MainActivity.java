package com.example.renwuguanliqi;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public class MainActivity extends AppCompatActivity {
    public static int gbxfc = 0;
    private Handler handler;
    private Runnable runnable;
    private static final int INTERVAL = 500;
    private Test test;
    // 权限请求码（仅保留非Shizuku相关）
    private static final int REQUEST_OVERLAY_PERMISSION = 1001;
    private static final int REQUEST_IGNORE_BATTERY_OPTIMIZATIONS = 1002;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Log.d("MainActivity", "Activity onCreate");

        // 初始化Handler循环
        initHandler();

        // 获取按钮控件
        Button xfcButton = findViewById(R.id.button3);
        Button gbxfcButton = findViewById(R.id.button4);
        Button shellButton = findViewById(R.id.button_shell); // Shell权限按钮（原Shizuku按钮）
        //获取CPU按钮控件
        Button cpuButton = findViewById(R.id.button);
        // 1. 申请忽略电池优化（后台高耗电）权限
        requestBatteryOptimizationPermission();

        // 2. Shell权限申请按钮点击事件（替换原Shizuku逻辑）
        if (shellButton != null) {
            shellButton.setOnClickListener(v -> checkRootAndGetShell());
        }
        //cpu按钮事件
        if (cpuButton != null) {
            cpuButton.setOnClickListener(v -> {
                Toast.makeText(MainActivity.this, "正在切换页面", Toast.LENGTH_SHORT).show();
                //切换CPU界面
                Intent intent = new Intent(MainActivity.this, CPU_Activity.class);
                startActivity(intent);
            });
        }
        // 关闭悬浮窗按钮
        if (gbxfcButton != null) {
            gbxfcButton.setOnClickListener(v -> {
                MainActivity.gbxfc = 1;
                Toast.makeText(MainActivity.this, "关闭悬浮窗指令已发送", Toast.LENGTH_SHORT).show();
            });
        }

        // 悬浮窗按钮事件
        if (xfcButton != null) {
            xfcButton.setOnClickListener(v -> checkAndStartFloatingWindow());
        }

        // 初始化Test类
        test = new Test(this);
    }

    /**
     * 检测Root权限，分场景处理Shell获取
     */
    private void checkRootAndGetShell() {
        if (isDeviceRooted()) {
            // 有Root：直接执行Root Shell命令
            executeRootShellCommand();
        } else {
            // 无Root：生成ADB指令并提示复制
            showADBCommandDialog();
        }
    }

    /**
     * 检测设备是否Root
     */
    private boolean isDeviceRooted() {
        // 检测常见Root路径/指令
        String[] suPaths = {"/system/bin/su", "/system/xbin/su", "/sbin/su", "/vendor/bin/su"};
        for (String path : suPaths) {
            if (new java.io.File(path).exists()) {
                return true;
            }
        }

        // 执行su指令检测
        try {
            Process process = Runtime.getRuntime().exec("su -v");
            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 执行Root Shell命令（替换原Shizuku执行逻辑）
     */
    private void executeRootShellCommand() {
        new Thread(() -> {
            try {
                // Root权限执行Shell命令（示例：获取进程列表）
                String[] command = {"su", "-c", "ps"};
                Process process = Runtime.getRuntime().exec(command);

                // 读取命令输出（可选，验证执行结果）
                String output = getProcessOutput(process.getInputStream());
                Log.d("RootShell", "命令执行结果：\n" + output);

                // 等待命令执行完成
                int resultCode = process.waitFor();
                Log.d("RootShell", "命令执行结果码：" + resultCode);

                // 主线程提示
                runOnUiThread(() -> {
                    if (resultCode == 0) {
                        Toast.makeText(MainActivity.this, "Root Shell命令执行成功", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(MainActivity.this, "Root Shell命令执行失败（权限被拒绝）", Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                Log.e("RootShell", "执行Root命令异常", e);
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Root权限获取失败：" + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    /**
     * 生成ADB指令并显示复制对话框（无Root场景）
     */
    private void showADBCommandDialog() {
        // 生成常用ADB指令（可根据需求修改，示例：授予应用Shell权限/执行进程查询）
        String packageName = getPackageName();
        // 指令1：授予应用悬浮窗权限（示例）
        String adbOverlayCmd = "adb shell settings put secure overlay_enabled_apps " + packageName;
        // 指令2：执行进程查询（核心Shell指令）
        String adbShellCmd = "adb shell ps";
        // 合并指令（换行分隔）
        String adbCommand = adbOverlayCmd + "\n" + adbShellCmd;

        new AlertDialog.Builder(this)
                .setTitle("无Root权限")
                .setMessage("设备未Root，可通过ADB指令执行Shell操作：\n\n" + adbCommand + "\n\n点击「复制」后在电脑端执行ADB指令")
                .setPositiveButton("复制指令", (dialog, which) -> {
                    // 复制到剪贴板
                    copyTextToClipboard("ADB Shell指令", adbCommand);
                    Toast.makeText(MainActivity.this, "ADB指令已复制到剪贴板", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .setNeutralButton("ADB教程", (dialog, which) -> {
                    // 跳转到ADB教程页面（可选）
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://developer.android.com/studio/command-line/adb"));
                    startActivity(intent);
                })
                .show();
    }

    /**
     * 复制文本到剪贴板
     */
    private void copyTextToClipboard(String label, String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText(label, text);
        clipboard.setPrimaryClip(clip);
    }

    /**
     * 获取进程执行输出结果
     */
    private String getProcessOutput(InputStream inputStream) {
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        } catch (Exception e) {
            Log.e("ProcessOutput", "读取输出失败", e);
        }
        return output.toString();
    }

    /**
     * 申请忽略电池优化（后台高耗电）权限
     */
    private void requestBatteryOptimizationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (powerManager == null) return;

            boolean isIgnoring = powerManager.isIgnoringBatteryOptimizations(getPackageName());
            if (!isIgnoring) {
                new AlertDialog.Builder(this)
                        .setTitle("后台权限申请")
                        .setMessage("为保证悬浮窗后台正常运行，需允许忽略电池优化")
                        .setPositiveButton("去设置", (dialog, which) -> {
                            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                            intent.setData(Uri.parse("package:" + getPackageName()));
                            startActivityForResult(intent, REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        }
    }

    /**
     * 检查并启动悬浮窗
     */
    private void checkAndStartFloatingWindow() {
        Log.d("MainActivity", "检查悬浮窗权限");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                showOverlayPermissionDialog();
            } else {
                startFloatingService();
            }
        } else {
            startFloatingService();
        }
    }

    /**
     * 显示悬浮窗权限对话框
     */
    private void showOverlayPermissionDialog() {
        new AlertDialog.Builder(this)
                .setTitle("悬浮窗权限申请")
                .setMessage("需要悬浮窗权限来显示监控信息。\n\n请在弹出的系统页面中允许\"显示在其他应用上层\"权限。")
                .setPositiveButton("去设置", (dialog, which) -> requestOverlayPermission())
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * 请求悬浮窗权限
     */
    private void requestOverlayPermission() {
        try {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, REQUEST_OVERLAY_PERMISSION);
        } catch (Exception e) {
            Log.e("MainActivity", "打开权限设置页面失败", e);
            Toast.makeText(this, "无法打开权限设置页面", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 处理所有权限请求结果
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Log.d("MainActivity", "onActivityResult: " + requestCode);

        switch (requestCode) {
            case REQUEST_OVERLAY_PERMISSION:
                new Handler().postDelayed(() -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        if (Settings.canDrawOverlays(this)) {
                            Log.d("MainActivity", "悬浮窗权限已授予，启动服务");
                            startFloatingService();
                        } else {
                            Log.d("MainActivity", "悬浮窗权限被拒绝");
                            Toast.makeText(this, "悬浮窗权限被拒绝，无法显示悬浮窗", Toast.LENGTH_SHORT).show();
                        }
                    }
                }, 500);
                break;

            case REQUEST_IGNORE_BATTERY_OPTIMIZATIONS:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
                    if (powerManager != null && powerManager.isIgnoringBatteryOptimizations(getPackageName())) {
                        Toast.makeText(this, "后台高耗电权限已授予", Toast.LENGTH_SHORT).show();
                    } else {
                        showBatteryOptimizationDeniedDialog();
                    }
                }
                break;
        }
    }

    /**
     * 电池优化权限被拒绝时提示
     */
    private void showBatteryOptimizationDeniedDialog() {
        new AlertDialog.Builder(this)
                .setTitle("权限被拒绝")
                .setMessage("后台高耗电权限被拒绝，可能导致悬浮窗在后台被关闭。\n\n是否手动去设置？")
                .setPositiveButton("去设置", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_SETTINGS);
                    startActivity(intent);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * 启动悬浮窗服务
     */
    private void startFloatingService() {
        try {
            MainActivity.gbxfc = 0; // 重置关闭标志

            Intent serviceIntent = new Intent(this, FloatingWindowService.class);
            startService(serviceIntent);

            Toast.makeText(this, "启动悬浮窗服务", Toast.LENGTH_SHORT).show();
            Log.d("MainActivity", "服务启动指令已发送");

        } catch (SecurityException e) {
            Log.e("MainActivity", "启动服务权限异常", e);
            Toast.makeText(this, "启动服务失败：权限不足", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e("MainActivity", "启动服务异常", e);
            Toast.makeText(this, "启动服务失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void initHandler() {
        handler = new Handler(Looper.getMainLooper());
        runnable = new Runnable() {
            @Override
            public void run() {
                doSomething();
                handler.postDelayed(this, INTERVAL);
            }
        };
        handler.postDelayed(runnable, INTERVAL);
    }

    private void doSomething() {
        Log.d("Cycle", "每0.5秒执行一次 - " + System.currentTimeMillis());
        updateMemoryInfo();
    }

    private void updateMemoryInfo() {
        TextView tvMemory = findViewById(R.id.textView2);
        if (tvMemory != null && test != null) {
            tvMemory.setText(test.getDetailedMemoryInfo());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 移除Handler回调
        if (handler != null && runnable != null) {
            handler.removeCallbacks(runnable);
        }
        // 已删除Shizuku相关的解绑/监听移除逻辑
    }

    // 内部类Test保持不变

}
class Test {
    private ActivityManager activityManager;
    private Context context;

    public Test(Context context) {
        this.context = context.getApplicationContext();
        this.activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
    }

    // 获取简化内存信息
    public String getMemoryInfo() {
        try {
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);

            long totalMemMB = memoryInfo.totalMem / (1024 * 1024);
            long availMemMB = memoryInfo.availMem / (1024 * 1024);
            long usedMemMB = totalMemMB - availMemMB;
            float usedPercent = (float) usedMemMB / totalMemMB * 100;

            return String.format("内存使用: %.1f%% (%dMB/%dMB)",
                    usedPercent, usedMemMB, totalMemMB);

        } catch (Exception e) {
            return "内存信息获取失败";
        }
    }

    // 获取内存占用百分比（悬浮窗使用）
    public String getFanhui() {
        try {
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            long totalMemBytes = memoryInfo.totalMem;
            long availMemBytes = memoryInfo.availMem;
            long usedMemBytes = totalMemBytes - availMemBytes;

            double usedPercent = (double) usedMemBytes / totalMemBytes * 100;
            return String.format("%.1f", usedPercent);
        } catch (Exception e) {
            return "0.0";
        }
    }

    // 获取详细内存信息（主界面使用）
    public String getDetailedMemoryInfo() {
        try {
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);

            long totalMemBytes = memoryInfo.totalMem;
            long availMemBytes = memoryInfo.availMem;
            long usedMemBytes = totalMemBytes - availMemBytes;

            long totalMemMB = totalMemBytes / (1024 * 1024);
            long availMemMB = availMemBytes / (1024 * 1024);
            long usedMemMB = usedMemBytes / (1024 * 1024);

            double totalMemGB = totalMemBytes / (1024.0 * 1024.0 * 1024.0);
            double availMemGB = availMemBytes / (1024.0 * 1024.0 * 1024.0);
            double usedMemGB = usedMemBytes / (1024.0 * 1024.0 * 1024.0);

            double usedPercent = (double) usedMemBytes / totalMemBytes * 100;
            String percentStr = String.format("%.2f", usedPercent);

            return String.format(
                    "总内存：%d MB (%.2f GB)\n" +
                            "可用内存：%d MB (%.2f GB)\n" +
                            "已用内存：%d MB (%.2f GB)\n" +
                            "占用率：%s%%",
                    totalMemMB, totalMemGB, availMemMB, availMemGB, usedMemMB, usedMemGB, percentStr
            );

        } catch (Exception e) {
            return "内存信息获取失败: " + e.getMessage();
        }
    }
}