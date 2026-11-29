package edu.hitsz.aircraftwar2026.aircraft;

/**
 * 普通敌机工厂。
 */
public class MobEnemyFactory implements EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        return new MobEnemy(locationX, locationY, speedX, speedY, hp);
    }
}
