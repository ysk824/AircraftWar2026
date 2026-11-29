# AI 使用日志

> 课程要求：每次求助 AI 都记录 *原本想怎么做 / 问了什么 / 采纳了什么 / 自己改了什么*。
> 本表按实验与时间顺序记录，作为“我确实参与了这次修改”的佐证。

## 实验一（任务书）

| 序号 | 场景 | 原本的想法 | 向 AI 提出的问题 | 采纳的内容 | 我自己做的修改 |
| --- | --- | --- | --- | --- | --- |
| 1 | 任务书结构 | 想把课程要求的五部分按课堂 PPT 顺序直接罗列 | “任务书的‘迁移分析’部分怎么写出‘哪些能复用、哪些必须换’的可信依据？” | 建议按“纯逻辑 / 平台相关 / 后续实验”三张表组织，每个结论都给出对应类名 | 我打开 `AircraftWar-base` 逐个类确认职责，删掉了 AI 举的“音效可复用”这类错误例子，补上真实的 40 个类分布 |
| 2 | 网络功能取舍 | 想做“账号 + 商店 + 对战”一大堆 | “只规划 2 项网络功能，选哪两个更贴合飞机大战？” | 建议“云端排行榜 + 双人实时对战”，理由是二者复用现有 DAO 与游戏主循环 | 我自己改成“云端排行榜 + 1v1 对战”，并把商店降级为可选加分项，因为商店需要账号体系，工作量超出六次实验 |

## 实验二（代码迁移）

| 序号 | 场景 | 原本的想法 | 向 AI 提出的问题 | 采纳的内容 | 我自己做的修改 |
| --- | --- | --- | --- | --- | --- |
| 3 | 工程结构 | 直接把 Windows 的 `src/edu/hitsz` 整包粘进 Android 工程 | “把 Java SE 项目搬进 Android 工程，包结构要不要动？” | 建议保留 `basic/aircraft/bullet/shoot/supply/observer` 分包，只改包名前缀 | 我把 `application` 包拆成 `game`（渲染与循环）和入口 `MainActivity`，因为 `GameJPanel`/`Main`/`HeroController` 在 Android 上没有对应物 |
| 4 | 绘制线程 | 用 `Timer` 定时 `invalidate()` 重绘 | “SurfaceView 里 `paint` 被谁调用？不调 `unlockCanvasAndPost` 会怎样？” | 解释了 `lockCanvas` 后必须在 `finally` 中 `unlockCanvasAndPost`，否则黑屏 | 我自己封装成 `drawFrame()` 方法，先 `drawColor(BLACK)` 再画，解决了首帧花屏 |
| 5 | 坐标换算 | 沿用 512×768 写死坐标 | “不同分辨率手机上写死像素会怎样？怎么换算比较稳？” | 建议用“设计坐标系 + `canvas.scale`”，或在 `surfaceChanged` 里取真实宽高做比例换算 | 我最终选“世界坐标固定 512 宽、`SCALE = 屏宽/512`、绘制前 `canvas.scale`」的方案，并把触屏坐标除以 `SCALE` 还原成设计坐标（这版是我自己推的，AI 给的逐项乘系数的写法要改几十处，容易漏） |
| 6 | 资源命名 | 直接放 `elitePlus.png`、`prop_bulletPlus.png` | “为什么 R 文件不生成，报 Cannot resolve symbol R？” | 资源名只能小写字母/数字/下划线，必须以字母开头，改完要 Clean + Rebuild | 我把 4 个驼峰文件名全改成下划线命名，并写了脚本批量重命名 |
| 7 | 位图密度 | 以为 `decodeResource` 拿到的就是原图像素 | “`BitmapFactory.decodeResource` 解码后的宽高和图片原始宽高不一致，为什么？” | 说明 drawable 会按屏幕密度缩放，可用 `inScaled = false` 关闭 | 我在 `ImageManager` 里统一设 `inScaled=false`，这样 1 图片像素 = 1 设计坐标，和 Windows 版假设一致 |
| 8 | 线程退出 | 只把标志位置 false | “退出界面后 Logcat 还在刷绘制日志，怎么确认线程真的停了？” | 建议 `surfaceDestroyed` 中置位后 `join()` 等待线程结束，并给出超时写法 | 我加了 `join(500)` + `InterruptedException` 处理，并用 `adb shell dumpsys` 观察进程线程数确认 |
| 9 | 触屏手感 | 手指点哪飞机就去哪 | “手指会挡住飞机，体验差，怎么处理合适？” | 建议给触摸点加一个纵向偏移 | 我设了 `TOUCH_OFFSET = 60` 设计单位，并把坐标 clamp 到世界边界 |
| 10 | 编译报错 | 报 `java.awt.*` 找不到 | “Android 里为什么 `import java.awt.Graphics` 报找不到包？” | 解释 Android 没有 AWT/Swing/ImageIO，需要换 Canvas/Bitmap | 我按类逐个替换，最后 `grep` 确认工程里不再有 `java.awt`、`javax.imageio`、`javax.swing` 引用 |
| 11 | 启动崩溃（实跑发现） | 认为全屏设置放 `onCreate` 最前面最稳妥 | “Android 14 上 `getWindow().getInsetsController()` 抛 `NullPointerException: DecorView.getWindowInsetsController()` 是什么原因？” | 解释装饰视图在 `setContentView` 之后才创建，之前取 InsetsController 会拿到 null | 我把 `hideSystemUi()` 移到 `setContentView` 之后，并在代码里写注释说明顺序原因；重装后启动正常 |
| 12 | 游戏变速（实跑发现） | 循环里写 `sleep(40 - 本帧耗时)` | “模拟器上敌机下落比设计快一倍，怀疑帧率，怎么定位？” | 指出绘制耗时超过 40ms 时 sleep ≤ 0，线程不睡会连续追帧；建议固定步长累加 | 我改成 `nextFrameTime += 40ms` 并在落后时重置基准，另加每 125 帧打印 `fps` 的日志，实测稳定 25.0 |

