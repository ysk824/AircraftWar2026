package edu.hitsz.aircraftwar2026.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.util.Log;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;

/**
 * 游戏主循环（迁移步骤 3：SurfaceView + 绘制子线程）。
 *
 * <p>Windows 版是 {@code Game extends JPanel}，重写 {@code paint(Graphics)}，由
 * {@code javax.swing.Timer} 每 40ms 触发一次重绘。Android 上 View 只能在主线程画，
 * 高频重绘会阻塞 UI 线程（>5s 即 ANR），因此改成 {@link SurfaceView}：</p>
 *
 * <ul>
 *     <li>拥有独立的 Surface 与双缓冲，可以在子线程 {@code lockCanvas()} 直接画；</li>
 *     <li>实现 {@link SurfaceHolder.Callback}，在 {@code surfaceCreated} 中启动绘制线程、
 *     在 {@code surfaceDestroyed} 中停止它（与 Activity 生命周期同步）；</li>
 *     <li>实现 {@link Runnable}，在 {@code run()} 中 "锁定画布 → 绘制 → 解锁提交"，
 *     每帧 40ms，等价于原来的 Timer 调度。</li>
 * </ul>
 *
 * <p>线程边界：{@code run()} 跑在子线程，只负责"算"和"画"，不碰任何 UI 控件。</p>
 */
public class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    protected static final String TAG = "BaseGame";

    /** 每帧时长（ms），与 Windows 版 Timer 的 40ms 保持一致 */
    private static final long FRAME_INTERVAL = 40L;

    private final SurfaceHolder holder;

    /** 绘制标志位：false 时绘制线程退出循环 */
    private volatile boolean drawing = false;
    private Thread drawThread;

    /** 背景滚动偏移 */
    private int backGroundTop = 0;

    /** 复用的绘制对象，避免每帧 new 造成 GC 抖动 */
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bgRect = new RectF();

    protected final HeroAircraft heroAircraft;
    protected final String difficulty;

    /** 是否已经初始化过一局（Surface 重建时不要重置游戏状态） */
    private boolean firstStart = true;

    public BaseGame(Context context, String difficulty) {
        super(context);
        this.difficulty = difficulty;
        this.heroAircraft = HeroAircraft.getInstance();

        holder = getHolder();
        holder.addCallback(this);
        // 背景半透明，减少 Surface 合成开销
        holder.setFormat(PixelFormat.TRANSLUCENT);

        setFocusable(true);
        setKeepScreenOn(true);
    }

    // ==================== SurfaceHolder.Callback ====================

    @Override
    public void surfaceCreated(SurfaceHolder surfaceHolder) {
        Log.d(TAG, "surfaceCreated, size=" + getWidth() + "x" + getHeight());
        // 先确定世界尺寸，再加载图片、复位英雄机
        updateWorldSize(getWidth(), getHeight());
        ImageManager.load(getContext().getApplicationContext());
        if (firstStart) {
            heroAircraft.reset();
            firstStart = false;
        }
        drawing = true;
        drawThread = new Thread(this, "game-draw-thread");
        drawThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder surfaceHolder, int format, int width, int height) {
        updateWorldSize(width, height);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder surfaceHolder) {
        Log.d(TAG, "surfaceDestroyed: 停止绘制线程");
        drawing = false;
        Thread thread = drawThread;
        drawThread = null;
        if (thread != null) {
            try {
                // 等线程真正退出，避免 Surface 释放后仍在绘制导致闪退
                thread.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void updateWorldSize(int widthPx, int heightPx) {
        if (widthPx > 0 && heightPx > 0) {
            GameConfig.update(widthPx, heightPx);
        }
    }

    // ==================== 绘制线程 ====================

    @Override
    public void run() {
        while (drawing) {
            long frameStart = System.currentTimeMillis();
            updateGame();
            drawFrame();
            long cost = System.currentTimeMillis() - frameStart;
            long sleep = FRAME_INTERVAL - cost;
            if (sleep > 0) {
                try {
                    Thread.sleep(sleep);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        Log.d(TAG, "绘制线程退出");
    }

    /**
     * 一帧的逻辑更新（步骤 4 接入敌机、子弹、碰撞与计分）。
     */
    protected void updateGame() {
        // 步骤 3 只跑绘制管线，游戏逻辑在步骤 4 接入
    }

    private void drawFrame() {
        Canvas canvas = null;
        try {
            canvas = holder.lockCanvas();
            if (canvas == null) {
                return;
            }
            synchronized (holder) {
                canvas.drawColor(Color.BLACK);
                canvas.save();
                // 设计坐标 → 屏幕像素：所有绘制都按 512 宽的世界坐标写
                canvas.scale(GameConfig.SCALE, GameConfig.SCALE);
                drawBackground(canvas);
                drawHero(canvas);
                canvas.restore();
            }
        } catch (Exception e) {
            Log.e(TAG, "绘制异常", e);
        } finally {
            if (canvas != null) {
                try {
                    // 必须解锁提交，否则画面不更新（黑屏）
                    holder.unlockCanvasAndPost(canvas);
                } catch (Exception e) {
                    Log.e(TAG, "unlockCanvasAndPost 异常", e);
                }
            }
        }
    }

    /**
     * 背景上下滚动：两张背景首尾相接，每帧整体下移 1 个设计单位。
     */
    private void drawBackground(Canvas canvas) {
        Bitmap bg = ImageManager.BACKGROUND_IMAGE;
        if (bg == null) {
            return;
        }
        int worldWidth = GameConfig.WINDOW_WIDTH;
        int worldHeight = GameConfig.WINDOW_HEIGHT;

        bgRect.set(0, backGroundTop - worldHeight, worldWidth, backGroundTop);
        canvas.drawBitmap(bg, null, bgRect, paint);
        bgRect.set(0, backGroundTop, worldWidth, backGroundTop + worldHeight);
        canvas.drawBitmap(bg, null, bgRect, paint);

        backGroundTop += 1;
        if (backGroundTop >= worldHeight) {
            backGroundTop = 0;
        }
    }

    private void drawHero(Canvas canvas) {
        Bitmap hero = ImageManager.HERO_IMAGE;
        if (hero == null) {
            return;
        }
        canvas.drawBitmap(hero,
                heroAircraft.getLocationX() - hero.getWidth() / 2f,
                heroAircraft.getLocationY() - hero.getHeight() / 2f,
                paint);
    }
}
