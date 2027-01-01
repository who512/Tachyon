package com.tachyon;

import com.tachyon.mixin.ExperienceOrbEntityAccessor;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

import java.util.List;

/**
 * 经验球合并器（服务端，纯 API 操作）：
 * 把相邻的经验球并入大球，降低实体数量与碰撞/渲染/发包压力。
 *
 * 设计要点：
 * - 只在玩家附近扫描（经验农场聚集地），避免全维度扫描
 * - 经验值通过 TrackedData 读写，客户端同步正确
 * - 既可同步扫描（mergeNearPlayers），也可由 MergeService 在工作线程算好配对后
 *   通过 tryMerge 在主线程应用
 */
public final class ExperienceOrbMerger {
    private static final double MERGE_RADIUS = 1.0;
    private static final int MIN_ORBS = 8;
    private static final int MAX_MERGES_PER_PASS = 64;
    private static final int SCAN_RADIUS = 32;

    private ExperienceOrbMerger() {}

    /** 同步路径：主线程直接扫描并合并（asyncMerge=false 时使用）。 */
    public static void mergeNearPlayers(ServerWorld world) {
        int merges = 0;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator()) {
                continue;
            }
            Box box = new Box(player.getBlockPos()).expand(SCAN_RADIUS);
            List<ExperienceOrbEntity> orbs = world.getEntitiesByClass(
                    ExperienceOrbEntity.class, box, ExperienceOrbEntity::isAlive);
            if (orbs.size() < MIN_ORBS) {
                continue;
            }

            for (int i = 0; i < orbs.size() && merges < MAX_MERGES_PER_PASS; i++) {
                ExperienceOrbEntity a = orbs.get(i);
                if (!a.isAlive()) {
                    continue;
                }
                for (int j = i + 1; j < orbs.size() && merges < MAX_MERGES_PER_PASS; j++) {
                    ExperienceOrbEntity b = orbs.get(j);
                    if (tryMerge(a, b, MERGE_RADIUS)) {
                        merges++;
                    }
                }
            }
        }
    }

    /**
     * 把 b 的经验并入 a 并移除 b。
     * 会重新校验存活与距离，因此计划可能过期也不怕。
     */
    public static boolean tryMerge(ExperienceOrbEntity a, ExperienceOrbEntity b, double radius) {
        if (a == null || b == null || a == b) {
            return false;
        }
        if (!a.isAlive() || !b.isAlive()) {
            return false;
        }
        if (a.squaredDistanceTo(b) > radius * radius) {
            return false;
        }
        TrackedData<Integer> valueKey = ExperienceOrbEntityAccessor.getValueTrackedData();
        int sum = a.getDataTracker().get(valueKey) + b.getDataTracker().get(valueKey);
        a.getDataTracker().set(valueKey, sum);
        b.discard();
        return true;
    }
}