## 实验三（界面与音效）

| 序号 | 场景 | 原本的想法 | 向 AI 提出的问题 | 采纳的内容 | 我自己做的修改 |
| --- | --- | --- | --- | --- | --- |
| 13 | 音效没声音 | 以为 `SoundPool.load()` 返回后就能立刻 `play()` | “SoundPool load 完马上 play 没声音，可能是什么原因？” | 说明 `load()` 是异步解码，必须用 `setOnLoadCompleteListener` 等回调后才能播 | 我加了 `LOADED_SAMPLES` 集合 + 播放前判断，并打日志确认 4 个 sampleId 都已就绪 |
| 14 | 切歌异常 | 直接 `stop()` 后换数据源再 `start()` | “MediaPlayer 切换 BGM 抛 IllegalStateException，正确的切换姿势是什么？” | 提示 `stop()` 后必须 `prepare()` 才能 `start()`；对本地资源更省心的是 `release()` 旧实例 + `MediaPlayer.create()` 新实例 | 我把切歌逻辑收进 `MyMediaPlayer.playBgm()`（先释放再创建），并加“同一首正在播就跳过”的判断 |
| 15 | 开关不生效 | 只把开关状态写进 SharedPreferences，UI 变了就行 | “音乐开关关掉后音乐还在响，怎么才能真正停掉？” | 状态要在播放前判断，并在 `setEnabled(false)` 时显式 `pause()` | 我在 `MyMediaPlayer`/`MySoundPool` 里都加了 `enabled` 判断，关闭时立即 `pause()`；实跑日志验证“BGM 暂停 / BGM 开始播放” |
| 16 | 弹窗风险 | 想在绘制线程里直接 `new AlertDialog` | “SurfaceView 的绘制子线程里直接弹 Dialog 会怎样？” | 会抛 `CalledFromWrongThreadException`，必须用 Handler/`runOnUiThread` 切回主线程 | 我改成 `GameOverListener` 回调 + 自定义 `GameOverHandler`，并在回调里先判 `isFinishing()` |

## 实验四（排行榜与存储）

| 序号 | 场景 | 原本的想法 | 向 AI 提出的问题 | 采纳的内容 | 我自己做的修改 |
| --- | --- | --- | --- | --- | --- |
| 17 | 删除删错行 | 在 `getView()` 里用 `position` 去删除数据 | “ListView 行内删除按钮，滚动后删掉的不是点到的那条，为什么？” | 解释 `position` 会被视图复用打乱，应绑定数据对象/主键 | 我把回调改成传 `ScoreRecord`，按 `id` 删除，并写了注释提醒自己 |
| 18 | Cursor 泄漏 | 查询完忘了 `cursor.close()` | “Android 报 Cursor never released 会有什么后果？” | 提示必须关闭 Cursor，建议 try-with-resources | 我把查询改成 try-with-resources，并在 `SqliteScoreDao` 里统一封装 |
| 19 | 存储路径 | 想直接写 `/data/data/<包名>/files/scores.txt` | “为什么不能硬编码 data/data 路径？” | 多用户、系统版本不同会导致前缀不同，应使用 `getFilesDir()` / `SQLiteOpenHelper` 管理路径 | 我改成 `new File(context.getFilesDir(), "scores.txt")`，数据库交给 `RankDbHelper` |
| 20 | 两种存储并存 | 想"切到 SQLite 时把文件里的数据导过去" | “文件与 SQLite 两套实现怎么演示比较清楚？” | 建议两套数据各自独立，切换只改 DAO 实现，便于对比 | 我先实现文件 DAO，再实现 SQLite DAO，界面上加"切换存储"按钮，两份数据互不干扰，文档里列出两边的实际内容 |
| 21 | 返回主菜单后没音乐（实跑发现） | 觉得"离开游戏页就该在 onDestroy 里 release 音频" | “MediaPlayer 在 A 页面 onDestroy 释放，回到 A 的上一页后音乐不响，为什么？” | 解释 Activity 切换顺序是旧 onPause → 新 onResume → 旧 onDestroy，会把新起的 BGM 释放掉 | 我改成音频由入口 MainActivity 在 `isFinishing()` 时统一释放，GameActivity 的 onDestroy 只解绑监听；实跑确认返回菜单后 `dumpsys audio` 里仍有 `state:started` 的 MediaPlayer |

## 遗留问题记录

- 实验二已在 Pixel 5（Android 14，1080×2340）模拟器上实跑验证：编译安装启动正常、触屏坐标换算与边界钳制正确、
  稳定 25 帧/秒、按 Home 后 `surfaceDestroyed` → `绘制线程退出`（Logcat 不再刷帧率日志）；
- 实验三已在同一模拟器验证：三档难度跳转、BGM/音效播放（`dumpsys audio` 可见 `MediaPlayer state:started`）、
  音乐开关、阵亡后 Handler 回主线程弹窗、再来一局；
- 实验四已验证：ListView 排序与第一名高亮、行内删除、手动添加、游戏结束写榜、`force-stop` 后数据仍在、
  SQLite 与文件两种实现可切换（数据库用 Python 查过 `rank` 表内容，文件用 `run-as cat` 查过 `scores.txt`）；
- 音效调用点在代码中以 `TODO(实验三)` 标注的部分已全部接入，工程内不再有未实现的 `TODO`；
- Windows 版“英雄机与敌机相撞”的判定被写在英雄子弹的循环里（只有场上有英雄子弹时才判定），迁移时已改为独立判定，见 `BaseGame#crashCheckAction` 注释。
