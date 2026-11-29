package edu.hitsz.aircraftwar2026.data;

import java.util.List;

/**
 * 排行榜数据访问接口（DAO 模式）。
 *
 * <p>实验四的核心设计点：**文件存储与数据库存储对外提供同一套接口**。
 * {@link FileScoreDao} 与 {@link SqliteScoreDao} 分别实现它，
 * Activity 与 Adapter 只依赖本接口，替换实现类时界面代码一行都不用改
 * ——这就是面向接口编程带来的好处。</p>
 */
public interface ScoreDao {

    /**
     * 查询全部记录，按分数降序（同分按 id 升序，保证排名稳定）。
     */
    List<ScoreRecord> getAll();

    /**
     * 新增一条记录。
     *
     * @return 新记录的 id（失败返回 -1）
     */
    long add(ScoreRecord record);

    /**
     * 按 id 删除一条记录。
     *
     * @return 实际删除的条数
     */
    int delete(long id);

    /**
     * 清空全部记录。
     */
    void clear();
}
