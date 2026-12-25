package edu.hitsz.aircraftwar2026.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;

import java.util.LinkedList;
import java.util.List;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.aircraft.BossEnemy;
import edu.hitsz.aircraftwar2026.aircraft.BossEnemyFactory;
import edu.hitsz.aircraftwar2026.aircraft.EliteEnemy;
import edu.hitsz.aircraftwar2026.aircraft.EliteEnemyFactory;
import edu.hitsz.aircraftwar2026.aircraft.ElitePlusEnemy;
import edu.hitsz.aircraftwar2026.aircraft.ElitePlusEnemyFactory;
import edu.hitsz.aircraftwar2026.aircraft.EliteProEnemy;
import edu.hitsz.aircraftwar2026.aircraft.EliteProEnemyFactory;
import edu.hitsz.aircraftwar2026.aircraft.EnemyFactory;
import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import edu.hitsz.aircraftwar2026.aircraft.MobEnemy;
import edu.hitsz.aircraftwar2026.aircraft.MobEnemyFactory;
import edu.hitsz.aircraftwar2026.basic.AbstractFlyingObject;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.music.MyMediaPlayer;
import edu.hitsz.aircraftwar2026.music.MySoundPool;
import edu.hitsz.aircraftwar2026.observer.BombSubject;
import edu.hitsz.aircraftwar2026.supply.AbstractSupply;
import edu.hitsz.aircraftwar2026.supply.BombSupply;
import edu.hitsz.aircraftwar2026.supply.FreezeSupply;
import edu.hitsz.aircraftwar2026.supply.SupplyFactory;

/**
 * 游戏主循环（迁移步骤 3 + 4：SurfaceView 绘制线程 + 触屏交互与完整游戏逻辑）。
 *
 * <p>Windows 版结构：{@code Game extends JPanel} + {@code javax.swing.Timer}（40ms）
 * + {@code paint(Graphics)} + {@code MouseAdapter}。Android 版对应关系：</p>
 *
 * <table>
 *     <tr><th>Windows</th><th>Android</th></tr>
 *     <tr><td>JPanel.paint(Graphics)</td><td>SurfaceView + SurfaceHolder.lockCanvas() → Canvas</td></tr>
 *     <tr><td>javax.swing.Timer 40ms</td><td>绘制子线程 while(running) + Thread.sleep(40)</td></tr>
 *     <tr><td>MouseAdapter.mouseMoved</td><td>setOnTouchListener + MotionEvent</td></tr>
 *     <tr><td>ImageIO + BufferedImage</td><td>BitmapFactory + Bitmap（ImageManager 统一缓存）</td></tr>
 * </table>
 *
 * <p><b>线程边界</b>：{@link #run()} 跑在子线程，只做逻辑与绘制，不碰任何 UI 控件；
 * 需要通知界面（如实验三的排行榜跳转）时，通过 Activity 的公开方法或 Handler 切回主线程。</p>
 */
