package com.tachyon;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * 始终加载区块（服务端，26.x Mojang 映射版）：
 * 定时把每个非旁观玩家周围的 alwaysLoadRadius 个区块设为强制加载（setChunkForced），
 * 玩家离开/半径变小/功能关闭时释放不再需要的区块。
 */
public final class ChunkKeeper {
    private static final int REBUILD_INTERVAL_TICKS = 20;
    private static final int MAX_RADIUS = 16;
    private static final Map<ServerLevel, Set<Long>> FORCED = new IdentityHashMap<>();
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
        for (ServerLevel world : server.getAllLevels()) {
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

    /** 服务器停止时释放所有本模组强制加载的区块。 */
    public static void releaseAll() {
        for (Map.Entry<ServerLevel, Set<Long>> entry : FORCED.entrySet()) {
            ServerLevel world = entry.getKey();
            for (long key : entry.getValue()) {
                world.setChunkForced(x(key), z(key), false);
            }
            entry.getValue().clear();
        }
        FORCED.clear();
    }

    private static Set<Long> desiredChunks(ServerLevel world, int radius) {
        Set<Long> out = new HashSet<>();
        for (ServerPlayer player : world.getPlayers(p -> true)) {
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
