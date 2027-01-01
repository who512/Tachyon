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
 * 生物 AI 跳刻（服务端，26.x Mojang 映射版）：
 * 注入 Mob#serverAiStep（对应 Yarn 的 tickNewAi）。
 */
@Mixin(Mob.class)
public abstract class MixinMobEntity {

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
