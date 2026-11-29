package edu.hitsz.aircraftwar2026.shoot;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.EnemyBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 王牌敌机射击策略：三颗扇形散射子弹。
 */
public class EliteProShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(int locationX, int locationY, int speedY, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int y = locationY + 20;
        res.add(new EnemyBullet(locationX, y, -2, speedY, power)); // 向左下
        res.add(new EnemyBullet(locationX, y, 0, speedY, power));  // 正下
        res.add(new EnemyBullet(locationX, y, 2, speedY, power));  // 向右下
        return res;
    }
}
