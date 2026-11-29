package edu.hitsz.aircraftwar2026.shoot;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 环射策略：20 颗子弹以固定角度间隔呈半环状发射（超级火力道具）。
 */
public class RingShootStrategy implements ShootStrategy {

    private static final int BULLET_COUNT = 20;

    @Override
    public List<BaseBullet> shoot(int locationX, int locationY, int speedY, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int y = locationY + 20;
        double angleStep = 2 * Math.PI / BULLET_COUNT;

        for (int i = 0; i < BULLET_COUNT; i++) {
            double angle = i * angleStep - Math.PI / 2;
            int speedX = (int) (speedY * Math.cos(angle));
            int bulletSpeedY = (int) (speedY * Math.sin(angle)) + speedY;

            // 确保子弹始终有非零速度，避免静止子弹永不消失
            if (bulletSpeedY >= 0) {
                bulletSpeedY = speedY;
            }
            res.add(new HeroBullet(locationX, y, speedX, bulletSpeedY, power));
        }
        return res;
    }
}
