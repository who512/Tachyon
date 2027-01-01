package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * [实验性] 树叶内面剔除（客户端）：
 * 相邻同种树叶之间的贴合面不再渲染（即 fast leaves 思路），
 * 显著减少树叶的重复面绘制，尤其是大树冠内部。
 *
 * 范围刻意只限 BlockTags.LEAVES：
 * - 楼梯/台阶等部分遮挡面原版已做形状比对剔除，无需处理
 * - 灯笼/蜡烛/玻璃板连接状态等模型的贴合面不一定重合，盲目剔除会打出洞，不做
 *
 * 兼容性：动态树叶类模组（树叶形状不是完整方块）可能出现破洞，
 * 出问题时把 leavesFaceCulling 设为 false 即可。
 */
@Mixin(Block.class)
public abstract class MixinBlock {

    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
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
        if (state.isIn(BlockTags.LEAVES)) {
            cir.setReturnValue(false);
        }
    }
}
