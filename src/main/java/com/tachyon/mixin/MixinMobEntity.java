package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import com.tachyon.compat.McCompat;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 生物 AI 跳刻（服务端）：
 * 当周围无玩家（或全部超出 entityAiMaxDistance）时，
 * 每 entityAiSkipDivisor 刻才执行一次 AI 决策，其余刻跳过。
 * 自动模式下检测到锂时会在初始化阶段禁用此功能。
 */
@Mixin(MobEntity.class)
public abstract class MixinMobEntity {

    @Inject(method = "tickNewAi", at = @At("HEAD"), cancellable = true)
    private void tachyon$aiCull(CallbackInfo ci) {
        if (!TachyonConfig.entityAiCulling) {
            return;
        }
        MobEntity self = (MobEntity) (Object) this;
        World world = McCompat.worldOf(self);
        if (world.isClient()) {
            return;
        }
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }

        double maxSq = TachyonConfig.entityAiMaxDistance * TachyonConfig.entityAiMaxDistance;
        boolean playerNearby = false;
        for (ServerPlayerEntity player : serverWorld.getPlayers()) {
            if (player.isSpectator()) {
                continue;
            }
            if (self.squaredDistanceTo(player) <= maxSq) {
                playerNearby = true;
                break;
            }
        }
        if (playerNearby) {
            return;
        }

        // 跳刻：以实体自身 age 为相位，稳定且无需共享状态
        if (self.age % TachyonConfig.entityAiSkipDivisor != 0) {
            ci.cancel();
        }
    }
}