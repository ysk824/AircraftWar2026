package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.game.GameConfig;
import edu.hitsz.aircraftwar2026.shoot.ShootStrategy;
import edu.hitsz.aircraftwar2026.shoot.StraightShootStrategy;

import java.util.LinkedList;
import java.util.List;

/**
 * 英雄飞机，由玩家操控。
 *
 * <p>单例模式保证全局只有一个英雄机；策略模式支持道具切换弹道。
 * 迁移差异：初始坐标不再用写死的 512×768，改为读取 {@link GameConfig}，
 * 并在 Surface 尺寸确定后调用 {@link #reset()} 重新定位。</p>
 */
public class HeroAircraft extends AbstractAircraft {

    private static volatile HeroAircraft instance;

    /** 子弹威力 */
    private final int power = 30;

    private HeroAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new StraightShootStrategy();
    }

    /**
     * 获取单例实例（延迟初始化，保证第一次创建时 GameConfig 已可用）。
     */
    public static HeroAircraft getInstance() {
        if (instance == null) {
            synchronized (HeroAircraft.class) {
                if (instance == null) {
                    instance = new HeroAircraft(
                            GameConfig.WINDOW_WIDTH / 2,
                            GameConfig.WINDOW_HEIGHT - 100,
                            0, 0, 100);
                }
            }
        }
        return instance;
    }

    /** 英雄机由手指控制，不通过 forward 移动 */
    @Override
    public void forward() {
        // 空实现：位置由触屏事件直接设置
    }

    @Override
    public List<BaseBullet> shoot() {
        if (shootStrategy != null) {
            return shootStrategy.shoot(this.getLocationX(), this.getLocationY(), -10, power);
        }
        return new LinkedList<>();
    }

    /** 道具效果：加血，不超过最大生命值 */
    public void increaseHp(int increase) {
        hp += increase;
        if (hp > maxHp) {
            hp = maxHp;
        }
    }

    @Override
    public void setShootStrategy(ShootStrategy shootStrategy) {
        this.shootStrategy = shootStrategy;
    }

    /**
     * 重置英雄机状态（新游戏开始时恢复初始状态）。
     */
    public void reset() {
        this.hp = this.maxHp;
        this.isValid = true;
        this.frozen = false;
        this.freezeTimer = 0;
        this.locationX = GameConfig.WINDOW_WIDTH / 2;
        this.locationY = GameConfig.WINDOW_HEIGHT - 100;
        this.shootStrategy = new StraightShootStrategy();
    }

    @Override
    public ShootStrategy getShootStrategy() {
        return this.shootStrategy;
    }

    /** 英雄机免疫炸弹 */
    @Override
    public void onBombExplode() {
        // 空实现
    }

    /** 英雄机不通过模板方法移动 */
    @Override
    protected void performMove() {
        // 空实现
    }
}
