package edu.hitsz.aircraftwar2026.game;

/**
 * 世界坐标配置（迁移新增类，用来替代 Windows 版写死的 512×768 窗口常量）。
 *
 * <p>迁移前：所有实体直接用 {@code Main.WINDOW_WIDTH/HEIGHT}（固定 512×768 像素），
 * 换到 1080×2400 的手机上飞机就会跑出屏幕、位置全部偏移。</p>
 *
 * <p>迁移后的做法：世界坐标系仍然沿用设计分辨率——宽度固定 {@link #DESIGN_WIDTH}=512，
 * 高度按设备屏幕的宽高比换算（{@link #WINDOW_HEIGHT}）。绘制时 {@code canvas.scale(SCALE, SCALE)}
 * 把设计坐标映射到真实像素，触屏坐标再除以 {@code SCALE} 还原成设计坐标。
 * 这样游戏规则、速度、碰撞全部保持在 512 宽的设计空间内，不受设备分辨率影响。</p>
 */
public final class GameConfig {

    /** 设计分辨率宽度（沿用 Windows 版窗口宽度） */
    public static final int DESIGN_WIDTH = 512;
    /** 设计分辨率高度（沿用 Windows 版窗口高度，实际高度按屏幕比例换算） */
    public static final int DESIGN_HEIGHT = 768;

    /** 世界宽度（设计单位） */
    public static int WINDOW_WIDTH = DESIGN_WIDTH;
    /** 世界高度（设计单位，随设备屏幕比例变化） */
    public static int WINDOW_HEIGHT = DESIGN_HEIGHT;
    /** 设计单位 → 屏幕像素的比例（= 屏宽 / DESIGN_WIDTH） */
    public static float SCALE = 1f;

    private GameConfig() {
    }

    /**
     * 由 Surface 的真实像素尺寸更新世界尺寸。
     *
     * @param widthPx  视图宽度（像素）
     * @param heightPx 视图高度（像素）
     */
    public static void update(int widthPx, int heightPx) {
        if (widthPx <= 0 || heightPx <= 0) {
            return;
        }
        SCALE = widthPx / (float) DESIGN_WIDTH;
        WINDOW_WIDTH = DESIGN_WIDTH;
        WINDOW_HEIGHT = Math.round(heightPx / SCALE);
    }

    /** 屏幕像素 x → 世界坐标 x */
    public static float toWorldX(float pixelX) {
        return pixelX / SCALE;
    }

    /** 屏幕像素 y → 世界坐标 y */
    public static float toWorldY(float pixelY) {
        return pixelY / SCALE;
    }

    public static int clampX(float x, int halfWidth) {
        if (x < halfWidth) {
            return halfWidth;
        }
        return (int) Math.min(x, WINDOW_WIDTH - halfWidth);
    }

    public static int clampY(float y, int halfHeight) {
        if (y < halfHeight) {
            return halfHeight;
        }
        return (int) Math.min(y, WINDOW_HEIGHT - halfHeight);
    }

    public static boolean isReady() {
        return SCALE > 0f && WINDOW_HEIGHT > 0;
    }
}
