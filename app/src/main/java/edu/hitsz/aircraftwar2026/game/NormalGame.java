package edu.hitsz.aircraftwar2026.game;

import android.content.Context;

/**
 * 普通难度游戏场景。
 *
 * <p>实验二先固定使用普通难度；实验三会加入难度选择页面，再补充简单/困难两个子类，
 * 由 Intent 按用户选择的结果启动对应的 {@code BaseGame} 子类。</p>
 */
public class NormalGame extends BaseGame {

    /** 同屏敌机上限 */
    private static final int ENEMY_MAX_NUMBER = 5;
    /** 敌机生成周期（帧） */
    private static final int ENEMY_SPAWN_CYCLE = 20;
    /** 射击周期（帧） */
    private static final int SHOOT_CYCLE = 10;

    public NormalGame(Context context) {
        super(context, "Normal", ENEMY_MAX_NUMBER, ENEMY_SPAWN_CYCLE, SHOOT_CYCLE);
    }
}
