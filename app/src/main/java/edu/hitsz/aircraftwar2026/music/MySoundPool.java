package edu.hitsz.aircraftwar2026.music;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Build;
import android.util.Log;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import edu.hitsz.aircraftwar2026.R;

/**
 * 短音效播放器（SoundPool 封装）。
 *
 * <p>游戏里"子弹击中/拾取道具/炸弹爆炸/游戏结束"这类音效要求低延迟、可并发，
 * 用 {@link SoundPool}：一次性把音频解码进内存，{@code play()} 只做混音，几乎没有启动延迟；
 * 而 {@code MediaPlayer} 每次都走 prepare，不适合这种高频短音。</p>
 *
 * <p>两个容易踩的点，这里都处理了：</p>
 * <ol>
 *     <li>{@code load()} 是异步的，加载未完成就 {@code play()} 会静默失败，
 *     所以用 {@code setOnLoadCompleteListener} 记录已就绪的 sampleId；</li>
 *     <li>退出时必须 {@code release()}，否则 SoundPool 一直占着音频解码内存。</li>
 * </ol>
 */
public final class MySoundPool {

    private static final String TAG = "MySoundPool";
    private static final int MAX_STREAMS = 6;

    /** 需要预加载的音效资源 */
    private static final int[] SOUND_RES_IDS = {
            R.raw.bullet_hit,
            R.raw.bomb_explosion,
            R.raw.get_supply,
            R.raw.game_over
    };

    private static SoundPool soundPool;
    /** raw 资源 id → SoundPool 返回的 sampleId */
    private static final Map<Integer, Integer> SAMPLE_ID_MAP = new HashMap<>();
    /** 已加载完成的 sampleId */
    private static final Set<Integer> LOADED_SAMPLES = new HashSet<>();
    private static boolean enabled = true;

    private MySoundPool() {
    }

    public static synchronized void init(Context context) {
        if (soundPool != null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setMaxStreams(MAX_STREAMS)
                    .setAudioAttributes(attributes)
                    .build();
        } else {
            soundPool = new SoundPool(MAX_STREAMS, android.media.AudioManager.STREAM_MUSIC, 0);
        }

        soundPool.setOnLoadCompleteListener((sp, sampleId, status) -> {
            if (status == 0) {
                synchronized (MySoundPool.class) {
                    LOADED_SAMPLES.add(sampleId);
                }
                Log.d(TAG, "音效加载完成 sampleId=" + sampleId);
            } else {
                Log.w(TAG, "音效加载失败 sampleId=" + sampleId + ", status=" + status);
            }
        });

        Context appContext = context.getApplicationContext();
        for (int resId : SOUND_RES_IDS) {
            int sampleId = soundPool.load(appContext, resId, 1);
            SAMPLE_ID_MAP.put(resId, sampleId);
        }
        Log.d(TAG, "已提交 " + SOUND_RES_IDS.length + " 个音效的加载任务");
    }

    public static synchronized void setEnabled(boolean on) {
        enabled = on;
    }

    public static synchronized boolean isEnabled() {
        return enabled;
    }

    /**
     * 播放一个短音效；未加载完成或总开关关闭时静默跳过。
     */
    public static void play(int rawResId) {
        SoundPool pool = soundPool;
        if (pool == null || !isEnabled()) {
            return;
        }
        Integer sampleId = SAMPLE_ID_MAP.get(rawResId);
        if (sampleId == null || !LOADED_SAMPLES.contains(sampleId)) {
            return;
        }
        pool.play(sampleId, 0.9f, 0.9f, 1, 0, 1.0f);
    }

    public static synchronized void release() {
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
            SAMPLE_ID_MAP.clear();
            LOADED_SAMPLES.clear();
            Log.d(TAG, "SoundPool 已释放");
        }
    }
}
