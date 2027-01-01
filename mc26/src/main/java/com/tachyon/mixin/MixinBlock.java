package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * [实验性] 树叶内面剔除（客户端，26.x Mojang 映射版）：
 * 相邻同种树叶之间的贴合面不再渲染（fast leaves 思路）。
 * 26.x 中原版方法名为 Block#shouldRenderFace（对应 1.21.x 的 shouldDrawSide）。
 */
@Mixin(Block.class)
public abstract class MixinBlock {

    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private static void tachyon$leavesFaceCull(BlockState state, BlockState adjacent, Direction side,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (!TachyonConfig.leavesFaceCulling) {
            return;
        }
        if (state == null || adjacent == null) {
            return;
        }
        if (state.getBlock() != adjacent.getBlock()) {
            return;
        }
        if (state.typeHolder().is(BlockTags.LEAVES)) {
            cir.setReturnValue(false);
        }
    }
}
