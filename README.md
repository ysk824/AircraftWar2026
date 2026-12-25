# AircraftWar2026

哈尔滨工业大学（深圳）《软件构造实践》课程实验仓库。

把导论课 Windows 版（Swing/AWT）飞机大战迁移到 Android，并在其基础上逐步补齐难度选择、
音效、排行榜、本地存储、网络对战等模块。Android 工程与本仓库同根目录，可直接用
Android Studio 打开。

## 仓库结构

```
AircraftWar2026/
├── server/                     # 独立 Java 服务端、JAR 和启动脚本
├── app/                        # Android 应用模块
│   └── src/main/
│       ├── java/edu/hitsz/aircraftwar2026/
│       │   ├── MainActivity.java        # 难度选择页（入口）
│       │   ├── GameActivity.java        # 游戏场景 + Handler 处理游戏结束
│       │   ├── RankActivity.java        # 排行榜页面（ListView + BaseAdapter）
│       │   ├── game/                    # BaseGame / Easy|Normal|HardGame / GameConfig / ImageManager
│       │   ├── basic/                   # AbstractFlyingObject：坐标、碰撞
│       │   ├── aircraft/                # 英雄机、五类敌机、敌机工厂
│       │   ├── bullet/                  # 子弹
│       │   ├── shoot/                   # 9 种弹道策略
│       │   ├── supply/                  # 5 种道具与道具工厂
│       │   ├── observer/                # 炸弹事件观察者
│       │   ├── music/                   # MyMediaPlayer（BGM）/ MySoundPool（音效）
│       │   ├── adapter/                 # RankAdapter（BaseAdapter + ViewHolder）
│       │   └── data/                    # Prefs / ScoreRecord / ScoreDao / 文件与 SQLite 实现
│       ├── res/drawable/                # 图片资源（全小写命名）
│       ├── res/raw/                     # BGM 与音效（wav）
│       └── AndroidManifest.xml
├── docs/                       # 实验文档（任务书、各实验说明、AI 使用日志、截图）
│   └── tools/md2docx.py        # Markdown → docx 转换脚本
├── build.gradle                # 项目级构建脚本（AGP 8.7.3）
├── app/build.gradle            # 模块级构建脚本（minSdk 30 / compileSdk 35 / Java）
└── settings.gradle
```

## 环境要求

| 项目 | 版本 |
| --- | --- |
| JDK | 17 或 21 |
| Android Studio | Panda（2025 及以后版本均可） |
| Android Gradle Plugin | 8.7.3 |
| Gradle | 8.13（使用仓库内 wrapper） |
| compileSdk / targetSdk | 35 |
| minSdk | 30 |
| 语言 | Java |

## 构建与运行

```bash
# Debug 包
./gradlew assembleDebug          # Windows: gradlew.bat assembleDebug

# 安装到已连接的模拟器/真机
./gradlew installDebug
adb shell am start -n edu.hitsz.aircraftwar2026/.MainActivity
```

产物路径：`app/build/outputs/apk/debug/app-debug.apk`。

## 运行效果（Pixel 5 模拟器，Android 14，1080×2340）

![飞机大战运行截图](docs/screenshots/lab2-emulator.png)

实跑日志（`adb logcat -s BaseGame:D ImageManager:D`）：

```
D/BaseGame: surfaceCreated, view=1080x2340
D/ImageManager: 图片资源加载完成：background=512x768, hero=100x83, mob=75x50, boss=300x200
D/BaseGame: touch down (900,1483) -> hero (426,643)
D/BaseGame: fps=25.0
D/BaseGame: surfaceDestroyed: 停止绘制线程
D/BaseGame: 绘制线程退出
```

即：坐标按 512 宽的设计分辨率等比换算、帧率稳定 25、退出界面后绘制线程确实停止。

## 实验进度

| 实验 | 内容 | 状态 | 交付物 |
| --- | --- | --- | --- |
| 实验一 | 任务书 | 已完成 | `docs/实验一-任务书.docx` |
| 实验二 | 代码迁移：Windows → Android | 已完成 | 本工程（四步迁移，逐步提交） |
| 实验三 | 界面与音效 | 已完成 | `docs/实验三-界面与音效.md` |
| 实验四 | 排行榜与存储 | 已完成 | `docs/实验四-排行榜与存储.md` |
| 实验五 | 双人对战与云榜 | 已完成 | [运行与验证](docs/实验五-联机对战.md) |
| 实验六 | 扩展功能 | 待开始 | — |

## 功能一览（截至实验四）

| 页面 | 功能 |
| --- | --- |
| 难度选择（`MainActivity`） | 简单 / 普通 / 困难三档难度；音乐与音效开关；排行榜入口（都记住上次选择） |
| 游戏场景（`GameActivity` + `BaseGame`） | 手指拖动英雄机、自动开火、五类敌机 + Boss、5 种道具、计分与生命值；BGM 与 4 类音效；阵亡后 Handler 回主线程弹窗 |
| 排行榜（`RankActivity`） | ListView + BaseAdapter，第一名高亮；行内删除；手动添加记录；文件 / SQLite 两种存储可切换 |

| 截图 | 说明 |
| --- | --- |
| `docs/screenshots/lab2-emulator.png` | 实验二：游戏画面（背景滚动、敌机、子弹、HUD） |
| `docs/screenshots/lab3-menu.png` | 实验三：难度选择页（三个难度 + 音乐开关） |
| `docs/screenshots/lab3-game.png` | 实验三：游戏场景 |
| `docs/screenshots/lab3-gameover.png` | 实验三：阵亡弹窗（Handler 回主线程） |
| `docs/screenshots/lab4-rank.png` | 实验四：排行榜（第一名高亮，刚打完的记录高亮） |
| `docs/screenshots/lab4-gameover.png` | 实验四：阵亡后输入姓名写榜 |

## 迁移要点（实验二）

| Windows | Android |
| --- | --- |
| `Main.main()` + `JFrame` | `MainActivity extends Activity` |
| `Game extends JPanel` + `paint(Graphics)` | `BaseGame extends SurfaceView` + 绘制子线程 + `Canvas` |
| `javax.swing.Timer`（40ms） | `Runnable.run()` 循环 + 固定步长 40ms（`nextFrameTime` 累加） |
| `ImageIO.read` + `BufferedImage` | `BitmapFactory.decodeResource` + `Bitmap` |
| `MouseAdapter` 鼠标移动 | `setOnTouchListener` + `MotionEvent` |
| 固定 512×768 窗口 | 按设计宽度 512 等比缩放（`GameConfig`） |

详细盘点见 `docs/实验二-迁移说明.md`，AI 使用记录见 `docs/AI使用日志.md`。

## 提交到 Gitee（课程要求）

仓库已在本地初始化并完成分步提交，推送到 Gitee 只需补一个远程地址：

```bash
git remote add origin https://gitee.com/<你的账号>/AircraftWar2026.git
git push -u origin main
```

`local.properties`、`build/`、`.gradle/` 已被 `.gitignore` 排除，不会把本机 SDK 路径和构建产物推上去。
