package edu.hitsz.aircraftwar2026.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite 实现的 DAO（实验四"改用数据库存储"的落地）。
 *
 * <p>与 {@link FileScoreDao} 实现同一个 {@link ScoreDao} 接口，因此排行榜页面、
 * Adapter、游戏结束的写分逻辑都完全不用改——只换实现类。</p>
 *
 * <p>相比文件存储的收益：</p>
 * <ul>
 *     <li>增删改查都是单条 SQL，不用整体重写文件；</li>
 *     <li>{@code ORDER BY score DESC, _id ASC} 由数据库排序，不必全量读入内存再排；</li>
 *     <li>事务 + 预编译语句，中途异常不会写出半截数据。</li>
 * </ul>
 */
public class SqliteScoreDao implements ScoreDao {

    private static final String TAG = "SqliteScoreDao";

    private final RankDbHelper helper;

    public SqliteScoreDao(Context context) {
        this.helper = RankDbHelper.getInstance(context);
    }

    @Override
    public List<ScoreRecord> getAll() {
        List<ScoreRecord> records = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.query(RankDbHelper.TABLE, null, null, null, null, null,
                RankDbHelper.COL_SCORE + " DESC, " + RankDbHelper.COL_ID + " ASC")) {
            while (cursor.moveToNext()) {
                ScoreRecord record = new ScoreRecord();
                record.setId(cursor.getLong(cursor.getColumnIndexOrThrow(RankDbHelper.COL_ID)));
                record.setName(cursor.getString(cursor.getColumnIndexOrThrow(RankDbHelper.COL_NAME)));
                record.setScore(cursor.getInt(cursor.getColumnIndexOrThrow(RankDbHelper.COL_SCORE)));
                record.setDifficulty(cursor.getString(cursor.getColumnIndexOrThrow(RankDbHelper.COL_DIFFICULTY)));
                record.setTime(cursor.getString(cursor.getColumnIndexOrThrow(RankDbHelper.COL_TIME)));
                records.add(record);
            }
        }
        Log.d(TAG, "查询到 " + records.size() + " 条记录");
        return records;
    }

    @Override
    public long add(ScoreRecord record) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(RankDbHelper.COL_NAME, record.getName());
        values.put(RankDbHelper.COL_SCORE, record.getScore());
        values.put(RankDbHelper.COL_DIFFICULTY, record.getDifficulty());
        values.put(RankDbHelper.COL_TIME, record.getTime());
        long id = db.insert(RankDbHelper.TABLE, null, values);
        Log.d(TAG, "插入记录 id=" + id + " -> " + record);
        return id;
    }

    @Override
    public int delete(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        int count = db.delete(RankDbHelper.TABLE,
                RankDbHelper.COL_ID + "=?", new String[]{String.valueOf(id)});
        Log.d(TAG, "删除记录 id=" + id + "，影响 " + count + " 行");
        return count;
    }

    @Override
    public void clear() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(RankDbHelper.TABLE, null, null);
        Log.d(TAG, "清空排行榜");
    }
}
