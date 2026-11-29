package edu.hitsz.aircraftwar2026.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * 炸弹事件主题（观察者模式）：管理观察者并在炸弹引爆时广播。
 */
public class BombSubject {

    private final List<BombObserver> observers = new ArrayList<>();

    public void addObserver(BombObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(BombObserver observer) {
        observers.remove(observer);
    }

    public void clearObservers() {
        observers.clear();
    }

    /**
     * 炸弹爆炸：通知所有观察者（复制列表，避免遍历时修改）。
     */
    public void notifyBombExplode() {
        List<BombObserver> snapshot = new ArrayList<>(observers);
        for (BombObserver observer : snapshot) {
            observer.onBombExplode();
        }
    }
}
