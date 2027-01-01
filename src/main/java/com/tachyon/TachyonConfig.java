package com.tachyon;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tachyon 2.3.2 配置。
 * 不再探测/依赖 Sodium、Lithium、Iris —— 所有优化均为本模组自己的实现，
 * 每个开关都可单独控制。
 */
public final class TachyonConfig {
    // ===== 客户端 =====
    public static boolean particleCulling = true;          // 粒子按距离裁剪
    public static double particleMaxDistance = 40.0;       // 粒子最大可见距离(格)

    public static boolean weatherParticleThinning = true;  // 雨/雪粒子降密度
    public static double weatherDensityMultiplier = 0.65;

    public static boolean entityRenderCulling = true;      // 超出距离的实体不渲染
    public static double entityRenderMaxDistance = 64.0;   // 实体渲染裁剪距离(格)

    public static boolean blockEntityRenderCulling = true; // 超出距离的方块实体(箱子/告示牌等)不渲染
    public static double blockEntityRenderMaxDistance = 64.0; // 方块实体渲染裁剪距离(格)

    // ===== 客户端：实验性 =====
    public static boolean leavesFaceCulling = true;        // 相邻同种树叶之间的内侧面剔除

    // ===== 客户端：节流 =====
    public static boolean particleCap = true;              // 每刻粒子上限
    public static int particleMaxPerTick = 512;            // 每刻最多放行的粒子数

    public static boolean soundThrottling = true;          // 音效节流
    public static int soundMaxPerTick = 32;                // 每刻最多播放的音效数
    public static boolean soundDistanceCulling = true;     // 超出距离的定位音效不播放
    public static double soundMaxDistance = 48.0;          // 定位音效最大播放距离(格)

    // ===== 服务端：合并 =====
    public static boolean xpMerge = true;                  // 经验球合并
    public static boolean itemMerge = true;                // 同物品/同组件的掉落物合并
    public static double itemMergeRadius = 1.0;            // 掉落物合并半径(格)
    public static int mergeCheckInterval = 20;             // 每隔 N 刻发起一轮合并扫描

    // ===== 服务端：合并的线程策略 =====
    public static boolean asyncMerge = true;               // 邻近配对放到工作线程计算
    public static int workerThreads = 2;                   // 工作线程数(上限 8)

    // ===== 服务端：跳刻 =====
    public static boolean itemTickThrottling = true;       // 远处静止掉落物跳刻
    public static double itemTickMaxDistance = 48.0;       // 超过该距离才跳刻(格)
    public static int itemTickSkipDivisor = 2;             // 每 N 刻只跑 1 次 tick

    public static boolean entityAiCulling = true;          // 远处生物 AI 跳刻
    public static double entityAiMaxDistance = 48.0;
    public static int entityAiSkipDivisor = 2;             // 超距离后每 N 刻跑 1 次 AI

    public static boolean entityTickHibernation = true;    // 远处生物完全休眠(整个 tick 跳过)
    public static double entityHibernateDistance = 128.0;  // 超过该距离才休眠(格)

    // ===== 服务端：区块 =====
    public static boolean alwaysLoadChunks = true;         // 始终加载玩家周围区块(强制加载)
    public static int alwaysLoadRadius = 2;                // 半径(区块)，0 = 只强制玩家所在区块

    public static boolean debugLog = false;

    private static final Path CONFIG_PATH = Path.of("config", "tachyon.properties");

    private TachyonConfig() {}

    /** 初始化：读取配置文件（不存在则写入默认）。 */
    public static void loadOrCreate() {
        readIfExists();
        if (!Files.exists(CONFIG_PATH)) {
            save();
        }
    }

    /** 重载配置（供 /tachyon reload 使用）。 */
    public static void reload() {
        readIfExists();
    }

    /** 一行人话总结当前生效的开关，供启动日志与 /tachyon status 使用。 */
    public static String describe() {
        return "粒子裁剪=%s(%.0f格) 天气降密=%s(%.2f) 实体渲染裁剪=%s(%.0f格) 方块实体渲染裁剪=%s(%.0f格) 树叶内面剔除=%s 经验球合并=%s 掉落物合并=%s(%.1f格) 合并间隔=%d刻(%s, %d线程) 掉落物跳刻=%s(%.0f格/1:%d) 生物AI跳刻=%s(%.0f格/1:%d) 粒子上限=%s(%d/刻) 音效节流=%s(%d/刻,距离%s@%.0f格) 生物休眠=%s(%.0f格) 始终加载=%s(半径%d区块)"
                .formatted(
                        onOff(particleCulling), particleMaxDistance,
                        onOff(weatherParticleThinning), weatherDensityMultiplier,
                        onOff(entityRenderCulling), entityRenderMaxDistance,
                        onOff(blockEntityRenderCulling), blockEntityRenderMaxDistance,
                        onOff(leavesFaceCulling),
                        onOff(xpMerge),
                        onOff(itemMerge), itemMergeRadius,
                        mergeCheckInterval,
                        asyncMerge ? "异步" : "同步", asyncMerge ? workerThreads : 1,
                        onOff(itemTickThrottling), itemTickMaxDistance, Math.max(1, itemTickSkipDivisor),
                        onOff(entityAiCulling), entityAiMaxDistance, Math.max(1, entityAiSkipDivisor),
                        onOff(particleCap), particleMaxPerTick,
                        onOff(soundThrottling), soundMaxPerTick,
                        onOff(soundDistanceCulling), soundMaxDistance,
                        onOff(entityTickHibernation), entityHibernateDistance,
                        onOff(alwaysLoadChunks), Math.max(0, alwaysLoadRadius));
    }

