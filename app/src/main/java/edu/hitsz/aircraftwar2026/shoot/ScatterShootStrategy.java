package edu.hitsz.aircraftwar2026.shoot;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 散射策略：三颗子弹呈扇形散开（火力道具）。
 */
public class ScatterShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(int locationX, int locationY, int speedY, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int y = locationY + 10;
        res.add(new HeroBullet(locationX - 15, y, -2, speedY, power));
        res.add(new HeroBullet(locationX, y, 0, speedY, power));
        res.add(new HeroBullet(locationX + 15, y, 2, speedY, power));
        return res;
    }
}
