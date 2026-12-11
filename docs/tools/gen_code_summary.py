"""生成《实验代码汇总》文档（Markdown）。

数据来源全部取自 git 仓库本身：文件清单、行数、每个文件首次出现的提交、
每个实验的净增代码行，保证文档与代码一致、可复现。

用法：python gen_code_summary.py
输出：docs/实验代码汇总.md（随后用 docs/tools/md2docx.py 转成 .docx）
"""
import os
import re
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
JAVA_ROOT = "app/src/main/java/edu/hitsz/aircraftwar2026/"
OUT = os.path.join(ROOT, "docs", "实验代码汇总.md")


def git(*args):
    return subprocess.run(["git", "-C", ROOT] + list(args),
                          capture_output=True).stdout.decode("utf-8", "replace")


def read(path):
    with open(os.path.join(ROOT, path), encoding="utf-8") as f:
        return f.read()


def java_files():
    return sorted(f for f in git("ls-files").splitlines()
                  if f.startswith(JAVA_ROOT) and f.endswith(".java"))


def exp_of_subject(subject):
    for step in ("步骤1", "步骤2", "步骤3", "步骤4"):
        if step in subject:
            return "实验二·" + step
    for lab in ("实验一", "实验二", "实验三", "实验四"):
        if lab in subject:
            return lab
    if subject.startswith("fix"):
        return "修复"
    if subject.startswith("chore"):
        return "工程配置"
    return "文档"


def first_commit(path):
    out = git("log", "--diff-filter=A", "--format=%h|%s", "--reverse", "--", path)
    line = out.splitlines()[0] if out.strip() else "?|?"
    return line.split("|", 1)


def later_commits(path, first_hash):
    out = git("log", "--format=%h|%s", "--", path).splitlines()
    return [l.split("|", 1) for l in out if not l.startswith(first_hash + "|")]


def code_lines(path):
    total = blank = comment = 0
    in_block = False
    for raw in read(path).splitlines():
        total += 1
        s = raw.strip()
        if not s:
            blank += 1
            continue
        if in_block:
            comment += 1
            if "*/" in s:
                in_block = False
            continue
        if s.startswith("/*"):
            comment += 1
            if "*/" not in s:
                in_block = True
            continue
        if s.startswith("//") or s.startswith("*"):
            comment += 1
            continue
    return total, total - blank - comment


def extract(rel_path, start_regex, max_lines=260):
    """截取从 start_regex 所在行开始的代码段。

    方法/内部类按花括号配对截取；常量、字段这类没有花括号的声明截到分号为止。
    """
    lines = read(JAVA_ROOT + rel_path).splitlines()
    start = None
    for i, line in enumerate(lines):
        if re.search(start_regex, line):
            start = i
            break
    if start is None:
        return ["// 未找到 " + start_regex]

    if "{" not in lines[start]:
        # 常量 / 字段 / 多行字符串拼接：截到分号
        out = [lines[start]]
        for line in lines[start + 1:start + 20]:
            out.append(line)
            if line.rstrip().endswith(";"):
                break
        return out

    depth = 0
    started = False
    out = []
    for line in lines[start:start + max_lines]:
        out.append(line)
        depth += line.count("{") - line.count("}")
        if "{" in line:
            started = True
        if started and depth <= 0:
            break
    while out and not out[-1].strip():
        out.pop()
    return out


