package com.tachyon;

import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

import java.util.List;

/**
 * 掉落物合并器（服务端，纯 API 操作）：
 * 以每个玩家为中心扫描 32 格范围内的掉落物，
 * 把同物品、同组件的小堆合并进大堆，降低实体数量与碰撞/渲染压力。
 *
 * 设计要点：
 * - 只在玩家附近扫描，避免全维度遍历
 * - 每轮合并次数有上限（MAX_MERGES_PER_PASS），单刻成本可控
 * - 用 areItemsAndComponentsEqual 判断，附魔/耐久/自定义数据不同的物品不会误合并
 * - 合并后保留先扫描到的那个实体的位置，另一个直接 discard
 */
public final class ItemEntityMerger {
    private static final int MIN_ITEMS = 8;
    private static final int MAX_MERGES_PER_PASS = 64;
    private static final int SCAN_RADIUS = 32;

    private ItemEntityMerger() {}

    public static void mergeNearPlayers(ServerWorld world) {
        double radius = TachyonConfig.itemMergeRadius;
        double radiusSq = radius * radius;
        int merges = 0;

        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator()) {
                continue;
            }
            Box box = new Box(player.getBlockPos()).expand(SCAN_RADIUS);
            List<ItemEntity> items = world.getEntitiesByClass(
                    ItemEntity.class, box, ItemEntity::isAlive);
            if (items.size() < MIN_ITEMS) {
                continue;
            }

            for (int i = 0; i < items.size() && merges < MAX_MERGES_PER_PASS; i++) {
                ItemEntity a = items.get(i);
                if (!a.isAlive()) {
                    continue;
                }
                for (int j = i + 1; j < items.size() && merges < MAX_MERGES_PER_PASS; j++) {
                    ItemEntity b = items.get(j);
                    if (!b.isAlive() || a == b) {
                        continue;
                    }
                    if (a.squaredDistanceTo(b) > radiusSq) {
                        continue;
                    }
                    if (tryMerge(a, b, radius)) {
                        merges++;
                    }
                }
            }
        }
    }

    /**
     * 把 b 的堆并入 a；a 满了、物品/组件不同、距离超出、实体已死都会跳过。
     * 计划是在工作线程算的，真正应用时这里会重新校验一遍。
     */
    public static boolean tryMerge(ItemEntity a, ItemEntity b, double radius) {
        if (a == null || b == null || a == b) {
            return false;
        }
        if (!a.isAlive() || !b.isAlive()) {
            return false;
        }
        if (a.squaredDistanceTo(b) > radius * radius) {
            return false;
        }
        ItemStack sa = a.getStack();
        ItemStack sb = b.getStack();
        if (sa.isEmpty() || sb.isEmpty()) {
            return false;
        }
        if (!ItemStack.areItemsAndComponentsEqual(sa, sb)) {
            return false;
        }
        int max = sa.getMaxCount();
        if (sa.getCount() >= max) {
            return false;
        }
        int move = Math.min(sb.getCount(), max - sa.getCount());
        if (move <= 0) {
            return false;
        }
        sa.setCount(sa.getCount() + move);
        if (sb.getCount() <= move) {
            b.discard();
        } else {
            sb.setCount(sb.getCount() - move);
        }
        return true;
    }
}