    private static String onOff(boolean b) {
        return b ? "ON" : "OFF";
    }

    /** 恢复默认值（读档前先重置，保证删除的配置行回到默认）。 */
    private static void resetDefaults() {
        particleCulling = true;
        particleMaxDistance = 40.0;
        weatherParticleThinning = true;
        weatherDensityMultiplier = 0.65;
        entityRenderCulling = true;
        entityRenderMaxDistance = 64.0;
        blockEntityRenderCulling = true;
        blockEntityRenderMaxDistance = 64.0;
        leavesFaceCulling = true;
        particleCap = true;
        particleMaxPerTick = 512;
        soundThrottling = true;
        soundMaxPerTick = 32;
        soundDistanceCulling = true;
        soundMaxDistance = 48.0;
        xpMerge = true;
        itemMerge = true;
        itemMergeRadius = 1.0;
        mergeCheckInterval = 20;
        asyncMerge = true;
        workerThreads = 2;
        itemTickThrottling = true;
        itemTickMaxDistance = 48.0;
        itemTickSkipDivisor = 2;
        entityAiCulling = true;
        entityAiMaxDistance = 48.0;
        entityAiSkipDivisor = 2;
        entityTickHibernation = true;
        entityHibernateDistance = 128.0;
        alwaysLoadChunks = true;
        alwaysLoadRadius = 2;
        debugLog = false;
    }

    private static void readIfExists() {
        resetDefaults();
        if (!Files.exists(CONFIG_PATH)) return;
        try {
            for (String raw : Files.readAllLines(CONFIG_PATH, StandardCharsets.UTF_8)) {
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                apply(line.substring(0, eq).strip(), line.substring(eq + 1).strip());
            }
        } catch (IOException e) {
            Tachyon.LOGGER.warn("[Tachyon] 读取配置失败，使用默认值", e);
        }
    }

