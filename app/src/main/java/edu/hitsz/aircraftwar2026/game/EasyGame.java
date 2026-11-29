package edu.hitsz.aircraftwar2026.game;

import android.content.Context;

/**
 * 简单难度：敌机少、生成慢、射击稀疏，适合先熟悉操作。
 */
public class EasyGame extends BaseGame {

    private static final int ENEMY_MAX_NUMBER = 3;
    private static final int ENEMY_SPAWN_CYCLE = 32;
    private static final int SHOOT_CYCLE = 14;

    public EasyGame(Context context) {
        super(context, "Easy", ENEMY_MAX_NUMBER, ENEMY_SPAWN_CYCLE, SHOOT_CYCLE);
    }
}
