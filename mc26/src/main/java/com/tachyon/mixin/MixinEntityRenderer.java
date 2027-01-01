package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 实体渲染距离裁剪（客户端，26.x Mojang 映射版）：
 * shouldRender 在 26.x 多了一个 partialTick 参数。
 * 玩家、镜头目标、命名生物、载具/乘客、末影龙、凋灵一律不裁。
 */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void tachyon$distanceCull(Entity entity, Frustum frustum, double x, double y, double z,
                                      float partialTick, CallbackInfoReturnable<Boolean> cir) {
        if (!TachyonConfig.entityRenderCulling) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.player == null) {
            return;
        }
        if (entity == null || entity == client.player || entity == client.getCameraEntity()) {
            return;
        }
        if (entity instanceof Player) {
            return;
        }
        if (entity.hasCustomName() || entity.isVehicle() || entity.isPassenger()) {
            return;
        }
        if (entity instanceof EnderDragon || entity instanceof WitherBoss) {
            return;
        }
        double maxSq = TachyonConfig.entityRenderMaxDistance * TachyonConfig.entityRenderMaxDistance;
        if (entity.distanceToSqr(x, y, z) > maxSq) {
            cir.setReturnValue(false);
        }
    }
}