public class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    protected static final String TAG = "BaseGame";

    /** 每帧时长（ms），与 Windows 版 Timer 的 40ms 保持一致 */
    private static final long FRAME_INTERVAL = 40L;

    /** 每绘制多少帧打印一次帧率，用于自检线程是否正常跑（约 5 秒一次） */
    private static final int FPS_LOG_FRAMES = 125;

    /** Boss 出现分数阈值 */
    private static final int BOSS_SPAWN_SCORE = 300;

    /** 触屏纵向偏移：手指点按的位置上移一段，避免手指挡住英雄机 */
    private static final float TOUCH_OFFSET = 60f;

    /** 难度参数 */
    private final String difficulty;
    private final int enemyMaxNumber;
    private final int enemySpawnCycle;
    private final int shootCycle;

    private final SurfaceHolder holder;

    /** 绘制标志位：false 时绘制线程退出循环 */
    private volatile boolean drawing = false;
    private Thread drawThread;

    /** 背景滚动偏移 */
    private int backGroundTop = 0;

    private final HeroAircraft heroAircraft;
    private final List<AbstractAircraft> enemyAircrafts = new LinkedList<>();
    private final List<BaseBullet> heroBullets = new LinkedList<>();
    private final List<BaseBullet> enemyBullets = new LinkedList<>();
    private final List<AbstractSupply> supplies = new LinkedList<>();

    /** 炸弹事件主题（观察者模式） */
    private final BombSubject bombSubject = new BombSubject();

    private int enemySpawnCounter = 0;
    private int shootCounter = 0;

    private int score = 0;
    private boolean bossSpawned = false;
    private volatile boolean gameOver = false;

    /** 复用的绘制对象，避免每帧 new 导致 GC 抖动 */
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF dstRect = new RectF();

    /** 是否已经初始化过一局（Surface 重建时不要重置游戏状态） */
    private boolean firstStart = true;

    /** 音频与游戏结束回调需要 Context（用 ApplicationContext，避免持有 Activity） */
    private final Context appContext;

    /** 游戏结束回调：由 Activity 实现，通过 Handler 切回主线程处理 UI */
    private GameOverListener gameOverListener;

    /**
     * 游戏结束监听（实验三）：绘制线程发现英雄机阵亡时回调，
     * 实现方负责用 Handler 把消息发回主线程，再跳页面/弹窗。
     */
    public interface GameOverListener {
        void onGameOver(int score, String difficulty);
    }

    public BaseGame(Context context, String difficulty, int enemyMaxNumber,
                    int enemySpawnCycle, int shootCycle) {
        super(context);
        this.difficulty = difficulty;
        this.enemyMaxNumber = enemyMaxNumber;
        this.enemySpawnCycle = enemySpawnCycle;
        this.shootCycle = shootCycle;
        this.heroAircraft = HeroAircraft.getInstance();
        this.appContext = context.getApplicationContext();

        holder = getHolder();
        holder.addCallback(this);
        holder.setFormat(PixelFormat.TRANSLUCENT);

        setFocusable(true);
        setKeepScreenOn(true);
        initTouchListener();
    }

    /** 注册游戏结束回调（实验三：由 GameActivity 用 Handler 处理） */
    private java.util.function.IntConsumer scoreListener;

    public void setScoreListener(java.util.function.IntConsumer listener) {
        scoreListener = listener;
    }

    public void setGameOverListener(GameOverListener listener) {
        this.gameOverListener = listener;
    }

    /** 播放短音效（子弹击中、拾取道具等），开关状态由 MySoundPool 内部判断 */
    private void playSound(int rawResId) {
        MySoundPool.play(rawResId);
    }

    // ==================== 触屏交互（替换 Windows 的 MouseAdapter） ====================

    private void initTouchListener() {
        setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent motionEvent) {
                return handleTouch(motionEvent);
            }
        });
    }

    /**
     * 处理触屏事件：DOWN / MOVE 时把英雄机拖到手指位置；游戏结束后点击重开。
     */
    private boolean handleTouch(MotionEvent motionEvent) {
        if (!GameConfig.isReady() || !ImageManager.isLoaded()) {
            return true;
        }
        switch (motionEvent.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (gameOver) {
                    if (scoreListener == null) restartGame();
                } else {
                    moveHeroTo(motionEvent.getX(), motionEvent.getY());
                    // 调试用：按下时打印一次世界坐标，便于确认坐标换算与边界钳制是否正常
                    Log.d(TAG, "touch down (" + (int) motionEvent.getX() + ","
                            + (int) motionEvent.getY() + ") -> hero ("
                            + heroAircraft.getLocationX() + "," + heroAircraft.getLocationY() + ")");
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!gameOver) {
                    moveHeroTo(motionEvent.getX(), motionEvent.getY());
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
            default:
                return true;
        }
    }

    /**
     * 屏幕像素坐标 → 世界坐标，并做边界钳制。
     */
    private void moveHeroTo(float pixelX, float pixelY) {
        float worldX = GameConfig.toWorldX(pixelX);
        float worldY = GameConfig.toWorldY(pixelY) - TOUCH_OFFSET;
        int halfWidth = heroAircraft.getWidth() / 2;
        int halfHeight = heroAircraft.getHeight() / 2;
        heroAircraft.setLocation(
                GameConfig.clampX(worldX, halfWidth),
                GameConfig.clampY(worldY, halfHeight));
    }

    // ==================== SurfaceHolder.Callback ====================

    @Override
    public void surfaceCreated(SurfaceHolder surfaceHolder) {
        Log.d(TAG, "surfaceCreated, view=" + getWidth() + "x" + getHeight());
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
        long nextFrameTime = System.currentTimeMillis();
        long fpsStart = nextFrameTime;
        int frames = 0;
        while (drawing) {
            if (!gameOver) {
                updateGame();
            }
            drawFrame();

            long now = System.currentTimeMillis();
            frames++;
            if (frames >= FPS_LOG_FRAMES) {
                Log.d(TAG, String.format("fps=%.1f", frames * 1000f / (now - fpsStart)));
                frames = 0;
                fpsStart = now;
            }

            // 固定步长：按"上一帧基准 + 40ms"计算下一次唤醒时间。
            // 若改成 sleep(40 - 本帧耗时)，一旦绘制耗时超过 40ms（例如软件渲染的模拟器），
            // 就完全不睡，游戏会跑得比设计快；这里的写法能保证平均 25 帧/秒。
            nextFrameTime += FRAME_INTERVAL;
            long sleep = nextFrameTime - now;
            if (sleep > 0) {
                try {
                    Thread.sleep(sleep);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            } else {
                // 落后太多（低端机/软件渲染），重置基准，避免连续追帧
                nextFrameTime = now;
            }
        }
        Log.d(TAG, "绘制线程退出");
    }

    /**
     * 一帧的逻辑更新，顺序与 Windows 版 TimerTask 一致。
     */
    private void updateGame() {
        // 1. 生成敌机
        spawnEnemyAction();
        // 2. 飞机发射子弹
        shootAction();
        // 3. 子弹移动
        bulletsMoveAction();
        // 4. 飞机移动
        aircraftsMoveAction();
        // 5. 道具移动
        suppliesMoveAction();
        // 6. 撞击检测
        crashCheckAction();
        // 7. 后处理
        postProcessAction();
        // 8. 游戏结束检查
        checkResultAction();
    }

    private void spawnEnemyAction() {
        enemySpawnCounter++;
        if (enemySpawnCounter < enemySpawnCycle) {
            return;
        }
        enemySpawnCounter = 0;
        if (enemyAircrafts.size() >= enemyMaxNumber) {
            return;
        }

        int locationX = (int) (Math.random() * (GameConfig.WINDOW_WIDTH - 50));
        int locationY = (int) (Math.random() * GameConfig.WINDOW_HEIGHT * 0.05);
        int speedX;
        int speedY = 8;
        int hp;
        EnemyFactory factory;
        double random = Math.random();

        if (!bossSpawned && score >= BOSS_SPAWN_SCORE) {
            // 达到分数阈值，生成 Boss 敌机
            factory = new BossEnemyFactory();
            locationY = 60;
            speedX = 3;
            speedY = 0;
            hp = 500;
            bossSpawned = true;
            // 切换到 Boss 背景音乐（MediaPlayer 内部会先释放上一首）
            MyMediaPlayer.playBgm(appContext, R.raw.bgm_boss);
        } else if (random < 0.5) {          // 50% 普通敌机
            factory = new MobEnemyFactory();
            speedX = 0;
            hp = 30;
        } else if (random < 0.75) {         // 25% 精英敌机
            factory = new EliteEnemyFactory();
            speedX = 0;
            hp = 60;
        } else if (random < 0.9) {          // 15% 精锐敌机
            factory = new ElitePlusEnemyFactory();
            speedX = 2;
            hp = 90;
        } else {                            // 10% 王牌敌机
            factory = new EliteProEnemyFactory();
            speedX = 3;
            hp = 120;
        }

        AbstractAircraft newEnemy = factory.createEnemy(locationX, locationY, speedX, speedY, hp);
        enemyAircrafts.add(newEnemy);
        // 观察者模式：新敌机注册为炸弹观察者
        bombSubject.addObserver(newEnemy);
    }

    private void shootAction() {
        shootCounter++;
        if (shootCounter < shootCycle) {
            return;
        }
        shootCounter = 0;
        // 英雄机射击
        heroBullets.addAll(heroAircraft.shoot());
        // 敌机射击（被冰冻的敌机不能射击）
        for (AbstractAircraft enemy : enemyAircrafts) {
            if (!enemy.isFrozen()) {
                enemyBullets.addAll(enemy.shoot());
            }
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
        }
    }

    private void aircraftsMoveAction() {
        for (AbstractAircraft enemy : enemyAircrafts) {
            // 模板方法模式：统一的每帧动作流程（含冰冻计时）
            enemy.aircraftAction();
        }
    }

    private void suppliesMoveAction() {
        for (AbstractSupply supply : supplies) {
            supply.forward();
        }
    }

    /**
     * 碰撞检测：敌机子弹打英雄机、英雄子弹打敌机、英雄机撞敌机、英雄机拾取道具。
     */
    private void crashCheckAction() {
        // 1. 敌机子弹攻击英雄机
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) {
                continue;
            }
            if (heroAircraft.crash(bullet)) {
                heroAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
                // 子弹击中音效（敌机子弹命中英雄机）
                playSound(R.raw.bullet_hit);
            }
        }

        // 2. 英雄子弹攻击敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (AbstractAircraft enemy : enemyAircrafts) {
                if (enemy.notValid()) {
                    // 已被其他子弹击毁的敌机不再检测，避免重复计分
                    continue;
                }
                if (enemy.crash(bullet)) {
                    enemy.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    // 子弹击中音效（英雄子弹命中敌机）
                    playSound(R.raw.bullet_hit);
                    if (enemy.notValid()) {
                        scoreAction(enemy);
                    }
                }
            }
        }

        // 3. 英雄机与敌机相撞，均损毁
        //    注意：Windows 版把这段判定写在"英雄子弹"的循环里（只有场上有英雄子弹时才判定），
        //    属于逻辑缺陷，迁移时改为独立的遍历。
        for (AbstractAircraft enemy : enemyAircrafts) {
            if (enemy.notValid()) {
                continue;
            }
            if (enemy.crash(heroAircraft) || heroAircraft.crash(enemy)) {
                enemy.vanish();
                heroAircraft.decreaseHp(Integer.MAX_VALUE);
            }
        }

        // 4. 英雄机拾取道具
        for (AbstractSupply supply : supplies) {
            if (supply.notValid()) {
                continue;
            }
            if (heroAircraft.crash(supply)) {
                supply.effect(heroAircraft);

                if (supply instanceof BombSupply) {
                    // 观察者模式：通知所有敌机观察者
                    bombSubject.notifyBombExplode();
                    // 炸弹爆炸音效
                    playSound(R.raw.bomb_explosion);
                } else {
                    // 拾取道具音效
                    playSound(R.raw.get_supply);
                }

                // 冰冻道具：冻结所有敌机
                if (supply instanceof FreezeSupply) {
                    for (AbstractAircraft enemy : enemyAircrafts) {
                        enemy.setFrozen(true);
                        enemy.setFreezeTimer(100);
                    }
                }
            }
        }
    }

    /**
     * 击毁敌机的奖励：计分 + 按类型掉落道具。
     */
    private void scoreAction(AbstractAircraft enemy) {
        if (enemy instanceof BossEnemy) {
            score += 300;
            for (int i = 0; i < 3; i++) {
                generateSupply(enemy.getLocationX(), enemy.getLocationY(), "boss");
            }
            // Boss 被击毁：切回普通 BGM，并播放爆炸音效
            MyMediaPlayer.playBgm(appContext, R.raw.bgm);
            playSound(R.raw.bomb_explosion);
        } else {
            score += 10;
            if (enemy instanceof EliteEnemy) {
                generateSupply(enemy.getLocationX(), enemy.getLocationY(), "elite");
            } else if (enemy instanceof ElitePlusEnemy) {
                generateSupply(enemy.getLocationX(), enemy.getLocationY(), "elitePlus");
            } else if (enemy instanceof EliteProEnemy) {
                generateSupply(enemy.getLocationX(), enemy.getLocationY(), "elitePro");
            }
        }
        if (scoreListener != null) scoreListener.accept(score);
    }

    /**
     * 生成道具。
     *
     * @param x         道具生成的 x 坐标
     * @param y         道具生成的 y 坐标
     * @param enemyType 被击毁的敌机类型
     */
    private void generateSupply(int x, int y, String enemyType) {
        double probability = 0.3;
        int supplyTypeCount = 3;

        switch (enemyType) {
            case "elite":
                probability = 0.3;
                supplyTypeCount = 3;
                break;
            case "elitePlus":
                probability = 0.4;
                supplyTypeCount = 4;
                break;
            case "elitePro":
                probability = 0.5;
                supplyTypeCount = 5;
                break;
            case "boss":
                probability = 1.0;
                supplyTypeCount = 5;
                break;
            default:
                break;
        }

        if (Math.random() >= probability) {
            return;
        }
        int supplyType = (int) (Math.random() * supplyTypeCount);
        String type;
        switch (supplyType) {
            case 1:
                type = "fire";
                break;
            case 2:
                type = "firePlus";
                break;
            case 3:
                type = "bomb";
                break;
            case 4:
                type = "freeze";
                break;
            case 0:
            default:
                type = "blood";
                break;
        }
        AbstractSupply supply = SupplyFactory.createSupply(type, x, y, 0, 5);
        if (supply != null) {
            supplies.add(supply);
        }
    }

    /**
     * 后处理：清除无效的子弹、敌机、道具。
     */
    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        // 清除无效敌机时，同时从炸弹观察者中移除
        enemyAircrafts.removeIf(enemy -> {
            if (enemy.notValid()) {
                bombSubject.removeObserver(enemy);
                return true;
            }
            return false;
        });
        supplies.removeIf(AbstractFlyingObject::notValid);
    }

    private void checkResultAction() {
        if (heroAircraft.getHp() <= 0) {
            gameOver = true;
            Log.d(TAG, "GAME OVER, score=" + score);
            // 游戏结束音效
            playSound(R.raw.game_over);
            // 子线程不能直接操作 UI：把结果交给 Activity，由它用 Handler 切回主线程处理
            GameOverListener listener = gameOverListener;
            if (listener != null) {
                listener.onGameOver(score, difficulty);
            }
        }
    }

    /**
     * 点击重开一局。
     */
    private void restartGame() {
        heroAircraft.reset();
        enemyAircrafts.clear();
        heroBullets.clear();
        enemyBullets.clear();
        supplies.clear();
        bombSubject.clearObservers();
        enemySpawnCounter = 0;
        shootCounter = 0;
        score = 0;
        bossSpawned = false;
        gameOver = false;
        Log.d(TAG, "重新开始一局");
    }

    // ==================== 绘制 ====================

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
                // 先画子弹后画飞机，子弹显示在飞机下层
                drawObjects(canvas, enemyBullets);
                drawObjects(canvas, heroBullets);
                drawObjects(canvas, enemyAircrafts);
                drawObjects(canvas, supplies);
                drawHero(canvas);
                drawHud(canvas);
                if (gameOver) {
                    drawGameOver(canvas);
                }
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

        dstRect.set(0, backGroundTop - worldHeight, worldWidth, backGroundTop);
        canvas.drawBitmap(bg, null, dstRect, paint);
        dstRect.set(0, backGroundTop, worldWidth, backGroundTop + worldHeight);
        canvas.drawBitmap(bg, null, dstRect, paint);

        backGroundTop += 1;
        if (backGroundTop >= worldHeight) {
            backGroundTop = 0;
        }
    }

    private void drawObjects(Canvas canvas, List<? extends AbstractFlyingObject> objects) {
        for (AbstractFlyingObject object : objects) {
            Bitmap bitmap = object.getImage();
            if (bitmap == null) {
                continue;
            }
            canvas.drawBitmap(bitmap,
                    object.getLocationX() - bitmap.getWidth() / 2f,
                    object.getLocationY() - bitmap.getHeight() / 2f,
                    paint);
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

    /**
     * 绘制分数、生命值与难度（替代 Windows 版 Graphics.drawString）。
     */
    private void drawHud(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(Color.RED);
        paint.setTextSize(22f);
        canvas.drawText("SCORE: " + score, 10, 26, paint);
        canvas.drawText("LIFE: " + heroAircraft.getHp(), 10, 50, paint);
        paint.setColor(Color.WHITE);
        paint.setTextSize(16f);
        canvas.drawText("MODE: " + difficulty, 10, 72, paint);
    }

    private void drawGameOver(Canvas canvas) {
        int worldWidth = GameConfig.WINDOW_WIDTH;
        int worldHeight = GameConfig.WINDOW_HEIGHT;
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(0xB3000000);
        dstRect.set(0, 0, worldWidth, worldHeight);
        canvas.drawRect(dstRect, paint);

        paint.setColor(Color.WHITE);
        paint.setTextSize(44f);
        canvas.drawText("GAME OVER", worldWidth / 2f, worldHeight / 2f - 40, paint);
        paint.setTextSize(26f);
        canvas.drawText("SCORE: " + score, worldWidth / 2f, worldHeight / 2f + 10, paint);
        paint.setTextSize(18f);
        paint.setColor(Color.LTGRAY);
        canvas.drawText(scoreListener == null ? "点击屏幕重新开始" : "已阵亡，等待对手结束", worldWidth / 2f, worldHeight / 2f + 60, paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }
}
