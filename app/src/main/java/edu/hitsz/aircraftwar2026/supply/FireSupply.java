package edu.hitsz.aircraftwar2026.supply;

import android.util.Log;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import edu.hitsz.aircraftwar2026.shoot.ScatterShootStrategy;

/**
 * 火力道具：英雄机弹道切换为散射（策略模式）。
 */
public class FireSupply extends AbstractSupply {

    private static final String TAG = "FireSupply";

    public FireSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void effect(HeroAircraft heroAircraft) {
        Log.d(TAG, "FireSupply active!");
        heroAircraft.setShootStrategy(new ScatterShootStrategy());
        this.vanish();
    }
}
