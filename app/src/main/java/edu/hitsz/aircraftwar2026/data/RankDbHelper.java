package edu.hitsz.aircraftwar2026.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

/**
 * 排行榜数据库的建库/升级入口（SQLiteOpenHelper）。
 *
 * <p>数据库文件：{@code /data/data/<包名>/databases/rank.db}，默认私有，
 * 其它应用无法访问，卸载时随应用删除。</p>
 *
 * <p>用单例（与课程 SQLiteDemo 的写法一致）避免同时打开多个 Helper，
 * 否则容易在并发写时出现 "database is locked"。</p>
 */
public class RankDbHelper extends SQLiteOpenHelper {

    private static final String TAG = "RankDbHelper";

    private static final String DB_NAME = "rank.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE = "rank";
    public static final String COL_ID = "_id";
    public static final String COL_NAME = "name";
    public static final String COL_SCORE = "score";
    public static final String COL_DIFFICULTY = "difficulty";
    public static final String COL_TIME = "time";

    private static final String CREATE_TABLE_SQL = "CREATE TABLE " + TABLE + " ("
            + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COL_NAME + " TEXT NOT NULL,"
            + COL_SCORE + " INTEGER NOT NULL,"
            + COL_DIFFICULTY + " TEXT,"
            + COL_TIME + " TEXT)";

    private static RankDbHelper instance;

    private RankDbHelper(Context context) {
        // 用 ApplicationContext，避免 Helper 持有 Activity
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    public static synchronized RankDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new RankDbHelper(context);
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        Log.d(TAG, "onCreate: " + CREATE_TABLE_SQL);
        db.execSQL(CREATE_TABLE_SQL);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.d(TAG, "onUpgrade: " + oldVersion + " -> " + newVersion);
        // 实验阶段直接重建表；真实项目应做数据迁移
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }
}
