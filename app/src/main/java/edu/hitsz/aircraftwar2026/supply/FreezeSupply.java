package edu.hitsz.aircraftwar2026.supply;

import android.util.Log;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;

/**
 * 冰冻道具：使全屏敌机停止移动一段时间（冻结逻辑由 BaseGame 统一处理）。
 */
public class FreezeSupply extends AbstractSupply {

    private static final String TAG = "FreezeSupply";

    public FreezeSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void effect(HeroAircraft heroAircraft) {
        Log.d(TAG, "FreezeSupply active!");
        this.vanish();
    }
}
