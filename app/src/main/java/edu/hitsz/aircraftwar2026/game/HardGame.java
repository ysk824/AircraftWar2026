package edu.hitsz.aircraftwar2026.game;

import android.content.Context;

/**
 * 困难难度：敌机多、生成快、射击密集。
 */
public class HardGame extends BaseGame {

    private static final int ENEMY_MAX_NUMBER = 7;
    private static final int ENEMY_SPAWN_CYCLE = 12;
    private static final int SHOOT_CYCLE = 6;

    public HardGame(Context context) {
        super(context, "Hard", ENEMY_MAX_NUMBER, ENEMY_SPAWN_CYCLE, SHOOT_CYCLE);
    }
}
