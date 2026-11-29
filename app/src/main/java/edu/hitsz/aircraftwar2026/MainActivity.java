package edu.hitsz.aircraftwar2026;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import edu.hitsz.aircraftwar2026.game.ImageManager;

/**
 * 程序入口（迁移步骤 2：资源与图片加载）。
 *
 * <p>本步骤只做一件事：把 Windows 版 {@code src/images/} 下的图片搬进
 * {@code res/drawable}，用 {@link ImageManager} 通过 BitmapFactory 解码，
 * 并在界面上铺一张背景图，确认资源链路通了。</p>
 */
public class MainActivity extends Activity {

    private static final String TAG = "AircraftWar";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 一次性解码全部图片（后续步骤由 BaseGame 在 Surface 创建时调用）
        ImageManager.load(getApplicationContext());

        TextView hint = findViewById(R.id.tv_shell);
        hint.setText("图片资源已通过 res/drawable + BitmapFactory 加载完成");
        Log.d(TAG, "MainActivity onCreate: 资源加载成功，loaded=" + ImageManager.isLoaded());
    }
}
