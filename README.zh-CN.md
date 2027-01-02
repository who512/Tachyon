# Tachyon（快子）

> **Tachyon**
>
> 一个独立的 Fabric 性能优化模组：所有优化都在本模组内自己实现，不探测、不依赖 Sodium / Lithium / Iris。

支持版本：**Minecraft 1.21.8 / 1.21.9 / 1.21.10 / 1.21.11**（Yarn 映射，Java 21+），以及
**26.1.2 / 26.2 / 26.3 / 26.4.1**（无混淆，Mojang 官方名，Java 25+），Fabric。

---

## 优化内容

| # | 功能 | 侧 | 默认 | 说明 |
|---|---|---|---|---|
| 1 | 粒子距离裁剪 | 客户端 | 开，40 格 | 超过配置距离的粒子不再生成 |
| 2 | 雨雪粒子降密 | 客户端 | 开，0.65 | 雨点/雪花按概率丢弃 |
| 3 | 实体渲染距离裁剪 | 客户端 | 开，64 格 | 超距离实体不渲染；玩家自身、镜头目标、其他玩家、命名生物、载具与乘客、末影龙/凋灵永不裁剪 |
| 4 | 方块实体渲染距离裁剪 | 客户端 | 开，64 格 | 箱子、告示牌、刷怪笼、床、旗帜等超距离不提交渲染；信标光柱例外 |
| 5 | 经验球合并 | 服务端 | 开 | 玩家附近聚集的经验球合并，经验值经 TrackedData 同步 |
| 6 | 掉落物合并 | 服务端 | 开，1.0 格 | 同物品**且**同组件的小堆合并进大堆，最多到最大堆叠数 |
| 7 | 合并工作线程 | 服务端 | 开，2 线程 | 主线程拍快照 → 工作线程算 O(n²) 邻近配对 → 主线程校验并应用 |
| 8 | 静止掉落物跳刻 | 服务端 | 开，48 格 / 1:2 | 已落地静止、且远离玩家的掉落物，每 N 刻才 tick 一次 |
| 9 | 生物 AI 跳刻 | 服务端 | 开，48 格 / 1:2 | 附近无玩家的生物每 N 刻才跑一次 AI |

### 关于「生物和方块看不见的面」

原版已经在做硬件背面剔除、整方块的面剔除，以及同种方块（玻璃/冰）之间的隐藏面剔除。
真正剩下的「看不见的面」有两类：

- 方块侧：非完整形状（楼梯、半砖、栅栏、不同种类的玻璃相接等）之间的内侧面；
- 生物侧：模型内部部件互相遮挡的面。

这两类需要按几何形状做遮挡判断，等于重写区块网格构建器（mesher）和模型剔除通道，属于渲染器级改造，
本模组没有动网格构建器和 GL 管线——这也是它能与其他渲染类模组共存的前提。

## 兼容性

- 所有注入都是 `@Inject(HEAD, cancellable)`：不用 `@Redirect`、不用 `@Overwrite`、不改 GL 状态，
  所以其他同样修改这些方法的模组（Sodium、Iris 或其他优化模组）可以共存。
- 每个功能在 `config/tachyon.properties` 里都有独立开关。
- **Sodium 0.8.0（MC 1.21.11）与 Fabric API 存在缺陷（与 Tachyon 无关）**：该版本声明了
  `fabric-renderer-api-v1:contains_renderer` 却没把 FRAPI 实现打进 jar，导致 Indigo 让位后
  `Renderer.get()` 为空，活塞移动方块渲染时会崩溃。请用 Sodium **0.8.1+（如 0.8.15）**。
- 实体渲染裁剪强制豁免：玩家自己、镜头目标、其他玩家、带自定义名字的生物、载具/乘客、末影龙/凋灵。
- 方块实体渲染裁剪强制豁免信标，保证光柱远距离仍可见。
- [实验性] 树叶内面剔除可能和改变树叶形状的模组（动态树木类）冲突，出现破洞时把
  `leavesFaceCulling` 设为 false 即可关闭。
- 远处生物完全休眠会把超过 `entityHibernateDistance`（默认 128 格）的生物冻结，
  农场/刷怪塔必须在这个范围内，否则关掉 `entityTickHibernation`。
