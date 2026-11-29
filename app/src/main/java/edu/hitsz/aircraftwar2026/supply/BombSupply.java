package edu.hitsz.aircraftwar2026.supply;

import android.util.Log;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;

/**
 * 炸弹道具：清除全屏敌机（通过观察者模式广播，由 BaseGame 触发）。
 *
 * <p>迁移差异：Windows 版用 {@code System.out.println} 打日志，Android 上标准输出不进
 * Logcat，改为 {@link Log#d(String, String)}。</p>
 */
public class BombSupply extends AbstractSupply {

    private static final String TAG = "BombSupply";

    public BombSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void effect(HeroAircraft heroAircraft) {
        Log.d(TAG, "BombSupply active!");
        this.vanish();
    }
}
