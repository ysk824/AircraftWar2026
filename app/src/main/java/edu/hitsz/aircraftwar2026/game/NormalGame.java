package edu.hitsz.aircraftwar2026.game;

import android.content.Context;

/**
 * 普通难度游戏场景。
 *
 * <p>实验二先固定使用普通难度；实验三会加入难度选择页面，再补充简单/困难两个子类。</p>
 */
public class NormalGame extends BaseGame {

    public NormalGame(Context context) {
        super(context, "Normal");
    }
}
