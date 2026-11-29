package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.game.GameConfig;
import edu.hitsz.aircraftwar2026.shoot.EliteShootStrategy;

import java.util.LinkedList;
import java.util.List;

/**
 * 精英敌机：可射击（单发），有概率掉落道具。
 */
public class EliteEnemy extends AbstractAircraft {

    /** 射击周期（帧） */
    private static final int SHOOT_CYCLE = 30;
    private int shootCounter = 0;

    public EliteEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new EliteShootStrategy();
    }

    @Override
    protected void performMove() {
        locationY += speedY;
    }

    @Override
    protected void checkBounds() {
        if (locationY >= GameConfig.WINDOW_HEIGHT) {
            vanish();
        }
    }

    @Override
    public List<BaseBullet> shoot() {
        List<BaseBullet> res = new LinkedList<>();
        shootCounter++;
        if (shootCounter >= SHOOT_CYCLE) {
            shootCounter = 0;
            if (shootStrategy != null) {
                res.addAll(shootStrategy.shoot(this.getLocationX(), this.getLocationY(), 5, 10));
            }
        }
        return res;
    }
}
