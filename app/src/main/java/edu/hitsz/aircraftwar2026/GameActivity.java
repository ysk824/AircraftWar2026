package edu.hitsz.aircraftwar2026;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.EditText;

import edu.hitsz.aircraftwar2026.data.Prefs;
import edu.hitsz.aircraftwar2026.data.ScoreManager;
import edu.hitsz.aircraftwar2026.game.BaseGame;
import edu.hitsz.aircraftwar2026.game.EasyGame;
import edu.hitsz.aircraftwar2026.game.HardGame;
import edu.hitsz.aircraftwar2026.game.NormalGame;
import edu.hitsz.aircraftwar2026.music.MyMediaPlayer;
import edu.hitsz.aircraftwar2026.music.MySoundPool;

/**
 * 游戏场景 Activity（实验三：页面跳转 + 数据传递 + 音效 + Handler）。
 *
 * <p>职责划分：{@link BaseGame} 是 SurfaceView，跑在绘制子线程，只做逻辑与绘制；
 * 本 Activity 跑在主线程，负责页面、弹窗、音频生命周期。两者之间用
 * {@link BaseGame.GameOverListener} 回调 + {@link Handler} 通信，
 * 避免子线程直接碰 UI（那会抛 CalledFromWrongThreadException 或 ANR）。</p>
 *
 * <p>难度通过 Intent 传入（{@link #EXTRA_DIFFICULTY}），由本类决定创建哪个
 * {@code BaseGame} 子类，这就是"根据用户选择的难度跳转到对应的游戏场景"。</p>
 */
public class GameActivity extends Activity implements BaseGame.GameOverListener {

    private static final String TAG = "GameActivity";
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

    /** Handler 消息标识：游戏结束 */
    private static final int MSG_GAME_OVER = 1;

    private BaseGame game;
    private Prefs prefs;
    private ScoreManager scoreManager;
    /** 防止重复弹窗（游戏结束回调理论上只来一次，这里再兜一层） */
    private boolean resultShown = false;

    /** 主线程 Handler：接收绘制线程发来的"游戏结束"消息 */
    private final Handler handler = new GameOverHandler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        scoreManager = new ScoreManager(this);

        // 音频初始化：BGM 用 MediaPlayer，音效用 SoundPool（开关来自难度选择页）
        boolean musicEnabled = prefs.isMusicEnabled();
        MyMediaPlayer.setEnabled(musicEnabled);
        MySoundPool.init(this);
        MySoundPool.setEnabled(musicEnabled);

        String difficulty = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        if (difficulty == null) {
            difficulty = prefs.getDifficulty();
        }
        prefs.setDifficulty(difficulty);

