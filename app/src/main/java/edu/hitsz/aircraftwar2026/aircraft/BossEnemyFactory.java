package edu.hitsz.aircraftwar2026.aircraft;

/**
 * Boss 敌机工厂。
 */
public class BossEnemyFactory implements EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        return new BossEnemy(locationX, locationY, speedX, speedY, hp);
    }
}
