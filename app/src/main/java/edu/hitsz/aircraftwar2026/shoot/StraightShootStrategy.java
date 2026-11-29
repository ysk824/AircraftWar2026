package edu.hitsz.aircraftwar2026.shoot;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 直射策略：单颗子弹，垂直向上（英雄机默认弹道）。
 */
public class StraightShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(int locationX, int locationY, int speedY, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int x = locationX;
        int y = locationY + 10;
        int speedX = 0;
        res.add(new HeroBullet(x, y, speedX, speedY, power));
        return res;
    }
}
