package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 方块实体渲染距离裁剪（客户端，1.21.8 旧渲染管线）：
 * 箱子、告示牌、刷怪笼、床、旗帜等超出距离后不再提交渲染。
 *
 * 兼容性：
 * - 信标例外：光柱在很远处也可见，不裁
 * - 只在 HEAD 提前 return，不改状态、不碰 GL
 */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class MixinBlockEntityRenderDispatcher {

    @Inject(
            method = "render(Lnet/minecraft/block/entity/BlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void tachyon$cullFarBlockEntity(BlockEntity blockEntity, float tickDelta, MatrixStack matrices,
                                            VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (!TachyonConfig.blockEntityRenderCulling) {
            return;
        }
        if (blockEntity == null) {
            return;
        }
        BlockEntityRenderDispatcher self = (BlockEntityRenderDispatcher) (Object) this;
        if (self.camera == null) {
            return;
        }
        if (blockEntity.getType() == BlockEntityType.BEACON) {
            return;
        }
        BlockPos pos = blockEntity.getPos();
        Vec3d cam = self.camera.getPos();
        double dx = pos.getX() + 0.5 - cam.x;
        double dy = pos.getY() + 0.5 - cam.y;
        double dz = pos.getZ() + 0.5 - cam.z;
        double max = TachyonConfig.blockEntityRenderMaxDistance;
        if (dx * dx + dy * dy + dz * dz > max * max) {
            ci.cancel();
        }
    }
}
