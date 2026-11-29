package edu.hitsz.aircraftwar2026;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.Switch;

import edu.hitsz.aircraftwar2026.data.Prefs;
import edu.hitsz.aircraftwar2026.music.MyMediaPlayer;
import edu.hitsz.aircraftwar2026.music.MySoundPool;

/**
 * 难度选择页面（实验三：页面开发 + 控件事件监听 + Intent 页面跳转与数据传递）。
 *
 * <p>Windows 版的主菜单是 {@code StartMenu}（Swing 面板 + CardLayout 切页）；
 * Android 版换成独立的 Activity + XML 布局，选完难度用 {@link Intent} 跳到
 * {@link GameActivity}，难度通过 {@code putExtra()} 传递。</p>
 *
 * <p>事件处理用的是"Activity 实现 OnClickListener + 注册 this"的方式（与课程讲的第一种写法一致），
 * 音乐开关则用 {@link CompoundButton.OnCheckedChangeListener} 匿名内部类。</p>
 */
public class MainActivity extends Activity implements View.OnClickListener {

    private static final String TAG = "AircraftWar";

    private Prefs prefs;
    private Switch musicSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = new Prefs(this);

        // 预加载音效（只加载一次，后续 play() 没有启动延迟）
        MySoundPool.init(this);

        musicSwitch = findViewById(R.id.sw_music);
        musicSwitch.setChecked(prefs.isMusicEnabled());
        musicSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                prefs.setMusicEnabled(isChecked);
                MyMediaPlayer.setEnabled(isChecked);
                MySoundPool.setEnabled(isChecked);
                if (isChecked) {
                    MyMediaPlayer.playBgm(MainActivity.this, R.raw.bgm);
                }
                Log.d(TAG, "音乐开关 -> " + isChecked);
            }
        });

        findViewById(R.id.btn_easy).setOnClickListener(this);
        findViewById(R.id.btn_normal).setOnClickListener(this);
        findViewById(R.id.btn_hard).setOnClickListener(this);
        // 排行榜入口（实验四）
        findViewById(R.id.btn_rank).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, RankActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从游戏/排行榜返回时恢复菜单 BGM
        MyMediaPlayer.setEnabled(prefs.isMusicEnabled());
        MySoundPool.setEnabled(prefs.isMusicEnabled());
        if (prefs.isMusicEnabled()) {
            MyMediaPlayer.playBgm(this, R.raw.bgm);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        MyMediaPlayer.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 只有真正退出应用（而不是旋转/跳转）时才释放音频资源。
        // 子页面（GameActivity）的 onDestroy 早于/晚于本页面都可能发生，
        // 音频统一交给入口 Activity 收尾，避免"回到菜单音乐被释放掉"。
        if (isFinishing()) {
            MyMediaPlayer.release();
            MySoundPool.release();
        }
    }

    /**
     * 难度按钮点击 → 携带难度跳转到游戏场景。
     */
    @Override
    public void onClick(View view) {
        String difficulty;
        int id = view.getId();
        if (id == R.id.btn_easy) {
            difficulty = "Easy";
        } else if (id == R.id.btn_hard) {
            difficulty = "Hard";
        } else if (id == R.id.btn_normal) {
            difficulty = "Normal";
        } else {
            return;
        }
        Log.d(TAG, "选择难度: " + difficulty);
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty);
        startActivity(intent);
    }
}
