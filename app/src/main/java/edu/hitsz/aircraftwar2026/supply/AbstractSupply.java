package edu.hitsz.aircraftwar2026.supply;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import edu.hitsz.aircraftwar2026.basic.AbstractFlyingObject;
import edu.hitsz.aircraftwar2026.game.GameConfig;

/**
 * 道具抽象父类：缓慢下落，出界消失，被英雄机拾取后生效。
 */
public abstract class AbstractSupply extends AbstractFlyingObject {

    public AbstractSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void forward() {
        super.forward();
        // 判定 y 轴向下飞行出界
        if (locationY >= GameConfig.WINDOW_HEIGHT) {
            vanish();
        }
    }

    /**
     * 道具效果。
     *
     * @param heroAircraft 英雄机
     */
    public abstract void effect(HeroAircraft heroAircraft);
}
