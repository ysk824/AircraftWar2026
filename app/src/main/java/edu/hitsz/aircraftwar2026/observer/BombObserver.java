package edu.hitsz.aircraftwar2026.observer;

/**
 * 炸弹观察者接口（观察者模式）：定义炸弹爆炸事件的响应接口。
 */
public interface BombObserver {

    /**
     * 响应炸弹爆炸事件。
     */
    void onBombExplode();
}
