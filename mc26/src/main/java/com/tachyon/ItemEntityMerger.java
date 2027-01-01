package com.tachyon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * 掉落物合并器（服务端，26.x Mojang 映射版）：
 * 把同物品、同组件的小堆合并进大堆。
 */
public final class ItemEntityMerger {
    private static final int MIN_ITEMS = 8;
    private static final int MAX_MERGES_PER_PASS = 64;
    private static final int SCAN_RADIUS = 32;

    private ItemEntityMerger() {}

    public static void mergeNearPlayers(ServerLevel world) {
        double radius = TachyonConfig.itemMergeRadius;
        double radiusSq = radius * radius;
        int merges = 0;

        for (ServerPlayer player : world.getPlayers(p -> true)) {
            if (player.isSpectator()) {
                continue;
            }
            AABB box = new AABB(player.blockPosition()).inflate(SCAN_RADIUS);
            List<ItemEntity> items = world.getEntitiesOfClass(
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
                    if (a.distanceToSqr(b) > radiusSq) {
                        continue;
                    }
                    if (tryMerge(a, b, radius)) {
                        merges++;
                    }
                }
            }
        }
    }

    /** 把 b 的堆并入 a；a 满了、物品/组件不同、距离超出、实体已死都会跳过。 */
    public static boolean tryMerge(ItemEntity a, ItemEntity b, double radius) {
        if (a == null || b == null || a == b) {
            return false;
        }
        if (!a.isAlive() || !b.isAlive()) {
            return false;
        }
        if (a.distanceToSqr(b) > radius * radius) {
            return false;
        }
        ItemStack sa = a.getItem();
        ItemStack sb = b.getItem();
        if (sa.isEmpty() || sb.isEmpty()) {
            return false;
        }
        if (!ItemStack.isSameItemSameComponents(sa, sb)) {
            return false;
        }
        int max = sa.getMaxStackSize();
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