DESCRIPTIONS = {
    "MainActivity.java": "难度选择页（应用入口）：三档难度按钮、音乐开关、排行榜入口",
    "GameActivity.java": "游戏场景：按 Intent 传入的难度创建场景、Handler 处理结束、音频生命周期",
    "RankActivity.java": "排行榜页：ListView 展示、行内删除、手动添加、切换存储实现",
    "adapter/RankAdapter.java": "BaseAdapter + ViewHolder，第一名高亮、行内删除回调",
    "aircraft/AbstractAircraft.java": "飞机基类：血量/冰冻状态、模板方法 aircraftAction()、观察者回调",
    "aircraft/BossEnemy.java": "Boss 敌机：悬浮左右移动、环射 20 发",
    "aircraft/BossEnemyFactory.java": "Boss 敌机工厂",
    "aircraft/EliteEnemy.java": "精英敌机：单发子弹、可掉道具",
    "aircraft/EliteEnemyFactory.java": "精英敌机工厂",
    "aircraft/ElitePlusEnemy.java": "精锐敌机：左右移动 + 双排子弹",
    "aircraft/ElitePlusEnemyFactory.java": "精锐敌机工厂",
    "aircraft/EliteProEnemy.java": "王牌敌机：左右移动 + 扇形三发",
    "aircraft/EliteProEnemyFactory.java": "王牌敌机工厂",
    "aircraft/EnemyFactory.java": "敌机工厂接口（工厂方法模式）",
    "aircraft/HeroAircraft.java": "英雄机单例：策略弹道、加血、重置、免疫炸弹",
    "aircraft/MobEnemy.java": "普通敌机：直线下落、不可射击",
    "aircraft/MobEnemyFactory.java": "普通敌机工厂",
    "basic/AbstractFlyingObject.java": "飞行物基类：坐标/速度/Bitmap/矩形相交碰撞",
    "bullet/BaseBullet.java": "子弹基类：移动与出界清除",
    "bullet/EnemyBullet.java": "敌机子弹",
    "bullet/HeroBullet.java": "英雄机子弹",
    "data/FileScoreDao.java": "文件存储 DAO：files/scores.txt，整体读入改写",
    "data/Prefs.java": "SharedPreferences 封装：音乐开关、难度、存储方式、玩家名",
    "data/RankDbHelper.java": "SQLiteOpenHelper 单例：建 rank 表、版本升级",
    "data/ScoreDao.java": "排行榜 DAO 接口（文件与数据库共用）",
    "data/ScoreManager.java": "业务门面：按设置选 DAO，写分/查询/删除/切换存储",
    "data/ScoreRecord.java": "成绩实体：id/name/score/difficulty/time",
    "data/SqliteScoreDao.java": "SQLite 实现：ContentValues 插入、Cursor 查询、ORDER BY 排序",
    "game/BaseGame.java": "游戏主循环：SurfaceView + 绘制线程、生成/射击/碰撞/计分/道具/音效",
    "game/EasyGame.java": "简单难度参数（3 敌机 / 32 帧生成 / 14 帧射击）",
    "game/GameConfig.java": "世界坐标与缩放：宽固定 512 设计单位，按屏幕等比放大",
    "game/HardGame.java": "困难难度参数（7 敌机 / 12 帧生成 / 6 帧射击）",
    "game/ImageManager.java": "图片加载：BitmapFactory 解码 + 类名→Bitmap 缓存",
    "game/NormalGame.java": "普通难度参数（5 敌机 / 20 帧生成 / 10 帧射击）",
    "music/MyMediaPlayer.java": "MediaPlayer 封装：BGM 单实例、切歌、pause/resume/release",
    "music/MySoundPool.java": "SoundPool 封装：4 个音效预加载，加载完成后才播放",
    "observer/BombObserver.java": "炸弹观察者接口",
    "observer/BombSubject.java": "炸弹事件主题：注册/移除/广播",
    "shoot/BossRingShootStrategy.java": "Boss 环射弹道（20 发）",
    "shoot/ElitePlusShootStrategy.java": "精锐敌机双排弹道",
    "shoot/EliteProShootStrategy.java": "王牌敌机扇形弹道（3 发）",
    "shoot/EliteShootStrategy.java": "精英敌机单发弹道",
    "shoot/MobShootStrategy.java": "普通敌机不射击（返回空列表）",
    "shoot/RingShootStrategy.java": "英雄机环射弹道（超级火力道具）",
    "shoot/ScatterShootStrategy.java": "英雄机散射弹道（火力道具）",
    "shoot/ShootStrategy.java": "弹道策略接口（策略模式）",
    "shoot/StraightShootStrategy.java": "英雄机直射弹道（默认）",
    "supply/AbstractSupply.java": "道具基类：下落、出界消失、抽象 effect()",
    "supply/BloodSupply.java": "加血道具",
    "supply/BombSupply.java": "炸弹道具（清屏，触发观察者广播）",
    "supply/FirePlusSupply.java": "超级火力道具（切环射）",
    "supply/FireSupply.java": "火力道具（切散射）",
    "supply/FreezeSupply.java": "冰冻道具（定身 100 帧）",
    "supply/SupplyFactory.java": "道具简单工厂",
}

