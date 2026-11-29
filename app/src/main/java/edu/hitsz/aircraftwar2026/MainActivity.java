package edu.hitsz.aircraftwar2026;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

import edu.hitsz.aircraftwar2026.game.NormalGame;

/**
 * 程序入口（迁移步骤 3：游戏循环）。
 *
 * <p>Windows 版在 {@code Main.main()} 里 new 一个 JFrame 并 add 游戏面板；
 * Android 版在 Activity 里直接把 {@link NormalGame}（SurfaceView）作为内容视图。</p>
 */
public class MainActivity extends Activity {

    private static final String TAG = "AircraftWar";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "MainActivity onCreate: 启动游戏场景（Normal）");
        // 直接使用 SurfaceView 作为内容视图，不走 XML 布局
        setContentView(new NormalGame(this));
        // 注意：必须先 setContentView 再取 InsetsController。
        // 装饰视图（DecorView）在 setContentView 之后才创建，
        // 提前调用 getWindow().getInsetsController() 会抛
        // NullPointerException: DecorView.getWindowInsetsController() on a null object reference
        hideSystemUi();
    }

    /**
     * 全屏沉浸：隐藏状态栏与导航栏，避免游戏画面被挤压。
     */
    private void hideSystemUi() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setDecorFitsSystemWindows(false);
        WindowInsetsController controller = getWindow().getInsetsController();
        if (controller != null) {
            controller.hide(WindowInsets.Type.systemBars());
            controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }
}
