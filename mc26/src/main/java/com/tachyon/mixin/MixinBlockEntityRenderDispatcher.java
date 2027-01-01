package com.tachyon.mixin;

import com.tachyon.BeaconCompat;
import com.tachyon.TachyonConfig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 方块实体渲染距离裁剪（客户端，26.x Mojang 映射版）：
 * 注入 BlockEntityRenderDispatcher#submit；信标光柱例外，不裁剪。
 */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class MixinBlockEntityRenderDispatcher {

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private void tachyon$cullFarBlockEntity(BlockEntityRenderState state, PoseStack poseStack,
                                            SubmitNodeCollector collector, CameraRenderState camera,
                                            CallbackInfo ci) {
        if (!TachyonConfig.blockEntityRenderCulling) {
            return;
        }
        if (state == null || camera == null) {
            return;
        }
        BlockPos pos = state.blockPos;
        Vec3 cam = camera.pos;
        if (pos == null || cam == null) {
            return;
        }
        if (BeaconCompat.isBeacon(state.blockEntityType)) {
            return;
        }
        double dx = pos.getX() + 0.5 - cam.x;
        double dy = pos.getY() + 0.5 - cam.y;
        double dz = pos.getZ() + 0.5 - cam.z;
        double max = TachyonConfig.blockEntityRenderMaxDistance;
        if (dx * dx + dy * dy + dz * dz > max * max) {
            ci.cancel();
        }
    }
}