    private static void apply(String k, String v) {
        try {
            switch (k) {
                case "particleCulling" -> particleCulling = Boolean.parseBoolean(v);
                case "particleMaxDistance" -> particleMaxDistance = Double.parseDouble(v);
                case "weatherParticleThinning" -> weatherParticleThinning = Boolean.parseBoolean(v);
                case "weatherDensityMultiplier" -> weatherDensityMultiplier = Double.parseDouble(v);
                case "entityRenderCulling" -> entityRenderCulling = Boolean.parseBoolean(v);
                case "entityRenderMaxDistance" -> entityRenderMaxDistance = Double.parseDouble(v);
                case "blockEntityRenderCulling" -> blockEntityRenderCulling = Boolean.parseBoolean(v);
                case "blockEntityRenderMaxDistance" -> blockEntityRenderMaxDistance = Double.parseDouble(v);
                case "leavesFaceCulling" -> leavesFaceCulling = Boolean.parseBoolean(v);
                case "particleCap" -> particleCap = Boolean.parseBoolean(v);
                case "particleMaxPerTick" -> particleMaxPerTick = Math.max(0, Integer.parseInt(v));
                case "soundThrottling" -> soundThrottling = Boolean.parseBoolean(v);
                case "soundMaxPerTick" -> soundMaxPerTick = Math.max(0, Integer.parseInt(v));
                case "soundDistanceCulling" -> soundDistanceCulling = Boolean.parseBoolean(v);
                case "soundMaxDistance" -> soundMaxDistance = Double.parseDouble(v);
                case "xpMerge" -> xpMerge = Boolean.parseBoolean(v);
                case "itemMerge" -> itemMerge = Boolean.parseBoolean(v);
                case "itemMergeRadius" -> itemMergeRadius = Double.parseDouble(v);
                case "mergeCheckInterval" -> mergeCheckInterval = Math.max(1, Integer.parseInt(v));
                case "asyncMerge" -> asyncMerge = Boolean.parseBoolean(v);
                case "workerThreads" -> workerThreads = Math.max(1, Math.min(8, Integer.parseInt(v)));
                case "itemTickThrottling" -> itemTickThrottling = Boolean.parseBoolean(v);
                case "itemTickMaxDistance" -> itemTickMaxDistance = Double.parseDouble(v);
                case "itemTickSkipDivisor" -> itemTickSkipDivisor = Math.max(1, Integer.parseInt(v));
                case "entityAiCulling" -> entityAiCulling = Boolean.parseBoolean(v);
                case "entityAiMaxDistance" -> entityAiMaxDistance = Double.parseDouble(v);
                case "entityAiSkipDivisor" -> entityAiSkipDivisor = Math.max(1, Integer.parseInt(v));
                case "entityTickHibernation" -> entityTickHibernation = Boolean.parseBoolean(v);
                case "entityHibernateDistance" -> entityHibernateDistance = Double.parseDouble(v);
                case "alwaysLoadChunks" -> alwaysLoadChunks = Boolean.parseBoolean(v);
                case "alwaysLoadRadius" -> alwaysLoadRadius = Math.max(0, Math.min(16, Integer.parseInt(v)));
                case "debugLog" -> debugLog = Boolean.parseBoolean(v);
                default -> {}
            }
        } catch (NumberFormatException ignored) {}
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            String content = """
                    # Tachyon 2.3.2 配置文件
                    # 所有优化均为本模组独立实现，不依赖 Sodium / Lithium / Iris

                    # ===== 客户端 =====
                    # 粒子按距离裁剪: 超过 particleMaxDistance 格的粒子不再生成
                    particleCulling=%b
                    particleMaxDistance=%.1f

                    # 雨雪粒子降密: 按倍率随机丢弃
                    weatherParticleThinning=%b
                    weatherDensityMultiplier=%.2f

                    # 实体渲染距离裁剪: 超过距离的实体不渲染 (玩家/镜头目标永不裁剪)
                    entityRenderCulling=%b
                    entityRenderMaxDistance=%.1f

                    # 方块实体渲染距离裁剪: 箱子/告示牌/刷怪笼等超出距离不渲染 (信标光柱不裁)
                    blockEntityRenderCulling=%b
                    blockEntityRenderMaxDistance=%.1f

                    # [实验性] 树叶内面剔除: 相邻同种树叶之间的贴合面不再渲染 (fast leaves 思路)
                    # 动态树叶类模组可能与之冲突, 出现树叶破洞时设为 false
                    leavesFaceCulling=%b

                    # 全局粒子上限: 每刻最多放行 N 个粒子, 超出直接丢弃 (0 表示不限)
                    particleCap=%b
                    particleMaxPerTick=%d

                    # 音效节流: 每刻最多播放 N 个音效; 定位音效超出距离不播放 (0 表示不限)
                    soundThrottling=%b
                    soundMaxPerTick=%d
                    soundDistanceCulling=%b
                    soundMaxDistance=%.1f

                    # ===== 服务端: 合并 =====
                    # 经验球合并 / 同物品同组件掉落物合并
                    xpMerge=%b
                    itemMerge=%b
                    itemMergeRadius=%.1f
                    mergeCheckInterval=%d

                    # 合并的线程策略: asyncMerge=true 时邻近配对在 workerThreads 个工作线程里算,
                    # 主线程只做快照与最终应用; 设为 false 则全部在主线程同步执行
                    asyncMerge=%b
                    workerThreads=%d

                    # ===== 服务端: 跳刻 =====
                    # 远处静止掉落物跳刻 (移动中的掉落物不受影响)
                    itemTickThrottling=%b
                    itemTickMaxDistance=%.1f
                    itemTickSkipDivisor=%d

                    # 远处生物 AI 跳刻: 每 N 刻跑 1 次 AI
                    entityAiCulling=%b
                    entityAiMaxDistance=%.1f
                    entityAiSkipDivisor=%d

                    # 远处生物完全休眠: 超出距离的生物整个 tick 跳过 (冻结)
                    # 注意: 刷怪塔/农场需在距离内才生效
                    entityTickHibernation=%b
                    entityHibernateDistance=%.1f

                    # 始终加载区块: 玩家周围 alwaysLoadRadius 个区块强制加载并保持实体 tick
                    # 用于让模拟距离之外的农场/刷怪塔继续工作; 半径越大服务器越吃紧 (建议 2-6)
                    alwaysLoadChunks=%b
                    alwaysLoadRadius=%d

                    debugLog=%b
                    """.formatted(
                    particleCulling, particleMaxDistance,
                    weatherParticleThinning, weatherDensityMultiplier,
                    entityRenderCulling, entityRenderMaxDistance,
                    blockEntityRenderCulling, blockEntityRenderMaxDistance,
                    leavesFaceCulling,
                    particleCap, particleMaxPerTick,
                    soundThrottling, soundMaxPerTick, soundDistanceCulling, soundMaxDistance,
                    xpMerge,
                    itemMerge, itemMergeRadius, mergeCheckInterval,
                    asyncMerge, workerThreads,
                    itemTickThrottling, itemTickMaxDistance, itemTickSkipDivisor,
                    entityAiCulling, entityAiMaxDistance, entityAiSkipDivisor,
                    entityTickHibernation, entityHibernateDistance,
                    alwaysLoadChunks, Math.max(0, alwaysLoadRadius),
                    debugLog);
            Files.writeString(CONFIG_PATH, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Tachyon.LOGGER.warn("[Tachyon] 写入配置失败", e);
        }
    }
}
