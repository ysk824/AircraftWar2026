package edu.hitsz.aircraftwar2026.game;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import edu.hitsz.aircraftwar2026.R;

/**
 * 图片管理器（迁移步骤 2：资源与图片加载）。
 *
 * <p>Windows 版用 {@code ImageIO.read(new FileInputStream("src/images/hero.png"))}
 * 从磁盘读 {@code BufferedImage}；Android 的图片必须放进 {@code res/drawable}，
 * 通过 {@link BitmapFactory#decodeResource(Resources, int, BitmapFactory.Options)}
 * 用资源 ID 解码成 {@link Bitmap}。</p>
 *
 * <p>两个关键点：</p>
 * <ol>
 *     <li>资源文件名只能是小写字母、数字、下划线（{@code elitePlus.png} 必须改成
 *     {@code elite_plus.png}），否则 R 文件不生成、报 “Cannot resolve symbol R”；</li>
 *     <li>{@code inScaled = false}：禁止按屏幕密度二次缩放，让 Bitmap 保持图片原始像素，
 *     与 Windows 版“1 图片像素 = 1 设计坐标”的假设保持一致。</li>
 * </ol>
 *
 * <p>解码只在启动时做一次并缓存为静态字段，绘制循环里只读不 decode，
 * 避免每帧解码导致内存暴涨与卡顿。</p>
 */
public class ImageManager {

    private static final String TAG = "ImageManager";

    public static Bitmap BACKGROUND_IMAGE;
    public static Bitmap HERO_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap ELITE_ENEMY_IMAGE;
    public static Bitmap ELITE_PLUS_ENEMY_IMAGE;
    public static Bitmap ELITE_PRO_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    public static Bitmap BLOOD_SUPPLY_IMAGE;
    public static Bitmap FIRE_SUPPLY_IMAGE;
    public static Bitmap FIRE_PLUS_SUPPLY_IMAGE;
    public static Bitmap BOMB_SUPPLY_IMAGE;
    public static Bitmap FREEZE_SUPPLY_IMAGE;

    /** 是否已加载，保证只解码一次 */
    private static boolean loaded = false;

    private ImageManager() {
    }

    /**
     * 加载全部图片资源（在游戏 Surface 创建时调用一次）。
     *
     * @param context 建议传 {@code getApplicationContext()}，避免长生命周期对象持有 Activity
     */
    public static void load(Context context) {
        if (loaded) {
            return;
        }
        Resources res = context.getApplicationContext().getResources();
        BitmapFactory.Options options = new BitmapFactory.Options();
        // 保持原始像素，不按 density 缩放
        options.inScaled = false;
        // RGB_565 省一半内存，飞机大战图片无透明渐变需求，透明通道由 PNG 决定，这里保留 ARGB
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;

        BACKGROUND_IMAGE = decode(res, R.drawable.bg, options);
        HERO_IMAGE = decode(res, R.drawable.hero, options);
        MOB_ENEMY_IMAGE = decode(res, R.drawable.mob, options);
        ELITE_ENEMY_IMAGE = decode(res, R.drawable.elite, options);
        ELITE_PLUS_ENEMY_IMAGE = decode(res, R.drawable.elite_plus, options);
        ELITE_PRO_ENEMY_IMAGE = decode(res, R.drawable.elite_pro, options);
        BOSS_ENEMY_IMAGE = decode(res, R.drawable.boss, options);
        HERO_BULLET_IMAGE = decode(res, R.drawable.bullet_hero, options);
        ENEMY_BULLET_IMAGE = decode(res, R.drawable.bullet_enemy, options);
        BLOOD_SUPPLY_IMAGE = decode(res, R.drawable.prop_blood, options);
        FIRE_SUPPLY_IMAGE = decode(res, R.drawable.prop_bullet, options);
        FIRE_PLUS_SUPPLY_IMAGE = decode(res, R.drawable.prop_bullet_plus, options);
        BOMB_SUPPLY_IMAGE = decode(res, R.drawable.prop_bomb, options);
        FREEZE_SUPPLY_IMAGE = decode(res, R.drawable.prop_freeze, options);

        loaded = true;
        Log.d(TAG, "图片资源加载完成：background=" + size(BACKGROUND_IMAGE)
                + ", hero=" + size(HERO_IMAGE) + ", mob=" + size(MOB_ENEMY_IMAGE));
    }

    private static Bitmap decode(Resources res, int drawableId, BitmapFactory.Options options) {
        Bitmap bitmap = BitmapFactory.decodeResource(res, drawableId, options);
        if (bitmap == null) {
            throw new IllegalStateException("图片解码失败，检查 res/drawable 下的文件名与资源 ID：0x"
                    + Integer.toHexString(drawableId));
        }
        return bitmap;
    }

    private static String size(Bitmap bitmap) {
        return bitmap == null ? "null" : bitmap.getWidth() + "x" + bitmap.getHeight();
    }

    public static boolean isLoaded() {
        return loaded;
    }
}