- 始终加载区块复用原版强制加载，服务器正常关闭时会全部释放；异常崩溃可能残留，
  可用 `/forceload remove all` 清理。半径建议 2-6，越大越吃 CPU。
- 若未来版本注入目标改名，`defaultRequire: 0` 会降级为警告而不崩溃。

## 多线程模型

合并是本模组唯一做真正并行计算的地方，切分原则是**工作线程绝不触碰任何 Minecraft 对象**：

1. **主线程**：扫描玩家周围（半径 32 格）的实体，把 id / 坐标 / 物品 id 拷进不可变的
   `record` 快照（`MergePlanner.Group` / `Snap`）。
2. **工作线程池**（线程名 `Tachyon-Merge-Worker`，`workerThreads` 可配置 1–8）：只在纯数值数组上
   做 O(n²) 邻近配对，不访问世界、实体或物品。
3. **主线程**：在之后的 tick 拿到配对计划，按 id 重新取实体，重新校验存活 / 距离 / 物品是否一致，
   校验通过才真正修改或 `discard()`。

同一时刻最多只有一个进行中的任务；上一轮没算完就跳过本轮提交，不会堆积。

### 关于多线程生成地形

真正的并行地形生成（C2ME 那一类）需要重写 Minecraft 的区块状态机和噪声生成器，它们是有状态、
非线程安全的，属于数周级的工程，**本版本没有包含**。本模组的多线程刻意限定在「快照 → 计算 → 应用」
这一安全模型内。

## 命令

| 命令 | 说明 |
|---|---|
| `/tachyon status` | 打印版本与当前开关状态 |
| `/tachyon stats` | 打印合并线程统计（提交轮次 / 应用轮次 / 实际合并 / 是否进行中） |
| `/tachyon reload` | 重载 `config/tachyon.properties` |
| `/tachyon reset` | 恢复出厂默认（`profile=custom` + 全部默认值）并写盘 |
| `/tachyon profile <档位>` | 切换档位：`custom` / `performance` / `balanced` / `quality` |

## 优化档位

在 `config/tachyon.properties` 里设置 `profile=`，或在服务器上运行 `/tachyon profile <档位>`：

| 档位 | 含义 |
|---|---|
| `custom` | 使用配置文件里逐项配置的值（默认） |
| `performance` | 极致优化：裁剪距离收紧到 16-32 格、粒子上限 128/刻、始终加载区块关闭 |
| `balanced` | 与出厂默认值完全一致 |
| `quality` | 视觉优先：裁剪放宽到 96-128 格，只保留合并/异步等无视觉影响的功能 |

注意：预设档生效时，文件里逐项配置的值会被忽略；想单独微调请把 `profile` 改回 `custom`。

## 游戏内设置界面

打开 **选项 → 视频设置**（若装了 Sodium 并替换了视频设置界面，也支持它的界面；或直接进 **选项** 界面），
左下角会多出一个 **「Tachyon 设置...」** 按钮，点进去是 4 页图形化配置
（客户端·渲染 / 客户端·节流 / 服务端·合并 / 服务端·跳刻与区块）：开关是点击切换的按钮，数值是可拖动的滑条，
改动即时写入 `config/tachyon.properties`。每页底部「完成」上方有一个 **「重置为默认」** 按钮。注意：`workerThreads`（以及运行中才开启的 `asyncMerge`）需要重启后生效。

## 配置文件

首次启动自动生成于 `config/tachyon.properties`。

```properties
particleCulling=true          # 客户端：粒子距离裁剪
particleMaxDistance=40.0
weatherParticleThinning=true  # 客户端：雨雪粒子降密
weatherDensityMultiplier=0.65
entityRenderCulling=true      # 客户端：实体渲染距离裁剪
entityRenderMaxDistance=64.0
blockEntityRenderCulling=true # 客户端：方块实体渲染距离裁剪
blockEntityRenderMaxDistance=64.0
leavesFaceCulling=true        # 客户端：实验性树叶内面剔除
particleCap=true              # 客户端：每刻粒子上限
particleMaxPerTick=512
soundThrottling=true          # 客户端：音效每刻上限 + 距离裁剪
soundMaxPerTick=32
soundDistanceCulling=true
soundMaxDistance=48.0

xpMerge=true                  # 服务端：经验球合并
itemMerge=true                # 服务端：掉落物合并
itemMergeRadius=1.0
mergeCheckInterval=20         # 每 N 刻扫描一次

asyncMerge=true               # 邻近配对放到工作线程
workerThreads=2               # 1-8

itemTickThrottling=true       # 服务端：远处静止掉落物跳刻
itemTickMaxDistance=48.0
itemTickSkipDivisor=2
entityAiCulling=true          # 服务端：生物 AI 跳刻
entityAiMaxDistance=48.0
entityAiSkipDivisor=2
entityTickHibernation=true    # 服务端：远处生物完全休眠
entityHibernateDistance=128.0
alwaysLoadChunks=true         # 服务端：始终加载玩家周围区块
alwaysLoadRadius=2            # 区块半径，0-16
debugLog=false
```