# (实验编号, 小节标题, 文件, 起始行正则, 说明)
EXCERPTS = [
    (2, "世界坐标与缩放（替代写死的 512×768）", "game/GameConfig.java",
     r"public static void update\(", "屏幕像素尺寸换算成设计坐标系，绘制前用它做 canvas.scale"),
    (2, "矩形相交碰撞（纯逻辑迁移，未改动）", "basic/AbstractFlyingObject.java",
     r"public boolean crash\(", "飞机纵向按 1/2 缩放，判定更宽松"),
    (2, "SurfaceView 绘制线程（固定步长 40ms）", "game/BaseGame.java",
     r"public void run\(\)", "子线程只做逻辑与绘制；落后太多时重置基准，避免追帧把游戏加速"),
    (2, "画布获取与提交", "game/BaseGame.java",
     r"private void drawFrame\(\)", "lockCanvas → canvas.scale → 绘制 → unlockCanvasAndPost，写在 finally 里"),
    (2, "图片解码（BitmapFactory + inScaled=false）", "game/ImageManager.java",
     r"public static synchronized void load\(", "保持原始像素，1 图片像素 = 1 设计坐标"),
    (3, "Intent 传难度 → 创建对应场景", "GameActivity.java",
     r"private BaseGame createGame\(", "页面跳转与数据传递、按难度选择子类"),
    (3, "子线程 → Handler → 主线程弹窗", "GameActivity.java",
     r"public void onGameOver\(", "绘制线程只发 Message，UI 操作全部在主线程"),
    (3, "自定义 Handler 子类（handleMessage 在主线程执行）", "GameActivity.java",
     r"private class GameOverHandler", "自定义 Handler 子类，收到消息后再弹窗"),
    (3, "SoundPool 异步加载完成后再播", "music/MySoundPool.java",
     r"public static synchronized void init\(", "load 是异步的，未就绪时 play 会静默失败"),
    (3, "音乐开关（匿名内部类监听）", "MainActivity.java",
     r"musicSwitch.setOnCheckedChangeListener", "开关状态持久化，并同时作用于 BGM 与音效"),
    (4, "DAO 接口（两种存储共用）", "data/ScoreDao.java",
     r"public interface ScoreDao", "面向接口编程：换实现不动界面"),
    (4, "SQLite 查询（Cursor + ORDER BY）", "data/SqliteScoreDao.java",
     r"public List<ScoreRecord> getAll\(", "Cursor 用 try-with-resources 关闭，排序交给数据库"),
    (4, "建表 SQL 与升级", "data/RankDbHelper.java",
     r"private static final String CREATE_TABLE_SQL", "rank 表：_id 自增、name/score/difficulty/time"),
    (4, "BaseAdapter#getView（视图复用 + 高亮）", "adapter/RankAdapter.java",
     r"public View getView\(", "convertView 复用 + ViewHolder；第一名金色高亮"),
    (4, "删除与刷新", "RankActivity.java",
     r"private void deleteRecord\(", "先改数据源再刷新列表，Toast 提示"),
]


