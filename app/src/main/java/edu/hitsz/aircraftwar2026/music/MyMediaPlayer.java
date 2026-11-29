package edu.hitsz.aircraftwar2026.music;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;

/**
 * 背景音乐播放器（MediaPlayer 封装）。
 *
 * <p>对应 Windows 版的 {@code MusicThread}（javax.sound.sampled 读 wav 循环播放）。
 * Android 上长音频用 {@link MediaPlayer}，它与 {@code SoundPool} 的分工是：</p>
 * <ul>
 *     <li>MediaPlayer：较长、对时延不敏感（背景音乐），需要 prepare/start/pause/release 全生命周期管理；</li>
 *     <li>SoundPool：短促、要求低延迟（子弹击中、拾取道具），见 {@link MySoundPool}。</li>
 * </ul>
 *
 * <p>本类把"同一时刻只播一首 BGM、切歌自动释放旧实例、开关统一控制"这几件事收在一处，
 * 游戏逻辑只调用 {@link #playBgm(Context, int)} / {@link #stop()}，
 * 不需要关心 MediaPlayer 的状态机（否则很容易出现 IllegalStateException）。</p>
 */
public final class MyMediaPlayer {

    private static final String TAG = "MyMediaPlayer";

    private static MediaPlayer player;
    /** 当前正在播放的资源 id，用于避免重复起播同一首 */
    private static int currentResId = -1;
    /** 音乐与音效总开关（难度选择页的开关控制它） */
    private static boolean enabled = true;

    private MyMediaPlayer() {
    }

    public static synchronized void setEnabled(boolean on) {
        enabled = on;
        if (!enabled) {
            pause();
        }
    }

    public static synchronized boolean isEnabled() {
        return enabled;
    }

    /**
     * 播放循环 BGM；若同一首正在播放则什么都不做，切换曲目会先释放旧实例。
     */
    public static synchronized void playBgm(Context context, int rawResId) {
        if (!enabled) {
            Log.d(TAG, "音乐已关闭，跳过 BGM");
            return;
        }
        if (currentResId == rawResId && player != null && player.isPlaying()) {
            return;
        }
        release();
        try {
            player = MediaPlayer.create(context.getApplicationContext(), rawResId);
            if (player == null) {
                Log.w(TAG, "MediaPlayer.create 返回 null，资源可能有误：" + rawResId);
                return;
            }
            player.setLooping(true);
            player.setVolume(0.6f, 0.6f);
            player.start();
            currentResId = rawResId;
            Log.d(TAG, "BGM 开始播放 resId=" + rawResId);
        } catch (Exception e) {
            Log.e(TAG, "播放 BGM 失败", e);
            release();
        }
    }

    public static synchronized void pause() {
        if (player != null && player.isPlaying()) {
            try {
                player.pause();
                Log.d(TAG, "BGM 暂停");
            } catch (IllegalStateException e) {
                Log.e(TAG, "暂停 BGM 失败", e);
            }
        }
    }

    public static synchronized void resume() {
        if (!enabled || player == null) {
            return;
        }
        try {
            if (!player.isPlaying()) {
                player.start();
                Log.d(TAG, "BGM 恢复");
            }
        } catch (IllegalStateException e) {
            Log.e(TAG, "恢复 BGM 失败", e);
        }
    }

    /** 停止并释放（切歌、退出游戏、Activity 销毁时调用） */
    public static synchronized void release() {
        if (player != null) {
            try {
                player.stop();
            } catch (IllegalStateException ignored) {
                // 未处于 Started 状态时 stop 会抛异常，忽略即可
            }
            try {
                player.release();
            } catch (Exception e) {
                Log.e(TAG, "释放 MediaPlayer 失败", e);
            }
            player = null;
            currentResId = -1;
            Log.d(TAG, "MediaPlayer 已释放");
        }
    }
}
