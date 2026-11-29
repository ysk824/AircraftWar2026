package edu.hitsz.aircraftwar2026.shoot;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;

import java.util.List;

/**
 * 弹道策略接口（策略模式）。
 */
public interface ShootStrategy {

    /**
     * 射击方法。
     *
     * @param locationX 飞机 x 坐标
     * @param locationY 飞机 y 坐标
     * @param speedY    子弹 y 方向速度（英雄机为负、敌机为正）
     * @param power     子弹威力
     * @return 子弹列表
     */
    List<BaseBullet> shoot(int locationX, int locationY, int speedY, int power);
}
