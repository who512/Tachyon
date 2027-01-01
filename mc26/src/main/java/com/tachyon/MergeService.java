package com.tachyon;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 合并调度器（26.x Mojang 映射版）：把「找配对」这步 O(n²) 计算交给工作线程池，
 * 主线程只做快照与最终校验应用。工作线程不触碰任何 Minecraft 对象。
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

        List<ServerLevel> worlds = new ArrayList<>();
        for (ServerLevel w : server.getAllLevels()) {
            worlds.add(w);
        }

        int applied = 0;
        for (MergePlanner.Pair p : plan.pairs()) {
            if (applied >= MAX_MERGES_PER_PASS) {
                break;
            }
            int wi;
            try {
                wi = Integer.parseInt(p.worldKey());
            } catch (NumberFormatException e) {
                continue;
            }
            if (wi < 0 || wi >= worlds.size()) {
                continue;
            }
            ServerLevel world = worlds.get(wi);
            Entity ea = world.getEntity(p.idA());
            Entity eb = world.getEntity(p.idB());
            boolean ok = false;
            if (p.kind() == MergePlanner.Kind.XP
                    && ea instanceof ExperienceOrb oa
                    && eb instanceof ExperienceOrb ob) {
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

    /** 主线程：扫描所有维度的玩家附近实体，生成不可变快照。worldKey 存的是维度在 getAllLevels() 中的序号。 */
    private List<MergePlanner.Group> snapshot(MinecraftServer server) {
        List<MergePlanner.Group> groups = new ArrayList<>();
        boolean xp = TachyonConfig.xpMerge;
        boolean item = TachyonConfig.itemMerge;
        if (!xp && !item) {
            return groups;
        }

        int wi = -1;
        for (ServerLevel world : server.getAllLevels()) {
            wi++;
            String worldKey = Integer.toString(wi);
            List<ServerPlayer> players = world.getPlayers(p -> true);
            if (players.isEmpty()) {
                continue;
            }

            if (xp) {
                Map<Integer, ExperienceOrb> found = new LinkedHashMap<>();
                for (ServerPlayer player : players) {
                    if (player.isSpectator()) {
                        continue;
                    }
                    AABB box = new AABB(player.blockPosition()).inflate(SCAN_RADIUS);
                    for (ExperienceOrb orb : world.getEntitiesOfClass(
                            ExperienceOrb.class, box, ExperienceOrb::isAlive)) {
                        found.putIfAbsent(orb.getId(), orb);
                    }
                }
                if (found.size() >= MIN_ENTITIES) {
                    MergePlanner.Snap[] snaps = new MergePlanner.Snap[found.size()];
                    int i = 0;
                    for (ExperienceOrb orb : found.values()) {
                        snaps[i++] = new MergePlanner.Snap(orb.getId(), orb.getX(), orb.getY(), orb.getZ(), "");
                    }
                    groups.add(new MergePlanner.Group(worldKey, MergePlanner.Kind.XP, XP_MERGE_RADIUS, snaps));
                }
            }

            if (item) {
                Map<Integer, ItemEntity> found = new LinkedHashMap<>();
                for (ServerPlayer player : players) {
                    if (player.isSpectator()) {
                        continue;
                    }
                    AABB box = new AABB(player.blockPosition()).inflate(SCAN_RADIUS);
                    for (ItemEntity it : world.getEntitiesOfClass(
                            ItemEntity.class, box, ItemEntity::isAlive)) {
                        found.putIfAbsent(it.getId(), it);
                    }
                }
                if (found.size() >= MIN_ENTITIES) {
                    MergePlanner.Snap[] snaps = new MergePlanner.Snap[found.size()];
                    int i = 0;
                    for (ItemEntity it : found.values()) {
                        ItemStack stack = it.getItem();
                        String tag = stack.isEmpty()
                                ? ""
                                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                        snaps[i++] = new MergePlanner.Snap(it.getId(), it.getX(), it.getY(), it.getZ(), tag);
                    }
                    groups.add(new MergePlanner.Group(worldKey, MergePlanner.Kind.ITEM,
                            TachyonConfig.itemMergeRadius, snaps));
                }
            }
        }
        return groups;
    }

    public String stats() {
        return "线程数=%d 提交轮次=%d 应用轮次=%d 实际合并=%d 进行中=%s"
                .formatted(threads, submissions.get(), plansApplied.get(), mergedPairs.get(),
                        inFlight != null && !inFlight.isDone());
    }
}
