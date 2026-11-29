package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.game.GameConfig;
import edu.hitsz.aircraftwar2026.shoot.EliteProShootStrategy;

import java.util.LinkedList;
import java.util.List;

/**
 * 王牌敌机：左右移动 + 扇形散射 3 颗子弹，有概率掉落全部 5 种道具。
 */
public class EliteProEnemy extends AbstractAircraft {

    private static final int SHOOT_CYCLE = 20;
    private int shootCounter = 0;

    public EliteProEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new EliteProShootStrategy();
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
                res.addAll(shootStrategy.shoot(this.getLocationX(), this.getLocationY(), 7, 20));
            }
        }
        return res;
    }
}
