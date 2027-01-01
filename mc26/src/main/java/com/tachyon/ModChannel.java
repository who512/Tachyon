package com.tachyon;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * 服务器侧节拍器（26.x Mojang 映射版）：
 * - 维护全局刻计数（供实体跳刻做稳定相位）
 * - 按 mergeCheckInterval 驱动经验球/掉落物合并
 */
public final class ModChannel {
    private static volatile int serverTicks = 0;
    private static MergeService mergeService;

    private ModChannel() {}

    /** 全局服务端刻计数（每次 SERVER_TICK 自增），供 Mixin 做稳定相位。 */
    public static int getServerTicks() {
        return serverTicks;
    }

    public static void init() {
        if (TachyonConfig.asyncMerge) {
            mergeService = new MergeService(TachyonConfig.workerThreads);
        }
        ServerTickEvents.END_SERVER_TICK.register(ModChannel::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> ChunkKeeper.releaseAll());
    }

    private static void onServerTick(MinecraftServer server) {
        serverTicks++;
        ChunkKeeper.tick(server);
        if (TachyonConfig.asyncMerge && mergeService != null) {
            mergeService.applyIfReady(server);
            if (TachyonConfig.mergeCheckInterval > 0
                    && serverTicks % TachyonConfig.mergeCheckInterval == 0) {
                mergeService.submit(server);
            }
        } else if (TachyonConfig.mergeCheckInterval > 0
                && serverTicks % TachyonConfig.mergeCheckInterval == 0) {
            for (ServerLevel world : server.getAllLevels()) {
                if (TachyonConfig.xpMerge) {
                    ExperienceOrbMerger.mergeNearPlayers(world);
                }
                if (TachyonConfig.itemMerge) {
                    ItemEntityMerger.mergeNearPlayers(world);
                }
            }
        }
    }

    public static String stats() {
        if (mergeService == null) {
            return "同步模式 (asyncMerge=false)";
        }
        return mergeService.stats();
    }
}
