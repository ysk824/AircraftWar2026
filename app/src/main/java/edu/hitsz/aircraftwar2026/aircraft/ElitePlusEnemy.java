package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.game.GameConfig;
import edu.hitsz.aircraftwar2026.shoot.ElitePlusShootStrategy;

import java.util.LinkedList;
import java.util.List;

/**
 * 精锐敌机：左右移动 + 双排射击，有概率掉落 4 种道具。
 */
public class ElitePlusEnemy extends AbstractAircraft {

    private static final int SHOOT_CYCLE = 25;
    private int shootCounter = 0;

    public ElitePlusEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new ElitePlusShootStrategy();
    }

    @Override
    protected void performMove() {
        locationX += speedX;
        locationY += speedY;
    }

    @Override
    protected void checkBounds() {
        // 左右碰壁反弹
        if (locationX <= 0 || locationX >= GameConfig.WINDOW_WIDTH) {
            speedX = -speedX;
        }
        // 向下出界消失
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
                res.addAll(shootStrategy.shoot(this.getLocationX(), this.getLocationY(), 6, 15));
            }
        }
        return res;
    }
}
