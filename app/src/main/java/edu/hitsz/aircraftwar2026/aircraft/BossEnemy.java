package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.game.GameConfig;
import edu.hitsz.aircraftwar2026.shoot.BossRingShootStrategy;

import java.util.LinkedList;
import java.util.List;

/**
 * Boss 敌机：悬浮于界面上方，仅左右移动，环射 20 颗子弹。
 */
public class BossEnemy extends AbstractAircraft {

    private static final int SHOOT_CYCLE = 60;
    private int shootCounter = 0;

    /** Boss 悬浮的 y 坐标 */
    private final int hoverY;
    private final int minX = 50;
    private final int maxX;

    public BossEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.hoverY = locationY;
        this.maxX = GameConfig.WINDOW_WIDTH - 50;
        this.shootStrategy = new BossRingShootStrategy();
    }

    @Override
    protected void performMove() {
        locationX += speedX;
        // 保持悬浮在固定 y 坐标
        if (Math.abs(locationY - hoverY) > 5) {
            locationY = hoverY;
        }
    }

    @Override
    protected void checkBounds() {
        // 左右移动碰壁反弹；Boss 不因出界消失
        if (locationX <= minX || locationX >= maxX) {
            speedX = -speedX;
        }
    }

    @Override
    public List<BaseBullet> shoot() {
        List<BaseBullet> res = new LinkedList<>();
        shootCounter++;
        if (shootCounter >= SHOOT_CYCLE) {
            shootCounter = 0;
            if (shootStrategy != null) {
                res.addAll(shootStrategy.shoot(this.getLocationX(), this.getLocationY(), 5, 25));
            }
        }
        return res;
    }
}
