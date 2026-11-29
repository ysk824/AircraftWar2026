package edu.hitsz.aircraftwar2026.data;

/**
 * 排行榜记录（对应 Windows 版的 {@code ScoreRecord}）。
 *
 * <p>字段与两种存储一一对应：SQLite 表 {@code rank(_id, name, score, difficulty, time)}，
 * 文件存储则把同样字段用 {@code |} 拼成一行。{@code id} 在文件模式下也保留，
 * 这样删除时两种实现的行为一致，上层不需要关心底层是文件还是数据库。</p>
 */
public class ScoreRecord {

    private long id;
    private String name;
    private int score;
    /** 难度：Easy / Normal / Hard */
    private String difficulty;
    /** 记录时间：yyyy-MM-dd HH:mm:ss */
    private String time;

    public ScoreRecord() {
    }

    public ScoreRecord(long id, String name, int score, String difficulty, String time) {
        this.id = id;
        this.name = name;
        this.score = score;
        this.difficulty = difficulty;
        this.time = time;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    @Override
    public String toString() {
        return "ScoreRecord{id=" + id + ", name='" + name + "', score=" + score
                + ", difficulty='" + difficulty + "', time='" + time + "'}";
    }
}
