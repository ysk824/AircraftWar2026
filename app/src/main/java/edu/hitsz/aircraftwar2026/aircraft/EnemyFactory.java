package edu.hitsz.aircraftwar2026.aircraft;

/**
 * 敌机工厂接口（工厂方法模式）：把"造哪种敌机"从游戏主循环里抽出来。
 */
public interface EnemyFactory {

    /**
     * 创建敌机实例。
     *
     * @param locationX x 坐标
     * @param locationY y 坐标
     * @param speedX    x 方向速度
     * @param speedY    y 方向速度
     * @param hp        生命值
     * @return 敌机实例
     */
    AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp);
}