## 构建

wrapper 使用 **Gradle 9.9.4**。仓库里有两个 Gradle 工程：

| 工程 | Minecraft | 映射 | Loom | Java |
|---|---|---|---|---|
| 根工程 | 1.21.8 – 1.21.11 | Yarn | `fabric-loom` 1.17.21 | 21+ |
| `mc26/` | 26.1.2、26.2、26.3、26.4.1 | 无（jar 已去混淆，直接用 Mojang 官方名） | `net.fabricmc.fabric-loom` 1.20.2 | 25+ |

```bash
./build-all.sh                  # 一次构建全部 8 个版本，产物进 dist/
./build-all.sh 26.4.1           # 只构建指定版本

./gradlew build                 # 根工程，默认 Minecraft 1.21.11
./gradlew -p mc26 build         # mc26 工程，默认 Minecraft 26.4.1

# 指定版本：
./gradlew build -Pminecraft_version=1.21.10 -Pyarn_mappings=1.21.10+build.3 -Pfabric_version=0.138.4+1.21.10
./gradlew -p mc26 build -Pminecraft_version=26.2 -Pfabric_version=0.161.2+26.2
```

版本开关在 `gradle.properties`（以及 `mc26/gradle.properties`）；版本差异代码隔离在 `src/compat/<mc_version>/`：

- 1.21.x：`McCompat.java`（1.21.8 用 `getWorld()`，1.21.9+ 用 `getEntityWorld()`）、
  `MixinBlockEntityRender*.java`（1.21.8 旧调度器 / 1.21.9+ 带 render state 的管理器）、
  `tachyon.be.mixins.json`
- 26.x：`BeaconCompat.java`（26.1.2 的 `BlockEntityType.BEACON`，26.2+ 的 `BlockEntityTypes.BEACON`）

## 版本要求

| 组件 | 1.21.x | 26.x |
|---|---|---|
| Minecraft | 1.21.8 – 1.21.11 | 26.1.2 – 26.4.1 |
| Fabric Loader | ≥ 0.20.1 | ≥ 0.20.1 |
| Fabric API | 必需（见 `build-all.sh`） | 必需（见 `build-all.sh`） |
| Java | ≥ 21 | ≥ 25 |

## 许可证与说明

MIT。全部优化代码均为本项目独立编写；功能方向（距离裁剪、合并、跳刻）参考了 Sodium / Lithium
公开文档里的思路，但**没有复制或内置它们的任何源码**。

- 提示：Sodium 现行许可是 **PolyForm Shield License**（源码可见，但不是 OSI 开源许可），
  Lithium 是 **LGPL-3.0**。把它们的代码直接搬进 MIT 项目存在许可冲突，因此本模组只使用自己的实现。

## 开发说明

- 1.21.x 按 Yarn 映射编译；26.x 直接对着去混淆后的 jar 编译（Mojang 官方名，和 Yarn 不同，
  例如 `Mob#serverAiStep`、`ParticleEngine#createParticle`、`BlockEntityRenderDispatcher#submit`）
- Mixin 配置 `defaultRequire: 0`：注入目标缺失时只降级为警告，不崩游戏
- 所有 Mixin 注入点均用 `javap` 对目标 Minecraft jar 核对过；服务端 Mixin 已在
  Fabric 1.21.11、26.4.1、26.1.2 专用服务端上实际运行验证生效
- 历史问题：v1.0.0 的 `fabric.mod.json` 缺少 `entrypoints`，导致 `onInitialize()` 从未被执行
  （配置文件也从未生成）。v2.0.0 已补上入口
