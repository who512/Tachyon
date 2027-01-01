package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 生物优化（服务端，26.x Mojang 映射版）：
 * 1) 远处生物完全休眠：超出 entityHibernateDistance 后整个 tick 跳过（冻结）；
 * 2) 生物 AI 跳刻：注入 Mob#serverAiStep（对应 Yarn 的 tickNewAi）。
 */
@Mixin(Mob.class)
public abstract class MixinMobEntity {

    /** 远处生物完全休眠：距离所有玩家超过 entityHibernateDistance 时跳过整个 tick。 */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tachyon$hibernateFarMob(CallbackInfo ci) {
        if (!TachyonConfig.entityTickHibernation) {
            return;
        }
        Mob self = (Mob) (Object) this;
        if (!(self.level() instanceof ServerLevel serverWorld)) {
            return;
        }
        double maxSq = TachyonConfig.entityHibernateDistance * TachyonConfig.entityHibernateDistance;
        for (ServerPlayer player : serverWorld.getPlayers(p -> true)) {
            if (player.isSpectator()) {
                continue;
            }
            if (self.distanceToSqr(player) <= maxSq) {
                return;
            }
        }
        ci.cancel();
    }

    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void tachyon$aiCull(CallbackInfo ci) {
        if (!TachyonConfig.entityAiCulling) {
            return;
        }
        Mob self = (Mob) (Object) this;
        if (!(self.level() instanceof ServerLevel serverWorld)) {
            return;
        }
        double maxSq = TachyonConfig.entityAiMaxDistance * TachyonConfig.entityAiMaxDistance;
        for (ServerPlayer player : serverWorld.getPlayers(p -> true)) {
            if (player.isSpectator()) {
                continue;
            }
            if (self.distanceToSqr(player) <= maxSq) {
                return;
            }
        }
        if (self.tickCount % TachyonConfig.entityAiSkipDivisor != 0) {
            ci.cancel();
        }
    }
}
