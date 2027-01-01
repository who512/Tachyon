package com.tachyon.mixin;

import com.tachyon.ModChannel;
import com.tachyon.TachyonConfig;
import com.tachyon.compat.McCompat;
import net.minecraft.entity.ItemEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 远处静止掉落物跳刻（服务端）：
 * 当掉落物已落地静止、且 entityTickMaxDistance 范围内没有任何玩家时，
 * 每 itemTickSkipDivisor 刻才 tick 一次，其余刻跳过。
 *
 * 安全边界：
 * - 只在 isOnGround 且速度≈0 时生效：水流中的物品、漏斗链条、抛掷物照常 tick，
 *   不会拖慢物流速度
 * - 相位用全局服务器刻 + 实体 id，避免所有物品同刻一起醒来
 * - 自动模式下检测到锂时会在初始化阶段禁用此功能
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
        World world = McCompat.worldOf(self);
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }
        // 只冻结静止在方块上的掉落物；移动中的（水流/掉落/抛掷）不受影响
        if (!self.isOnGround() || self.getVelocity().lengthSquared() > 1.0E-4) {
            return;
        }
        if ((ModChannel.getServerTicks() + self.getId()) % divisor == 0) {
            return;
        }

        double maxSq = TachyonConfig.itemTickMaxDistance * TachyonConfig.itemTickMaxDistance;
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
}
