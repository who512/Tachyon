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
 * 生物优化（服务端）：
 * 1) 远处生物完全休眠：超出 entityHibernateDistance 后整个 tick 跳过（冻结）；
 * 2) 生物 AI 跳刻：超出 entityAiMaxDistance 后每 entityAiSkipDivisor 刻才跑一次 AI。
 */
@Mixin(MobEntity.class)
public abstract class MixinMobEntity {

    /**
     * 远处生物完全休眠：距离所有玩家超过 entityHibernateDistance 时跳过整个 tick。
     * 注意：刷怪塔/农场必须在距离内，超出后生物会冻结（不掉落、不移动、不生长）。
     */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tachyon$hibernateFarMob(CallbackInfo ci) {
        if (!TachyonConfig.entityTickHibernation) {
            return;
        }
        MobEntity self = (MobEntity) (Object) this;
        World world = McCompat.worldOf(self);
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }
        double maxSq = TachyonConfig.entityHibernateDistance * TachyonConfig.entityHibernateDistance;
        for (ServerPlayerEntity player : serverWorld.getPlayers()) {
            if (player.isSpectator()) {
                continue;
            }
            if (self.squaredDistanceTo(player) <= maxSq) {
                return;
            }
        }
        ci.cancel();
    }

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