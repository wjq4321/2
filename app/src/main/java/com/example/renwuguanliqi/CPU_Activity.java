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


/**
 * CPU_Activist - 第二个界面类
 * 这是一个示例的第二个界面，通常用于显示CPU相关信息或其他功能
 */
public class CPU_Activity extends AppCompatActivity {

    private TextView titleTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.cpu_activity);

        // 初始化界面元素
        initializeViews();

        // 接收从上一个界面传递过来的数据
        receiveDataFromPreviousActivity();
    }

    /**
     * 初始化界面中的所有视图元素
     */
    private void initializeViews() {
        titleTextView = findViewById(R.id.textView2);
        //查找cpu控件按钮
        Button cpuButton = findViewById(R.id.button);
        //查找内存控件按钮
        Button ncButton = findViewById(R.id.button2);
        // 设置界面标题
        if (titleTextView != null) {
            titleTextView.setText("CPU 监控界面，但还没做好");
        }
        if (ncButton != null) {
            ncButton.setOnClickListener(v -> {
                Toast.makeText(CPU_Activity.this, "正在切换页面", Toast.LENGTH_SHORT).show();
                //切换回内存界面
                Intent intent = new Intent(CPU_Activity.this, MainActivity.class);
                startActivity(intent);

            });
        }
    }
    //返回内存界面


    /**
     * 接收从上一个界面传递过来的数据
     */
    private void receiveDataFromPreviousActivity() {
        // 获取传递过来的Intent
        Bundle extras = getIntent().getExtras();

        if (extras != null) {
            // 如果有数据传递过来，可以在这里处理
            String message = extras.getString("message", "");
            int cpuUsage = extras.getInt("cpu_usage", 0);

            // 可以使用传递过来的数据更新界面
            // 例如：updateUIWithData(message, cpuUsage);
        }
    }

    /**
     * 更新界面显示的数据
     * @param message 显示的消息
     * @param cpuUsage CPU使用率
     */
    private void updateUIWithData(String message, int cpuUsage) {
        // 这里是更新界面的逻辑
        // 可以根据需要实现具体功能
    }

    /**
     * 当界面恢复时调用
     */
    @Override
    protected void onResume() {
        super.onResume();
        // 界面可见时的逻辑
    }

    /**
     * 当界面暂停时调用
     */
    @Override
    protected void onPause() {
        super.onPause();
        // 界面不可见时的逻辑
    }

    /**
     * 当用户按下返回键时的处理
     */
    @Override
    public void onBackPressed() {
        super.onBackPressed();
        // 可以添加返回动画或其他逻辑
    }
}