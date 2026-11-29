package edu.hitsz.aircraftwar2026.shoot;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.EnemyBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * Boss 敌机环射策略：20 颗子弹呈环形散开。
 */
public class BossRingShootStrategy implements ShootStrategy {

    private static final int BULLET_COUNT = 20;

    @Override
    public List<BaseBullet> shoot(int locationX, int locationY, int speedY, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int y = locationY + 30;

        for (int i = 0; i < BULLET_COUNT; i++) {
            double angle = i * (2 * Math.PI / BULLET_COUNT);
            int speedX = (int) (3 * Math.cos(angle));
            int bulletSpeedY = (int) (3 * Math.sin(angle)) + speedY;

            if (bulletSpeedY <= 0) {
                bulletSpeedY = speedY;
            }
            res.add(new EnemyBullet(locationX, y, speedX, bulletSpeedY, power));
        }
        return res;
    }
}
