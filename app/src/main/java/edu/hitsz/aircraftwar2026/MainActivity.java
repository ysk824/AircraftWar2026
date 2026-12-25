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
        findViewById(R.id.btn_online).setOnClickListener(v -> onlineMenu());
        // 排行榜入口（实验四）
        findViewById(R.id.btn_rank).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, RankActivity.class));
            }
        });
    }

    private void onlineMenu() {
        android.content.SharedPreferences settings = getPreferences(MODE_PRIVATE);
        android.widget.LinearLayout form = new android.widget.LinearLayout(this);
        form.setOrientation(android.widget.LinearLayout.VERTICAL);
        int inset = (int) (24 * getResources().getDisplayMetrics().density);
        form.setPadding(inset, 0, inset, 0);
        android.widget.EditText host = new android.widget.EditText(this);
        host.setSingleLine();
        host.setHint("服务器 IP");
        host.setText(settings.getString("host", "10.0.2.2"));
        android.widget.EditText name = new android.widget.EditText(this);
        name.setSingleLine();
        name.setHint("联机昵称");
        name.setText(settings.getString("pilot", "飞行员" + (int)(Math.random() * 10000)));
        form.addView(host);
        form.addView(name);
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("双人对战 · 普通模式")
                .setMessage("模拟器使用 10.0.2.2，真机填写电脑的局域网 IP。\n双方阵亡后按得分决胜，成绩自动上榜。")
                .setView(form).setNegativeButton("取消", null)
                .setNeutralButton("云排行榜", null).setPositiveButton("开始匹配", null).show();
        for (int button : new int[]{-1, -3}) {
            dialog.getButton(button).setOnClickListener(v -> {
                String address = host.getText().toString().trim();
                String pilot = name.getText().toString().trim();
                if (!address.matches("[a-zA-Z0-9.-]+")) {
                    host.setError("请输入 IP 或主机名，不含端口");
                    return;
                }
                settings.edit().putString("host", address).apply();
                if (button == -3) {
                    showRanks(address);
                    return;
                }
                if (!pilot.matches("[\\p{L}\\p{N}_-]{1,12}")) {
                    name.setError("限 1–12 个汉字、字母、数字、下划线或短横线");
                    return;
                }
                settings.edit().putString("pilot", pilot).apply();
                dialog.dismiss();
                startActivity(new Intent(this, GameActivity.class)
                        .putExtra("host", address).putExtra("pilot", pilot)
                        .putExtra(GameActivity.EXTRA_DIFFICULTY, "Normal"));
            });
        }
    }

    private void showRanks(String host) {
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("联机云榜 · 前 20 名").setMessage("正在获取成绩…")
                .setPositiveButton("关闭", null).show();
        new Thread(() -> {
            String result;
            try {
                result = BattleClient.ranking(host);
            } catch (java.io.IOException e) {
                result = "获取失败，请检查服务器地址和 18080 端口。";
            }
            String text = result;
            runOnUiThread(() -> {
                if (!isDestroyed() && dialog.isShowing()) dialog.setMessage(text);
            });
        }, "rank-reader").start();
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
