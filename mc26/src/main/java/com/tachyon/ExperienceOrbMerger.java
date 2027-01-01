package com.tachyon;

import com.tachyon.mixin.ExperienceOrbEntityAccessor;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * 经验球合并器（服务端，26.x Mojang 映射版）：
 * 把相邻的经验球并入大球，降低实体数量与碰撞/渲染/发包压力。
 */
public final class ExperienceOrbMerger {
    private static final double MERGE_RADIUS = 1.0;
    private static final int MIN_ORBS = 8;
    private static final int MAX_MERGES_PER_PASS = 64;
    private static final int SCAN_RADIUS = 32;

    private ExperienceOrbMerger() {}

    /** 同步路径：主线程直接扫描并合并（asyncMerge=false 时使用）。 */
    public static void mergeNearPlayers(ServerLevel world) {
        int merges = 0;
        for (ServerPlayer player : world.getPlayers(p -> true)) {
            if (player.isSpectator()) {
                continue;
            }
            AABB box = new AABB(player.blockPosition()).inflate(SCAN_RADIUS);
            List<ExperienceOrb> orbs = world.getEntitiesOfClass(
                    ExperienceOrb.class, box, ExperienceOrb::isAlive);
            if (orbs.size() < MIN_ORBS) {
                continue;
            }

            for (int i = 0; i < orbs.size() && merges < MAX_MERGES_PER_PASS; i++) {
                ExperienceOrb a = orbs.get(i);
                if (!a.isAlive()) {
                    continue;
                }
                for (int j = i + 1; j < orbs.size() && merges < MAX_MERGES_PER_PASS; j++) {
                    ExperienceOrb b = orbs.get(j);
                    if (tryMerge(a, b, MERGE_RADIUS)) {
                        merges++;
                    }
                }
            }
        }
    }

    /** 把 b 的经验并入 a 并移除 b。会重新校验存活与距离。 */
    public static boolean tryMerge(ExperienceOrb a, ExperienceOrb b, double radius) {
        if (a == null || b == null || a == b) {
            return false;
        }
        if (!a.isAlive() || !b.isAlive()) {
            return false;
        }
        if (a.distanceToSqr(b) > radius * radius) {
            return false;
        }
        EntityDataAccessor<Integer> valueKey = ExperienceOrbEntityAccessor.getValueData();
        int sum = a.getEntityData().get(valueKey) + b.getEntityData().get(valueKey);
        a.getEntityData().set(valueKey, sum);
        b.discard();
        return true;
    }
}
