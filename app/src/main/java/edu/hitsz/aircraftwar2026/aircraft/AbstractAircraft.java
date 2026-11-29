package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.basic.AbstractFlyingObject;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.observer.BombObserver;
import edu.hitsz.aircraftwar2026.shoot.ShootStrategy;

import java.util.List;

/**
 * 所有种类飞机的抽象父类。
 *
 * <p>实现了 {@link BombObserver}（观察者模式），并用 {@link #aircraftAction()}
 * 定义空中单位每帧的动作骨架（模板方法模式）。迁移时逻辑未改动。</p>
 */
public abstract class AbstractAircraft extends AbstractFlyingObject implements BombObserver {

    /** 最大生命值 */
    protected int maxHp;
    protected int hp;
    /** 射击策略 */
    protected ShootStrategy shootStrategy;
    /** 冻结状态 */
    protected boolean frozen = false;
    protected int freezeTimer = 0;

    public AbstractAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY);
        this.hp = hp;
        this.maxHp = hp;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public void setFrozen(boolean frozen) {
        this.frozen = frozen;
    }

    public void setFreezeTimer(int freezeTimer) {
        this.freezeTimer = freezeTimer;
    }

    public void freezeTick() {
        if (frozen && freezeTimer > 0) {
            freezeTimer--;
            if (freezeTimer <= 0) {
                frozen = false;
            }
        }
    }

    @Override
    public void forward() {
        if (frozen) {
            return;
        }
        super.forward();
    }

    public void decreaseHp(int decrease) {
        hp -= decrease;
        if (hp <= 0) {
            hp = 0;
            vanish();
        }
    }

    public int getHp() {
        return hp;
    }

    public void setShootStrategy(ShootStrategy shootStrategy) {
        this.shootStrategy = shootStrategy;
    }

    public ShootStrategy getShootStrategy() {
        return shootStrategy;
    }

    /**
     * 飞机射击方法。
     *
     * @return 可射击对象返回子弹列表，非可射击对象返回空列表
     */
    public abstract List<BaseBullet> shoot();

    // ==================== 观察者模式 ====================

    /**
     * 响应炸弹爆炸事件：默认行为是敌机被炸弹直接摧毁；
     * 英雄机重写此方法以免疫炸弹。
     */
    @Override
    public void onBombExplode() {
        this.vanish();
    }

    // ==================== 模板方法模式 ====================

    /**
     * 模板方法：空中单位每帧执行的动作流程（骨架固定，步骤由子类实现）。
     */
    public final void aircraftAction() {
        if (this.notValid()) {
            return;
        }
        beforeMove();
        if (!isFrozen()) {
            performMove();
        }
        checkBounds();
        if (isFrozen()) {
            freezeTick();
        }
    }

    /**
     * 钩子方法：移动前处理，子类可重写。
     */
    protected void beforeMove() {
        // 默认空实现
    }

    /**
     * 抽象方法：执行移动，不同敌机有不同的移动方式。
     */
    protected abstract void performMove();

    /**
     * 具体方法：边界检查，子类可重写。
     */
    protected void checkBounds() {
        // 默认不超出边界
    }
}
