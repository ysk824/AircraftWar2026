package edu.hitsz.aircraftwar2026.data;

import android.content.Context;
import android.util.Log;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 文件存储实现的 DAO（对应 Windows 版 {@code ScoreDaoImpl}）。
 *
 * <p>文件位置：{@code context.getFilesDir()/scores.txt}，即应用私有沙箱
 * {@code /data/data/edu.hitsz.aircraftwar2026/files/}，不需要任何权限，卸载应用时随应用删除。
 * 每行一条：{@code id|name|score|difficulty|time}。</p>
 *
 * <p>局限（也正是实验四要换 SQLite 的原因）：</p>
 * <ul>
 *     <li>新增或删除一条记录都要把整个文件读出来、改完再整体写回；</li>
 *     <li>排序只能全量读入内存后再排，无法按条件检索；</li>
 *     <li>中途异常退出容易写出半截文件，数据损坏。</li>
 * </ul>
 */
public class FileScoreDao implements ScoreDao {

    private static final String TAG = "FileScoreDao";
    private static final String FILE_NAME = "scores.txt";
    private static final String SEPARATOR = "|";
    /** split 带上 limit，避免名字里含分隔符时被截断 */
    private static final int FIELD_COUNT = 5;

    private final File file;
    private final List<ScoreRecord> records = new ArrayList<>();

    public FileScoreDao(Context context) {
        this.file = new File(context.getApplicationContext().getFilesDir(), FILE_NAME);
        load();
        Log.d(TAG, "文件存储路径：" + file.getAbsolutePath() + "，已加载 " + records.size() + " 条");
    }

    public String getFilePath() {
        return file.getAbsolutePath();
    }

    private void load() {
        if (!file.exists()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\" + SEPARATOR, FIELD_COUNT);
                if (parts.length < FIELD_COUNT) {
                    Log.w(TAG, "跳过格式异常的行：" + line);
                    continue;
                }
                try {
                    records.add(new ScoreRecord(
                            Long.parseLong(parts[0]), parts[1],
                            Integer.parseInt(parts[2]), parts[3], parts[4]));
                } catch (NumberFormatException e) {
                    Log.w(TAG, "跳过无法解析的行：" + line);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "读取排行榜文件失败", e);
        }
        sort();
    }

    private void save() {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file, false), StandardCharsets.UTF_8))) {
            for (ScoreRecord record : records) {
                writer.write(String.valueOf(record.getId()));
                writer.write(SEPARATOR);
                writer.write(sanitize(record.getName()));
                writer.write(SEPARATOR);
                writer.write(String.valueOf(record.getScore()));
                writer.write(SEPARATOR);
                writer.write(sanitize(record.getDifficulty()));
                writer.write(SEPARATOR);
                writer.write(sanitize(record.getTime()));
                writer.newLine();
            }
        } catch (Exception e) {
            Log.e(TAG, "写入排行榜文件失败", e);
        }
    }

    /** 文件名里不允许出现分隔符和换行，统一替换掉 */
    private static String sanitize(String text) {
        if (text == null) {
            return "";
        }
        return text.replace(SEPARATOR, "/").replace("\n", " ").replace("\r", " ");
    }

    private void sort() {
        records.sort(Comparator.comparingInt(ScoreRecord::getScore).reversed()
                .thenComparingLong(ScoreRecord::getId));
    }

    @Override
    public List<ScoreRecord> getAll() {
        sort();
        return new ArrayList<>(records);
    }

    @Override
    public long add(ScoreRecord record) {
        long maxId = 0;
        for (ScoreRecord item : records) {
            maxId = Math.max(maxId, item.getId());
        }
        record.setId(maxId + 1);
        records.add(record);
        sort();
        save();
        return record.getId();
    }

    @Override
    public int delete(long id) {
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).getId() == id) {
                records.remove(i);
                save();
                return 1;
            }
        }
        return 0;
    }

    @Override
    public void clear() {
        records.clear();
        save();
    }
}
