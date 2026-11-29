package edu.hitsz.aircraftwar2026.aircraft;

/**
 * 王牌敌机工厂。
 */
public class EliteProEnemyFactory implements EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        return new EliteProEnemy(locationX, locationY, speedX, speedY, hp);
    }
}
