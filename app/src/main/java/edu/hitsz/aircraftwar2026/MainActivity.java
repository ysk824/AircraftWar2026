package edu.hitsz.aircraftwar2026;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;

/**
 * 程序入口（迁移步骤 1：空壳先跑起来）。
 *
 * <p>Windows 版的入口是 {@code Main.main()}：创建 JFrame、设置 512x768 固定窗口、
 * 用 CardLayout 管理页面。Android 上没有 JFrame，入口是整个应用唯一的 Activity，
 * 由系统在点击图标后创建并调用 {@link #onCreate(Bundle)}。</p>
 *
 * <p>本步骤只验证：能编译、能安装、能启动、Logcat 无红色错误。</p>
 */
public class MainActivity extends Activity {

    private static final String TAG = "AircraftWar";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "MainActivity onCreate: 空壳启动成功");
        setContentView(R.layout.activity_main);
    }
}