        String host = getIntent().getStringExtra("host");
        if (host == null) {
            startGame(difficulty);
            return;
        }
        battle = new BattleClient();
        status = new android.widget.TextView(this);
        status.setTextColor(android.graphics.Color.WHITE);
        status.setTextSize(17);
        status.setGravity(android.view.Gravity.CENTER);
        status.setBackgroundColor(0xCC102338);
        status.setPadding(24, 22, 24, 22);
        status.setText("正在连接 " + host + "…\n返回可取消");
        setContentView(status);
        hideSystemUi();
        battle.connect(host, getIntent().getStringExtra("pilot"),
                line -> handler.post(() -> receive(line)));
    }

    private BattleClient battle;
    private android.widget.TextView status;
    private String opponent;

    private void receive(String line) {
        if (isFinishing() || isDestroyed() || resultShown) return;
        String[] parts = line.split(" ");
        switch (parts[0]) {
            case "WAIT":
                status.setText("等待另一名玩家加入…\n返回可取消匹配");
                break;
            case "START":
                opponent = parts[1];
                ((android.view.ViewGroup) status.getParent()).removeView(status);
                startGame("Normal");
                status.setText("对手  " + opponent + "    0 分");
                addContentView(status, new android.widget.FrameLayout.LayoutParams(
                        -1, -2, android.view.Gravity.BOTTOM));
                break;
            case "SCORE":
            case "DEAD":
                status.setText("对手  " + opponent + "    " + parts[1] + " 分"
                        + (parts[0].equals("DEAD") ? "  ·  已阵亡" : ""));
                break;
            case "END":
                finishBattle(parts[3], "我方    " + parts[1] + " 分\n对手 " + opponent + "    " + parts[2] + " 分");
                break;
            case "LEFT":
                finishBattle("对手已离开", "本局取消，成绩不计入云榜。");
                break;
            default:
                finishBattle("连接失败或中断", "请检查网络、服务器地址及 8888 端口。");
        }
    }

    private void finishBattle(String title, String message) {
        resultShown = true;
        if (game != null) game.setVisibility(View.GONE);
        new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(message)
                .setCancelable(false).setPositiveButton("返回菜单", (d, w) -> finish()).show();
    }

    private void startGame(String difficulty) {
        game = createGame(difficulty);
        if (battle != null) game.setScoreListener(score -> battle.send("SCORE " + score));
        game.setGameOverListener(this);
        setContentView(game);
        // 必须在 setContentView 之后：装饰视图还没创建时取 InsetsController 会 NPE
        hideSystemUi();

        MyMediaPlayer.playBgm(this, R.raw.bgm);
        Log.d(TAG, "游戏开始 difficulty=" + difficulty + " music=" + prefs.isMusicEnabled());
    }

    /**
     * 根据难度创建对应的游戏场景（简单 / 普通 / 困难）。
     */
    private BaseGame createGame(String difficulty) {
        switch (difficulty) {
            case "Easy":
                return new EasyGame(this);
            case "Hard":
                return new HardGame(this);
            case "Normal":
            default:
                return new NormalGame(this);
        }
    }

    // ==================== 绘制线程 → 主线程 ====================

    /**
     * 由绘制线程调用（注意：这不是主线程），只做一件事：把结果打包成 Message 发出去。
     */
    @Override
    public void onGameOver(int score, String difficulty) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (battle != null) {
            battle.send("DEAD " + score);
            return;
        }
        Message message = Message.obtain();
        message.what = MSG_GAME_OVER;
        message.arg1 = score;
        message.obj = difficulty;
        handler.sendMessage(message);
    }

    /**
     * 自定义 Handler 子类，重写 handleMessage() 在主线程更新 UI。
     */
    private class GameOverHandler extends Handler {

        GameOverHandler(Looper looper) {
            super(looper);
        }

        @Override
        public void handleMessage(Message msg) {
            if (msg.what == MSG_GAME_OVER) {
                showGameOverDialog(msg.arg1, (String) msg.obj);
            }
        }
    }

    /**
     * 游戏结束弹窗：显示本局得分，并让玩家输入姓名后写入排行榜（实验四）。
     */
    private void showGameOverDialog(int score, String difficulty) {
        if (resultShown || isFinishing()) {
            return;
        }
        resultShown = true;
        Log.d(TAG, "showGameOverDialog score=" + score + " difficulty=" + difficulty);

        View content = LayoutInflater.from(this).inflate(R.layout.dialog_player_name, null, false);
        EditText nameInput = content.findViewById(R.id.et_player_name);
        nameInput.setText(prefs.getPlayerName());

        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.game_over_title)
                .setMessage(getString(R.string.game_over_message, difficulty, score))
                .setView(content)
                .setCancelable(false)
                .setPositiveButton(R.string.save_and_rank,
                        (dialog, which) -> saveScoreAndOpenRanking(nameInput, score, difficulty))
                .setNeutralButton(R.string.game_over_again, (dialog, which) -> recreate())
                .setNegativeButton(R.string.back_to_menu, (dialog, which) -> finish())
                .show();
    }

    /**
     * 把成绩写入排行榜（具体写文件还是写 SQLite 由 ScoreDao 决定），再跳到排行榜页面。
     */
    private void saveScoreAndOpenRanking(EditText nameInput, int score, String difficulty) {
        String name = nameInput.getText().toString().trim();
        if (name.isEmpty()) {
            name = getString(R.string.anonymous);
        }
        prefs.setPlayerName(name);
        long recordId = scoreManager.addScore(name, score, difficulty);
        Log.d(TAG, "保存成绩 id=" + recordId + " name=" + name + " score=" + score);
        startActivity(RankActivity.newIntent(this, recordId));
        finish();
    }

    // ==================== 音频与窗口 ====================

    @Override
    protected void onResume() {
        super.onResume();
        MyMediaPlayer.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 切后台 / 进下一页面时暂停 BGM，避免"人走了音乐还在放"
        MyMediaPlayer.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (battle != null) battle.close();
        if (game != null) game.setGameOverListener(null);
        // 注意：这里不释放 MyMediaPlayer / MySoundPool。
        // Activity 切换的顺序是「旧的 onPause → 新的 onResume → 旧的 onDestroy」，
        // 如果在 onDestroy 里 release，会把刚回到主菜单时新起的 BGM 一起释放掉，
        // 结果是主菜单静音。BGM 与音效是应用级的，统一由 MainActivity 在真正退出时释放。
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
