package edu.hitsz.aircraftwar2026.basic;

import android.graphics.Bitmap;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.game.GameConfig;
import edu.hitsz.aircraftwar2026.game.ImageManager;

/**
 * 可飞行对象的基类（纯逻辑，迁移时只换了图片类型与边界常量来源）。
 *
 * <p>与 Windows 版的差异：</p>
 * <ul>
 *     <li>{@code BufferedImage} → {@link Bitmap}；</li>
 *     <li>边界判断从写死的 {@code Main.WINDOW_WIDTH} 改为可变的 {@link GameConfig#WINDOW_WIDTH}，
 *     这样在不同分辨率设备上世界宽度依然一致（设计单位）。</li>
 * </ul>
 */
public abstract class AbstractFlyingObject {

    /** locationX, locationY 为图片中心位置坐标（设计单位） */
    protected int locationX;
    protected int locationY;

    /** x, y 轴移动速度（设计单位/帧） */
    protected int speedX;
    protected int speedY;

    /** 图片，null 表示未设置 */
    protected Bitmap image = null;

    /** x 轴长度，根据图片尺寸获得，-1 表示未设置 */
    protected int width = -1;

    /** y 轴长度，根据图片尺寸获得，-1 表示未设置 */
    protected int height = -1;

    /** 有效（生存）标记，标记为 false 的对象会在下次刷新时清除 */
    protected boolean isValid = true;

    public AbstractFlyingObject() {
    }

    public AbstractFlyingObject(int locationX, int locationY, int speedX, int speedY) {
        this.locationX = locationX;
        this.locationY = locationY;
        this.speedX = speedX;
        this.speedY = speedY;
    }

    /**
     * 可飞行对象根据速度移动；若触碰到横向边界，横向速度反向。
     */
    public void forward() {
        locationX += speedX;
        locationY += speedY;
        if (locationX <= 0 || locationX >= GameConfig.WINDOW_WIDTH) {
            // 横向超出边界后反向
            speedX = -speedX;
        }
    }

    /**
     * 碰撞检测：对方与我方覆盖区域有交叉即判定撞击。
     *
     * <p>非飞机对象区域：横向 [x - width/2, x + width/2]，纵向 [y - height/2, y + height/2]；
     * 飞机对象纵向按 height/4 缩放，判定更宽松（与 Windows 版一致）。</p>
     *
     * @param flyingObject 撞击对方
     * @return true：我方被击中
     */
    public boolean crash(AbstractFlyingObject flyingObject) {
        int factor = this instanceof AbstractAircraft ? 2 : 1;
        int fFactor = flyingObject instanceof AbstractAircraft ? 2 : 1;

        int x = flyingObject.getLocationX();
        int y = flyingObject.getLocationY();
        int fWidth = flyingObject.getWidth();
        int fHeight = flyingObject.getHeight();

        return x + (fWidth + this.getWidth()) / 2 > locationX
                && x - (fWidth + this.getWidth()) / 2 < locationX
                && y + (fHeight / fFactor + this.getHeight() / factor) / 2 > locationY
                && y - (fHeight / fFactor + this.getHeight() / factor) / 2 < locationY;
    }

    public int getLocationX() {
        return locationX;
    }

    public int getLocationY() {
        return locationY;
    }

    public void setLocation(double locationX, double locationY) {
        this.locationX = (int) locationX;
        this.locationY = (int) locationY;
    }

    public int getSpeedY() {
        return speedY;
    }

    public Bitmap getImage() {
        if (image == null) {
            image = ImageManager.get(this);
        }
        return image;
    }

    public int getWidth() {
        if (width == -1) {
            width = ImageManager.get(this).getWidth();
        }
        return width;
    }

    public int getHeight() {
        if (height == -1) {
            height = ImageManager.get(this).getHeight();
        }
        return height;
    }

    /**
     * 标记消失：isValid = false，notValid() 变为 true。
     */
    public void vanish() {
        isValid = false;
    }

    public boolean notValid() {
        return !this.isValid;
    }
}
