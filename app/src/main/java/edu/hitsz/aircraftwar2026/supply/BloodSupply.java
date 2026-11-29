package edu.hitsz.aircraftwar2026.supply;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;

/**
 * 加血道具：恢复一定生命值，不超过最大生命值。
 */
public class BloodSupply extends AbstractSupply {

    /** 加血数量 */
    private static final int BLOOD = 30;

    public BloodSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void effect(HeroAircraft heroAircraft) {
        heroAircraft.increaseHp(BLOOD);
        this.vanish();
    }
}
