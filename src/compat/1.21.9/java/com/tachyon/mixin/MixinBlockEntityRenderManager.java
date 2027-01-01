package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 方块实体渲染距离裁剪（客户端，1.21.9+ 渲染管线）：
 * 箱子、告示牌、刷怪笼、床、旗帜等超出距离后不再提交渲染。
 *
 * 兼容性：
 * - 信标例外：光柱在很远处也可见，不裁
 * - 只在 HEAD 提前 return，不改状态、不碰 GL
 */
@Mixin(BlockEntityRenderManager.class)
public abstract class MixinBlockEntityRenderManager {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void tachyon$cullFarBlockEntity(BlockEntityRenderState state, MatrixStack matrices,
                                            OrderedRenderCommandQueue queue, CameraRenderState camera,
                                            CallbackInfo ci) {
        if (!TachyonConfig.blockEntityRenderCulling) {
            return;
        }
        if (state == null || camera == null) {
            return;
        }
        BlockPos pos = state.pos;
        Vec3d cam = camera.pos;
        if (pos == null || cam == null) {
            return;
        }
        if (state.type == BlockEntityType.BEACON) {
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
