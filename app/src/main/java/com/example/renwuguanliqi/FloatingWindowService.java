package com.example.renwuguanliqi;

import android.app.ActivityManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import java.util.LinkedList;
import java.util.Queue;

public class FloatingWindowService extends Service {
    // 悬浮窗相关变量
    private WindowManager windowManager;
    private View floatingView;
    private WindowManager.LayoutParams params;
    private TextView textView3, textView4;
    private Test test1;
    private Handler mHandler;
    private Runnable memoryUpdateRunnable;

    // 帧率计算相关变量
    private Choreographer choreographer;
    private long lastFrameTimeNanos = 0;
    private Queue<Long> frameIntervals = new LinkedList<>();
    private static final int MAX_FRAME_SAMPLES = 10;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("FloatingWindow", "服务 onCreate");

        // 直接初始化悬浮窗，移除前台服务启动逻辑
        createFloatingView();
    }

    /**
     * 创建悬浮窗（核心功能）
     */
    private void createFloatingView() {
        try {
            // 检查悬浮窗权限
            if (!hasOverlayPermission()) {
                Log.e("FloatingWindow", "无悬浮窗权限");
                showPermissionToast();
                stopSelf();
                return;
            }

            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
            if (windowManager == null) {
                throw new IllegalStateException("无法获取 WindowManager");
            }

            LayoutInflater inflater = LayoutInflater.from(this);
            floatingView = inflater.inflate(R.layout.float_window, null);

            // 正确设置悬浮窗类型
            int windowType = getWindowType();
            Log.d("FloatingWindow", "使用窗口类型: " + windowType);

            params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    windowType,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                    PixelFormat.TRANSLUCENT
            );

            // 设置初始位置
            DisplayMetrics metrics = getDisplayMetrics();
            params.gravity = Gravity.TOP | Gravity.START;
            params.x = metrics.widthPixels - dpToPx(120);
            params.y = dpToPx(100);

            // 获取控件
            textView3 = floatingView.findViewById(R.id.textView3);
            textView4 = floatingView.findViewById(R.id.textView4);

            // 添加悬浮窗到屏幕
            windowManager.addView(floatingView, params);
            Log.d("FloatingWindow", "悬浮窗添加成功");

            // 初始化监控
            test1 = new Test(this);
            initMemoryUpdateLoop();
            initFpsMonitoring();
            setupTouchAndClickListener();

            Toast.makeText(this, "悬浮窗已创建", Toast.LENGTH_SHORT).show();

        } catch (SecurityException e) {
            Log.e("FloatingWindow", "悬浮窗权限被拒绝", e);
            showPermissionToast();
            stopSelf();
        } catch (WindowManager.BadTokenException e) {
            Log.e("FloatingWindow", "窗口令牌无效", e);
            Toast.makeText(this, "无法创建悬浮窗：系统限制", Toast.LENGTH_LONG).show();
            stopSelf();
        } catch (Exception e) {
            Log.e("FloatingWindow", "创建悬浮窗失败", e);
            Toast.makeText(this, "创建悬浮窗失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            stopSelf();
        }
    }

    /**
     * 获取正确的窗口类型
     */
    private int getWindowType() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            return WindowManager.LayoutParams.TYPE_PHONE;
        }
    }

    /**
     * 检查悬浮窗权限
     */
    private boolean hasOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(this);
        }
        return true; // Android 6.0 以下默认有权限
    }

    /**
     * 显示权限提示
     */
    private void showPermissionToast() {
        Toast.makeText(this,
                "请授予悬浮窗权限：设置->应用管理->找到本应用->允许显示在其他应用上层",
                Toast.LENGTH_LONG).show();
    }

    /**
     * 内存更新循环
     */
    private void initMemoryUpdateLoop() {
        mHandler = new Handler(Looper.getMainLooper());
        memoryUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                try {
                    // 检查关闭指令
                    if (MainActivity.gbxfc == 1) {
                        Log.d("FloatingWindow", "收到关闭指令，停止服务");
                        stopSelf();
                        return;
                    }

                    // 更新内存显示
                    if (textView3 != null && test1 != null) {
                        String memoryInfo = test1.getFanhui();
                        textView3.setText("DRAM:" + memoryInfo + "%");
                    }
                } catch (Exception e) {
                    Log.e("MemoryUpdate", "内存更新错误", e);
                    if (textView3 != null) {
                        textView3.setText("内存更新失败");
                    }
                } finally {
                    // 确保循环继续
                    if (mHandler != null) {
                        mHandler.postDelayed(this, 300);
                    }
                }
            }
        };
        mHandler.post(memoryUpdateRunnable);
    }

    /**
     * 帧率监控初始化
     */
    private void initFpsMonitoring() {
        try {
            choreographer = Choreographer.getInstance();
            choreographer.postFrameCallback(frameCallback);
        } catch (Exception e) {
            Log.e("FPSMonitor", "帧率监控初始化失败", e);
        }
    }

    private Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            try {
                if (lastFrameTimeNanos != 0) {
                    long frameIntervalNanos = frameTimeNanos - lastFrameTimeNanos;
                    frameIntervals.add(frameIntervalNanos);

                    if (frameIntervals.size() > MAX_FRAME_SAMPLES) {
                        frameIntervals.poll();
                    }

                    long totalInterval = 0;
                    for (long interval : frameIntervals) {
                        totalInterval += interval;
                    }

                    if (!frameIntervals.isEmpty()) {
                        long avgIntervalNanos = totalInterval / frameIntervals.size();
                        float fps = 1_000_000_000f / avgIntervalNanos;

                        if (textView4 != null) {
                            textView4.setText(String.format("FPS: %.1f", fps));
                        }
                    }
                }
                lastFrameTimeNanos = frameTimeNanos;

                // 继续监听下一帧
                if (choreographer != null) {
                    choreographer.postFrameCallback(this);
                }
            } catch (Exception e) {
                Log.e("FPSMonitor", "帧率计算错误", e);
            }
        }
    };

    /**
     * 设置触摸事件（拖动+点击）
     */
    private void setupTouchAndClickListener() {
        floatingView.setOnTouchListener(new View.OnTouchListener() {
            private int lastX, lastY;
            private int paramX, paramY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        lastX = (int) event.getRawX();
                        lastY = (int) event.getRawY();
                        paramX = params.x;
                        paramY = params.y;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) event.getRawX() - lastX;
                        int dy = (int) event.getRawY() - lastY;
                        params.x = paramX + dx;
                        params.y = paramY + dy;

                        // 限制在屏幕内
                        DisplayMetrics metrics = getDisplayMetrics();
                        params.x = Math.max(0, Math.min(params.x, metrics.widthPixels - v.getWidth()));
                        params.y = Math.max(0, Math.min(params.y, metrics.heightPixels - v.getHeight()));

                        windowManager.updateViewLayout(floatingView, params);
                        return true;

                    case MotionEvent.ACTION_UP:
                        // 点击事件处理（位移小于10像素视为点击）
                        if (Math.abs(event.getRawX() - lastX) < 10 &&
                                Math.abs(event.getRawY() - lastY) < 10) {
                            // 可在此添加点击悬浮窗的自定义逻辑
                        } else {
                            // 记录移动后的位置
                            lastX = (int) event.getRawX();
                            lastY = (int) event.getRawY();
                            paramX = params.x;
                            paramY = params.y;
                        }
                        return true;
                }
                return false;
            }
        });
    }

    /**
     * 工具方法：获取显示指标
     */
    private DisplayMetrics getDisplayMetrics() {
        DisplayMetrics metrics = new DisplayMetrics();
        if (windowManager != null) {
            windowManager.getDefaultDisplay().getMetrics(metrics);
        }
        return metrics;
    }

    /**
     * 工具方法：dp转px
     */
    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d("FloatingWindow", "服务 onDestroy");

        // 停止内存更新
        if (mHandler != null && memoryUpdateRunnable != null) {
            mHandler.removeCallbacks(memoryUpdateRunnable);
        }

        // 停止帧率监控
        if (choreographer != null && frameCallback != null) {
            choreographer.removeFrameCallback(frameCallback);
        }

        // 移除悬浮窗
        if (floatingView != null && windowManager != null) {
            try {
                windowManager.removeView(floatingView);
                Log.d("FloatingWindow", "悬浮窗已移除");
            } catch (Exception e) {
                Log.e("FloatingWindow", "移除悬浮窗失败", e);
            }
        }

        // 重置关闭标志
        MainActivity.gbxfc = 0;

        Toast.makeText(this, "悬浮窗已关闭", Toast.LENGTH_SHORT).show();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}