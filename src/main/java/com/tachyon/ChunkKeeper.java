package com.tachyon;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * 始终加载区块（服务端）：
 * 定时把每个非旁观玩家的周围 alwaysLoadRadius 个区块设为强制加载（setChunkForced），
 * 玩家离开/半径变小/功能关闭时释放不再需要的区块。
 *
 * 说明：
 * - 复用原版 /forceload 的强制加载机制（同样支持实体 tick），所以模拟距离外的农场、
 *   刷怪塔也能继续运行（仍需在刷怪距离内才会刷怪）
 * - 本模组强制加载的区块在服务器关闭时统一释放；若异常崩溃，可能残留在存档的
 *   forcedchunks 里，可用 /forceload remove all 清理
 * - 半径越大占用的 CPU 越多，建议 2-6
 */
public final class ChunkKeeper {
    private static final int REBUILD_INTERVAL_TICKS = 20;
    private static final int MAX_RADIUS = 16;
    private static final Map<ServerWorld, Set<Long>> FORCED = new IdentityHashMap<>();
    private static int tickCounter;

    private ChunkKeeper() {}

    public static void tick(MinecraftServer server) {
        if (!TachyonConfig.alwaysLoadChunks) {
            if (!FORCED.isEmpty()) {
                releaseAll();
            }
            return;
        }
        if (++tickCounter < REBUILD_INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;
        int radius = Math.max(0, Math.min(MAX_RADIUS, TachyonConfig.alwaysLoadRadius));
        for (ServerWorld world : server.getWorlds()) {
            Set<Long> desired = desiredChunks(world, radius);
            Set<Long> current = FORCED.computeIfAbsent(world, w -> new HashSet<>());
            Iterator<Long> it = current.iterator();
            while (it.hasNext()) {
                long key = it.next();
                if (!desired.contains(key)) {
                    world.setChunkForced(x(key), z(key), false);
                    it.remove();
                }
            }
            for (long key : desired) {
                if (current.add(key)) {
                    world.setChunkForced(x(key), z(key), true);
                }
            }
        }
    }

    /** 服务器停止时释放所有本模组强制加载的区块，避免污染存档的 forcedchunks。 */
    public static void releaseAll() {
        for (Map.Entry<ServerWorld, Set<Long>> entry : FORCED.entrySet()) {
            ServerWorld world = entry.getKey();
            for (long key : entry.getValue()) {
                world.setChunkForced(x(key), z(key), false);
            }
            entry.getValue().clear();
        }
        FORCED.clear();
    }

    private static Set<Long> desiredChunks(ServerWorld world, int radius) {
        Set<Long> out = new HashSet<>();
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator()) {
                continue;
            }
            int cx = player.getBlockX() >> 4;
            int cz = player.getBlockZ() >> 4;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    out.add(pack(cx + dx, cz + dz));
                }
            }
        }
        return out;
    }

    private static long pack(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    private static int x(long key) {
        return (int) (key >> 32);
    }

    private static int z(long key) {
        return (int) key;
    }
}
