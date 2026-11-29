package edu.hitsz.aircraftwar2026.aircraft;

/**
 * 精英敌机工厂。
 */
public class EliteEnemyFactory implements EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        return new EliteEnemy(locationX, locationY, speedX, speedY, hp);
    }
}
