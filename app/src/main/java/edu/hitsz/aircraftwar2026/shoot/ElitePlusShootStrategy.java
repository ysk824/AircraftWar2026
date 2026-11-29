package edu.hitsz.aircraftwar2026.shoot;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.EnemyBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 精锐敌机射击策略：左右两颗并排子弹。
 */
public class ElitePlusShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(int locationX, int locationY, int speedY, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int y = locationY + 20;
        int speedX = 0;
        res.add(new EnemyBullet(locationX - 10, y, speedX, speedY, power));
        res.add(new EnemyBullet(locationX + 10, y, speedX, speedY, power));
        return res;
    }
}
