package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.game.GameConfig;
import edu.hitsz.aircraftwar2026.shoot.MobShootStrategy;

import java.util.LinkedList;
import java.util.List;

/**
 * 普通敌机：不可射击、不掉落道具，直线下落。
 */
public class MobEnemy extends AbstractAircraft {

    public MobEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new MobShootStrategy();
    }

    @Override
    protected void performMove() {
        locationY += speedY;
    }

    @Override
    protected void checkBounds() {
        // 向下飞行出界则消失
        if (locationY >= GameConfig.WINDOW_HEIGHT) {
            vanish();
        }
    }

    @Override
    public List<BaseBullet> shoot() {
        if (shootStrategy != null) {
            return shootStrategy.shoot(this.getLocationX(), this.getLocationY(), 5, 10);
        }
        return new LinkedList<>();
    }
}
