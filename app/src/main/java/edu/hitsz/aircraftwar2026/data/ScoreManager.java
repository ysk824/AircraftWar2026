package edu.hitsz.aircraftwar2026.data;

import android.content.Context;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 排行榜业务门面：屏蔽"用文件还是用数据库"，对上只暴露 add / getAll / delete。
 *
 * <p>当前实现由 {@link Prefs#getStorageMode()} 决定：默认 SQLite，可切换到文件存储。
 * 切换只影响之后的读写，已有的两套数据各自独立保存，方便课堂上对比演示。</p>
 */
public class ScoreManager {

    private static final String TAG = "ScoreManager";
    private static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private final Context context;
    private final Prefs prefs;
    private ScoreDao scoreDao;

    public ScoreManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = new Prefs(context);
        this.scoreDao = createDao(prefs.getStorageMode());
    }

    private ScoreDao createDao(String storageMode) {
        if (Prefs.STORAGE_FILE.equals(storageMode)) {
            return new FileScoreDao(context);
        }
        return new SqliteScoreDao(context);
    }

    /**
     * 切换存储实现（文件 ↔ SQLite），返回切换后的实现描述。
     */
    public String switchStorage() {
        String next = prefs.isSqliteStorage() ? Prefs.STORAGE_FILE : Prefs.STORAGE_SQLITE;
        prefs.setStorageMode(next);
        scoreDao = createDao(next);
        Log.d(TAG, "存储实现切换为 " + next);
        return getStorageLabel();
    }

    public String getStorageLabel() {
        return prefs.isSqliteStorage() ? "SQLite" : "文件";
    }

    public boolean isSqliteStorage() {
        return prefs.isSqliteStorage();
    }

    public List<ScoreRecord> getRanking() {
        return scoreDao.getAll();
    }

    /**
     * 写一条成绩（游戏结束时调用）。
     */
    public long addScore(String name, int score, String difficulty) {
        String time = new SimpleDateFormat(TIME_PATTERN, Locale.CHINA).format(new Date());
        ScoreRecord record = new ScoreRecord(0, name, score, difficulty, time);
        long id = scoreDao.add(record);
        Log.d(TAG, "保存成绩 id=" + id + " -> " + record);
        return id;
    }

    public int deleteScore(long id) {
        return scoreDao.delete(id);
    }

    public void clear() {
        scoreDao.clear();
    }
}
