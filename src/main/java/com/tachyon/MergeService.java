package com.tachyon;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 合并调度器：把「找配对」这步 O(n²) 的计算丢给工作线程池，主线程只做两件事：
 *   1) 扫描玩家周围实体，拍成不可变的数值快照（submit）
 *   2) 把工作线程算好的配对在主线程校验并真正合并（applyIfReady）
 *
 * 线程安全：
 * - 工作线程只碰 MergePlanner 里的 record / 基本类型数组，不触碰任何 Minecraft 对象
 * - 所有实体读写、discard() 都发生在主线程（服务器 tick 线程）
 * - 同一时刻最多一个 in-flight 任务；上一轮没算完就跳过本轮提交，不会堆积
 */
public final class MergeService {
    private static final int SCAN_RADIUS = 32;
    private static final int MIN_ENTITIES = 8;
    private static final int MAX_MERGES_PER_PASS = 64;
    private static final double XP_MERGE_RADIUS = 1.0;

    private final int threads;
    private final ExecutorService pool;

    /** 只在主线程访问。 */
    private CompletableFuture<MergePlanner.Plan> inFlight;

    private final AtomicLong submissions = new AtomicLong();
    private final AtomicLong plansApplied = new AtomicLong();
    private final AtomicLong mergedPairs = new AtomicLong();

    public MergeService(int threads) {
        this.threads = Math.max(1, Math.min(8, threads));
        this.pool = Executors.newFixedThreadPool(this.threads, r -> {
            Thread t = new Thread(r, "Tachyon-Merge-Worker");
            t.setDaemon(true);
            return t;
        });
    }

    /** 主线程：拍快照 → 提交给工作线程算配对。上一轮未完成则跳过。 */
    public void submit(MinecraftServer server) {
        if (inFlight != null && !inFlight.isDone()) {
            return;
        }
        List<MergePlanner.Group> groups = snapshot(server);
        if (groups.isEmpty()) {
            return;
        }
        submissions.incrementAndGet();
        inFlight = CompletableFuture.supplyAsync(() -> MergePlanner.plan(groups), pool);
    }

    /** 主线程：上一轮算完了就校验并应用。 */
    public void applyIfReady(MinecraftServer server) {
        if (inFlight == null || !inFlight.isDone()) {
            return;
        }
        MergePlanner.Plan plan;
        try {
            plan = inFlight.join();
        } catch (Exception e) {
            Tachyon.LOGGER.warn("[Tachyon] 合并任务执行异常，本轮跳过", e);
            inFlight = null;
            return;
        }
        inFlight = null;
        if (plan == null || plan.pairs().isEmpty()) {
            return;
        }
        plansApplied.incrementAndGet();

        int applied = 0;
        for (MergePlanner.Pair p : plan.pairs()) {
            if (applied >= MAX_MERGES_PER_PASS) {
                break;
            }
            ServerWorld world = findWorld(server, p.worldKey());
            if (world == null) {
                continue;
            }
            Entity ea = world.getEntityById(p.idA());
            Entity eb = world.getEntityById(p.idB());
            boolean ok = false;
            if (p.kind() == MergePlanner.Kind.XP
                    && ea instanceof ExperienceOrbEntity oa
                    && eb instanceof ExperienceOrbEntity ob) {
                ok = ExperienceOrbMerger.tryMerge(oa, ob, XP_MERGE_RADIUS);
            } else if (p.kind() == MergePlanner.Kind.ITEM
                    && ea instanceof ItemEntity ia
                    && eb instanceof ItemEntity ib) {
                ok = ItemEntityMerger.tryMerge(ia, ib, TachyonConfig.itemMergeRadius);
            }
            if (ok) {
                applied++;
                mergedPairs.incrementAndGet();
            }
        }
    }

    /** 主线程：扫描所有世界的玩家附近实体，生成不可变快照。 */
    private List<MergePlanner.Group> snapshot(MinecraftServer server) {
        List<MergePlanner.Group> groups = new ArrayList<>();
        boolean xp = TachyonConfig.xpMerge;
        boolean item = TachyonConfig.itemMerge;
        if (!xp && !item) {
            return groups;
        }

        for (ServerWorld world : server.getWorlds()) {
            String worldKey = world.getRegistryKey().getValue().toString();
            List<ServerPlayerEntity> players = world.getPlayers();
            if (players.isEmpty()) {
                continue;
            }

            if (xp) {
                Map<Integer, ExperienceOrbEntity> found = new LinkedHashMap<>();
                for (ServerPlayerEntity player : players) {
                    if (player.isSpectator()) {
                        continue;
                    }
                    Box box = new Box(player.getBlockPos()).expand(SCAN_RADIUS);
                    for (ExperienceOrbEntity orb : world.getEntitiesByClass(
                            ExperienceOrbEntity.class, box, ExperienceOrbEntity::isAlive)) {
                        found.putIfAbsent(orb.getId(), orb);
                    }
                }
                if (found.size() >= MIN_ENTITIES) {
                    MergePlanner.Snap[] snaps = new MergePlanner.Snap[found.size()];
                    int i = 0;
                    for (ExperienceOrbEntity orb : found.values()) {
                        snaps[i++] = new MergePlanner.Snap(orb.getId(), orb.getX(), orb.getY(), orb.getZ(), "");
                    }
                    groups.add(new MergePlanner.Group(worldKey, MergePlanner.Kind.XP, XP_MERGE_RADIUS, snaps));
                }
            }

            if (item) {
                Map<Integer, ItemEntity> found = new LinkedHashMap<>();
                for (ServerPlayerEntity player : players) {
                    if (player.isSpectator()) {
                        continue;
                    }
                    Box box = new Box(player.getBlockPos()).expand(SCAN_RADIUS);
                    for (ItemEntity it : world.getEntitiesByClass(
                            ItemEntity.class, box, ItemEntity::isAlive)) {
                        found.putIfAbsent(it.getId(), it);
                    }
                }
                if (found.size() >= MIN_ENTITIES) {
                    MergePlanner.Snap[] snaps = new MergePlanner.Snap[found.size()];
                    int i = 0;
                    for (ItemEntity it : found.values()) {
                        String tag = it.getStack().isEmpty()
                                ? ""
                                : Registries.ITEM.getId(it.getStack().getItem()).toString();
                        snaps[i++] = new MergePlanner.Snap(it.getId(), it.getX(), it.getY(), it.getZ(), tag);
                    }
                    groups.add(new MergePlanner.Group(worldKey, MergePlanner.Kind.ITEM,
                            TachyonConfig.itemMergeRadius, snaps));
                }
            }
        }
        return groups;
    }

    private static ServerWorld findWorld(MinecraftServer server, String key) {
        for (ServerWorld world : server.getWorlds()) {
            if (world.getRegistryKey().getValue().toString().equals(key)) {
                return world;
            }
        }
        return null;
    }

    public String stats() {
        return "线程数=%d 提交轮次=%d 应用轮次=%d 实际合并=%d 进行中=%s"
                .formatted(threads, submissions.get(), plansApplied.get(), mergedPairs.get(),
                        inFlight != null && !inFlight.isDone());
    }
}