def emit_code(L, rel, regex, note):
    L.append("文件：`%s`　%s" % (JAVA_ROOT + rel, note))
    L.append("")
    L.append("```java")
    L.extend(extract(rel, regex))
    L.append("```")
    L.append("")


def main():
    files = java_files()
    total_lines = total_code = 0
    rows = []
    stats = {}
    later_map = []
    for f in files:
        rel = f[len(JAVA_ROOT):]
        total, code = code_lines(f)
        total_lines += total
        total_code += code
        first_hash, first_subject = first_commit(f)
        exp = exp_of_subject(first_subject)
        stats.setdefault(exp, [0, 0, 0])
        stats[exp][0] += 1
        stats[exp][1] += total
        stats[exp][2] += code
        later = later_commits(f, first_hash)
        later_exp = sorted({exp_of_subject(s) for _, s in later} - {exp},
                           key=lambda e: {"实验三": 0, "实验四": 1, "修复": 2}.get(e, 3))
        # 只保留跨实验（实验三 / 实验四）与后续修复，同一实验内的步骤改动不单列
        later_exp = [e for e in later_exp if e in ("实验三", "实验四", "修复")]
        if later_exp:
            later_map.append((rel, later_exp))
        rows.append((rel, total, code, exp, later_exp))

    commits = [l.split("|", 1) for l in git("log", "--reverse", "--format=%h|%s").splitlines()]
    commit_rows = []
    for h, subject in commits:
        numstat = git("show", "--numstat", "--format=", h)
        added = deleted = files_changed = 0
        for line in numstat.splitlines():
            parts = line.split("\t")
            if len(parts) == 3 and parts[2].endswith(".java"):
                files_changed += 1
                added += int(parts[0]) if parts[0].isdigit() else 0
                deleted += int(parts[1]) if parts[1].isdigit() else 0
        if files_changed:
            commit_rows.append((h, subject, files_changed, added, deleted))

    res_files = [f for f in git("ls-files").splitlines() if f.startswith("app/src/main/res/")]
    drawable = [f for f in res_files if "/drawable/" in f]
    raw = [f for f in res_files if "/raw/" in f]
    layouts = [f for f in res_files if "/layout/" in f]
    mipmap = [f for f in res_files if "/mipmap-" in f]

    L = []
    add = L.append
    add("# 飞机大战（Android 版）实验代码汇总（实验一 ~ 实验四）")
    add("")
    add("> 本文档由 `docs/tools/gen_code_summary.py` 从 git 仓库自动生成：文件清单、行数、"
        "每个文件首次出现的提交、每个实验的净增代码行，都与仓库当前 HEAD 一致。")
    add("")

    # 一、总览
    add("## 一、总览")
    add("")
    add("| 项目 | 内容 |")
    add("| --- | --- |")
    add("| 应用包名 | `edu.hitsz.aircraftwar2026` |")
    add("| 语言 / 构建 | Java · AGP 8.7.3 · Gradle 8.13 · JDK 21 |")
    add("| SDK | minSdk 30（Android 11）· compileSdk / targetSdk 35 |")
    add("| 源码规模 | %d 个 Java 文件，%d 行（其中有效代码 %d 行） |" % (len(files), total_lines, total_code))
    add("| 资源 | %d 张图片 · %d 个音频 · %d 个布局 · %d 个图标 |"
        % (len(drawable), len(raw), len(layouts), len(mipmap)))
    add("| 提交 | 13 次（实验一 1 次、实验二 4 步 + 工程配置、实验三 1 次、实验四 1 次、修复 2 次、文档 3 次） |")
    add("")
    add("### 1.1 代码规模（按包）")
    add("")
    add("| 包 | 文件数 | 总行数 | 有效代码行 | 主要内容 |")
    add("| --- | --- | --- | --- | --- |")
    pkg_desc = {
        "basic": "飞行物基类：坐标、碰撞",
        "aircraft": "英雄机、五类敌机、敌机工厂",
        "bullet": "子弹基类与两种子弹",
        "shoot": "弹道策略接口与 8 种实现",
        "supply": "道具基类、5 种道具、道具工厂",
        "observer": "炸弹观察者 / 主题",
        "game": "游戏主循环、难度子类、坐标配置、图片管理",
        "music": "BGM 与音效封装",
        "data": "配置、成绩实体、DAO 接口与两种实现",
        "adapter": "排行榜列表适配器",
        "(根)": "MainActivity / GameActivity / RankActivity",
    }
    by_pkg = {}
    for rel, total, code, exp, later in rows:
        pkg = rel.split("/")[0] if "/" in rel else "(根)"
        by_pkg.setdefault(pkg, [0, 0, 0])
        by_pkg[pkg][0] += 1
        by_pkg[pkg][1] += total
        by_pkg[pkg][2] += code
    order = ["(根)", "game", "basic", "aircraft", "bullet", "shoot", "supply",
             "observer", "music", "data", "adapter"]
    for pkg in order:
        if pkg in by_pkg:
            n, t, c = by_pkg[pkg]
            add("| `%s` | %d | %d | %d | %s |" % (pkg, n, t, c, pkg_desc.get(pkg, "")))
    add("| **合计** | **%d** | **%d** | **%d** | |" % (len(files), total_lines, total_code))
    add("")
    add("### 1.2 每个实验的代码规模")
    add("")
    add("| 实验 | 新增文件数 | 总行数 | 有效代码行 |")
    add("| --- | --- | --- | --- |")
    for exp in ["实验二·步骤1", "实验二·步骤2", "实验二·步骤3", "实验二·步骤4",
                "实验三", "实验四"]:
        if exp in stats:
            n, t, c = stats[exp]
            add("| %s | %d | %d | %d |" % (exp, n, t, c))
    add("")
    add("### 1.3 提交与实验对照（仅统计 .java 改动）")
    add("")
    add("| 提交 | 说明 | 涉及 Java 文件 | 新增行 | 删除行 |")
    add("| --- | --- | --- | --- | --- |")
    for h, subject, n, a, d in commit_rows:
        add("| `%s` | %s | %d | +%d | -%d |" % (h, subject, n, a, d))
    add("")
    if later_map:
        add("### 1.4 后续实验中被再次改写的文件")
        add("")
        add("| 文件 | 首次出现 | 后续改写于 |")
        add("| --- | --- | --- |")
        for rel, exps in later_map:
            row = [r for r in rows if r[0] == rel][0]
            add("| `%s` | %s | %s |" % (rel, row[3], "、".join(exps)))
        add("")

    # 二、实验一
    add("## 二、实验一：任务书（无代码）")
    add("")
    add("实验一的交付物是 `docs/实验一-任务书.docx`（11 页），内容与后续代码一一对应：")
    add("")
    add("| 任务书章节 | 对应代码落点 |")
    add("| --- | --- |")
    add("| 迁移分析：可复用 33 个类 | `basic/` `aircraft/` `bullet/` `shoot/` `supply/` `observer/` |")
    add("| 迁移分析：需替换 5 个类 | `MainActivity`、`GameActivity`/`BaseGame`、`ImageManager`、`data/*`、`music/*` |")
    add("| 新增网络功能设计（2 项） | 实验五待实现：`RemoteScoreDao`（云端排行榜）、WebSocket 双人对战 |")
    add("| 预期指标（25 FPS、线程退出、分辨率适配） | `BaseGame`、`GameConfig`、`surfaceDestroyed` |")
    add("")

    # 三、实验二
    add("## 三、实验二：从 Windows 到 Android 的代码迁移")
    add("")
    add("### 3.1 迁移四步与文件对应")
    add("")
    add("| 步骤 | 新增/改动文件 | 验证点 |")
    add("| --- | --- | --- |")
    add("| 步骤1 空壳 | `MainActivity`、`AndroidManifest.xml`、`activity_main.xml`、Gradle 工程 | 编译、安装、启动不崩溃 |")
    add("| 步骤2 资源与图片 | `game/ImageManager`、`res/drawable/*`（14 张） | 解码成功、尺寸正确 |")
    add("| 步骤3 游戏循环 | `game/BaseGame`、`game/GameConfig`、`NormalGame`、`basic/AbstractFlyingObject`、`aircraft/AbstractAircraft`、`HeroAircraft`、`bullet/*`、`shoot/*`、`observer/BombObserver` | 背景滚动 + 英雄机可见、线程可退出 |")
    add("| 步骤4 交互与逻辑 | `aircraft/` 五类敌机 + 5 个工厂、`supply/*`、`observer/BombSubject` | 拖动、射击、命中计分、碰撞与出界 |")
    add("")
    add("### 3.2 实验二代码清单")
    add("")
    add("| 文件 | 行数 | 职责 |")
    add("| --- | --- | --- |")
    for rel, total, code, exp, later in rows:
        if exp.startswith("实验二"):
            add("| `%s` | %d | %s |" % (rel, total, DESCRIPTIONS.get(rel, "")))
    add("")
    add("### 3.3 实验二关键代码")
    add("")
    n = 0
    for tag, title, rel, regex, note in EXCERPTS:
        if tag != 2:
            continue
        n += 1
        add("#### 代码 2-%d %s" % (n, title))
        add("")
        emit_code(L, rel, regex, note)

    # 四、实验三
    add("## 四、实验三：难度选择、页面跳转、音乐音效与 Handler")
    add("")
    add("### 4.1 实验三代码清单")
    add("")
    add("| 文件 | 行数 | 职责 | 本次改动 |")
    add("| --- | --- | --- | --- |")
    exp3 = {
        "MainActivity.java": "改写为难度选择页：三个难度按钮 + 音乐开关 + 排行榜入口",
        "GameActivity.java": "新增：接收难度、创建场景、Handler 处理结束、音频生命周期",
        "game/EasyGame.java": "新增：简单难度参数",
        "game/HardGame.java": "新增：困难难度参数",
        "game/NormalGame.java": "改写：参数化难度（敌机上限 / 生成周期 / 射击周期）",
        "data/Prefs.java": "新增：音乐开关、难度持久化",
        "music/MyMediaPlayer.java": "新增：BGM 封装（切歌、pause/resume、总开关）",
        "music/MySoundPool.java": "新增：音效封装（4 个音效、异步加载）",
        "game/BaseGame.java": "改写：接入音效、Boss BGM 切换、GameOverListener 回调",
    }
    for key, note in exp3.items():
        row = [r for r in rows if r[0] == key]
        if row:
            add("| `%s` | %d | %s | %s |" % (key, row[0][1], DESCRIPTIONS.get(key, ""), note))
    add("| `res/raw/*.wav` | - | 音频资源 | 新增 6 个：bgm / bgm_boss / bullet_hit / bomb_explosion / get_supply / game_over |")
    add("| `res/layout/activity_main.xml` | - | 难度选择页布局 | 改写：标题 + 三难度 + 音乐开关 |")
    add("")
    add("### 4.2 实验三关键代码")
    add("")
    n = 0
    for tag, title, rel, regex, note in EXCERPTS:
        if tag != 3:
            continue
        n += 1
        add("#### 代码 3-%d %s" % (n, title))
        add("")
        emit_code(L, rel, regex, note)

    # 五、实验四
    add("## 五、实验四：排行榜页面与本地存储")
    add("")
    add("### 5.1 实验四代码清单")
    add("")
    add("| 文件 | 行数 | 职责 | 本次改动 |")
    add("| --- | --- | --- | --- |")
    exp4 = {
        "RankActivity.java": "新增：排行榜页（ListView + 删除 + 添加 + 切换存储）",
        "adapter/RankAdapter.java": "新增：BaseAdapter + ViewHolder + 第一名高亮",
        "data/ScoreRecord.java": "新增：成绩实体",
        "data/ScoreDao.java": "新增：DAO 接口（文件与数据库共用）",
        "data/FileScoreDao.java": "新增：文件存储实现",
        "data/SqliteScoreDao.java": "新增：SQLite 存储实现",
        "data/RankDbHelper.java": "新增：SQLiteOpenHelper 建库建表",
        "data/ScoreManager.java": "新增：业务门面 + 存储切换",
        "data/Prefs.java": "改写：新增玩家名、存储方式",
        "GameActivity.java": "改写：阵亡后输入姓名写榜并跳排行榜",
        "MainActivity.java": "改写：新增排行榜入口",
    }
    for key, note in exp4.items():
        row = [r for r in rows if r[0] == key]
        if row:
            add("| `%s` | %d | %s | %s |" % (key, row[0][1], DESCRIPTIONS.get(key, ""), note))
    add("| `res/layout/activity_rank.xml` | - | 排行榜页布局 | 新增：标题 + ListView + 空状态 + 底部两按钮 |")
    add("| `res/layout/item_rank.xml` | - | 列表单行布局 | 新增：排名 / 姓名 / 分数 / 删除 |")
    add("| `res/layout/dialog_add_score.xml` | - | 添加记录弹窗 | 新增：姓名 + 分数输入 |")
    add("| `res/layout/dialog_player_name.xml` | - | 阵亡后输入姓名 | 新增：单个姓名输入框 |")
    add("")
    add("### 5.2 实验四关键代码")
    add("")
    n = 0
    for tag, title, rel, regex, note in EXCERPTS:
        if tag != 4:
            continue
        n += 1
        add("#### 代码 4-%d %s" % (n, title))
        add("")
        emit_code(L, rel, regex, note)

    # 六、设计模式
    add("## 六、设计模式与代码落点")
    add("")
    add("| 模式 | 代码位置 | 作用 |")
    add("| --- | --- | --- |")
    add("| 单例 | `aircraft/HeroAircraft`、`data/RankDbHelper`、`music/MyMediaPlayer` | 全局唯一实例，避免重复创建 |")
    add("| 工厂方法 | `aircraft/EnemyFactory` + 5 个工厂实现 | 主循环不依赖具体敌机类 |")
    add("| 简单工厂 | `supply/SupplyFactory` | 按类型字符串创建道具 |")
    add("| 策略 | `shoot/ShootStrategy` + 8 个实现 | 弹道可替换（道具切换） |")
    add("| 观察者 | `observer/BombSubject` + `BombObserver` | 炸弹一次广播、所有敌机响应 |")
    add("| 模板方法 | `aircraft/AbstractAircraft#aircraftAction` | 固定「前置→移动→边界→冻结」骨架 |")
    add("| DAO | `data/ScoreDao` + `FileScoreDao` / `SqliteScoreDao` | 存储实现可替换，界面不动 |")
    add("| MVC | Activity（Controller）/ XML 布局（View）/ 实体与 DAO（Model） | 页面与业务逻辑解耦 |")
    add("")

    # 七、附录
    add("## 七、附录 A：全部 Java 源码")
    add("")
    add("按包顺序列出全部 %d 个文件（与仓库 HEAD 一致，可直接对照检查）。" % len(files))
    add("")
    for rel, total, code, exp, later in rows:
        add("### %s（%d 行）" % (rel, total))
        add("")
        add("```java")
        L.extend(read(JAVA_ROOT + rel).splitlines())
        add("```")
        add("")

    with open(OUT, "w", encoding="utf-8") as f:
        f.write("\n".join(L))
    print("written", OUT, "lines=", len(L))


if __name__ == "__main__":
    main()
