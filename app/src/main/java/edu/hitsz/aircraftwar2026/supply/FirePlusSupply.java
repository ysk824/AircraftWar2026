package edu.hitsz.aircraftwar2026.supply;

import android.util.Log;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import edu.hitsz.aircraftwar2026.shoot.RingShootStrategy;

/**
 * 超级火力道具：英雄机弹道切换为环射（策略模式）。
 */
public class FirePlusSupply extends AbstractSupply {

    private static final String TAG = "FirePlusSupply";

    public FirePlusSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void effect(HeroAircraft heroAircraft) {
        Log.d(TAG, "FirePlusSupply active!");
        heroAircraft.setShootStrategy(new RingShootStrategy());
        this.vanish();
    }
}
