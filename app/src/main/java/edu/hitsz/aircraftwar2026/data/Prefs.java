package edu.hitsz.aircraftwar2026.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 轻量配置存储（SharedPreferences）。
 *
 * <p>只放"开关/选项"这类键值对小数据：音乐开关、排行榜的存储方式、上次选择的难度。
 * 排行榜这种结构化数据走 DAO（文件 / SQLite），两者分工见实验四文档。</p>
 */
public class Prefs {

    private static final String FILE_NAME = "aircraft_war_prefs";

    /** 音乐与音效开关 */
    public static final String KEY_MUSIC_ENABLED = "music_enabled";
    /** 排行榜存储方式：sqlite / file */
    public static final String KEY_STORAGE_MODE = "storage_mode";
    /** 上次选择的难度 */
    public static final String KEY_DIFFICULTY = "difficulty";
    /** 上次填写的玩家姓名（排行榜记录用） */
    public static final String KEY_PLAYER_NAME = "player_name";

    public static final String STORAGE_SQLITE = "sqlite";
    public static final String STORAGE_FILE = "file";

    private final SharedPreferences preferences;

    public Prefs(Context context) {
        // 用 ApplicationContext，避免把 Activity 带进静态/长生命周期对象
        this.preferences = context.getApplicationContext()
                .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    public boolean isMusicEnabled() {
        return preferences.getBoolean(KEY_MUSIC_ENABLED, true);
    }

    public void setMusicEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_MUSIC_ENABLED, enabled).apply();
    }

    public String getStorageMode() {
        return preferences.getString(KEY_STORAGE_MODE, STORAGE_SQLITE);
    }

    public void setStorageMode(String mode) {
        preferences.edit().putString(KEY_STORAGE_MODE, mode).apply();
    }

    public boolean isSqliteStorage() {
        return STORAGE_SQLITE.equals(getStorageMode());
    }

    public String getDifficulty() {
        return preferences.getString(KEY_DIFFICULTY, "Normal");
    }

    public void setDifficulty(String difficulty) {
        preferences.edit().putString(KEY_DIFFICULTY, difficulty).apply();
    }

    public String getPlayerName() {
        return preferences.getString(KEY_PLAYER_NAME, "");
    }

    public void setPlayerName(String name) {
        preferences.edit().putString(KEY_PLAYER_NAME, name).apply();
    }
}
