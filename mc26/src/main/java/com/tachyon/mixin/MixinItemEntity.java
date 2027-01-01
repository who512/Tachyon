package com.tachyon.mixin;

import com.tachyon.ModChannel;
import com.tachyon.TachyonConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 远处静止掉落物跳刻（服务端，26.x Mojang 映射版）：
 * 只冻结已落地静止的掉落物，移动中的（水流/掉落/抛掷）不受影响。
 */
@Mixin(ItemEntity.class)
public abstract class MixinItemEntity {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tachyon$throttleFarItem(CallbackInfo ci) {
        if (!TachyonConfig.itemTickThrottling) {
            return;
        }
        int divisor = TachyonConfig.itemTickSkipDivisor;
        if (divisor <= 1) {
            return;
        }
        ItemEntity self = (ItemEntity) (Object) this;
        if (!(self.level() instanceof ServerLevel serverWorld)) {
            return;
        }
        if (!self.onGround() || self.getDeltaMovement().lengthSqr() > 1.0E-4) {
            return;
        }
        if ((ModChannel.getServerTicks() + self.getId()) % divisor == 0) {
            return;
        }
        double maxSq = TachyonConfig.itemTickMaxDistance * TachyonConfig.itemTickMaxDistance;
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
}
