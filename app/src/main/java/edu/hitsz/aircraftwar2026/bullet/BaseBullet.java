package edu.hitsz.aircraftwar2026.bullet;

import edu.hitsz.aircraftwar2026.basic.AbstractFlyingObject;
import edu.hitsz.aircraftwar2026.game.GameConfig;

/**
 * 子弹基类（纯逻辑迁移）。
 */
public abstract class BaseBullet extends AbstractFlyingObject {

    private final int power;

    public BaseBullet(int locationX, int locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY);
        this.power = power;
    }

    @Override
    public void forward() {
        super.forward();

        // 判定 x 轴出界
        if (locationX <= 0 || locationX >= GameConfig.WINDOW_WIDTH) {
            vanish();
        }

        // 判定 y 轴出界（向下出界、向上出界、静止子弹安全兜底）
        if (speedY > 0 && locationY >= GameConfig.WINDOW_HEIGHT) {
            vanish();
        } else if (speedY < 0 && locationY <= 0) {
            vanish();
        } else if (speedY == 0
                && (locationY < -getHeight() || locationY > GameConfig.WINDOW_HEIGHT + getHeight())) {
            // 速度为 0 的静止子弹，超出屏幕范围时清除
            vanish();
        }
    }

    public int getPower() {
        return power;
    }
}
