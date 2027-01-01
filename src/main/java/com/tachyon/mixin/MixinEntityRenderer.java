package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 实体渲染距离裁剪（客户端）：
 * 超过 entityRenderMaxDistance 的实体直接不渲染，减少远处实体/模型/动画的绘制开销。
 *
 * 兼容性保护（这些实体一律不裁）：
 * - 玩家自己、镜头目标、其他玩家
 * - 头顶有自定义名字的生物（命名牌/宠物），避免"名字还在、生物没了"
 * - 载着其他实体的（船/矿车/坐骑）或被骑乘的，避免乘客一起消失
 * - 末影龙 / 凋灵这类大体积 Boss
 *
 * 注入方式是 HEAD + cancellable，不 @Redirect、不 @Overwrite、不改 GL 状态，
 * 因此可与 Sodium / Iris 等渲染模组共存；其它模组若也注入 shouldRender，两者互不破坏。
 */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void tachyon$distanceCull(Entity entity, Frustum frustum, double x, double y, double z,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (!TachyonConfig.entityRenderCulling) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) {
            return;
        }
        if (entity == null || entity == client.player || entity == client.getCameraEntity()) {
            return;
        }
        if (entity instanceof PlayerEntity) {
            return;
        }
        // 兼容性豁免
        if (entity.hasCustomName() || entity.hasPassengers() || entity.hasVehicle()) {
            return;
        }
        EntityType<?> type = entity.getType();
        if (type == EntityType.ENDER_DRAGON || type == EntityType.WITHER) {
            return;
        }
        double maxSq = TachyonConfig.entityRenderMaxDistance * TachyonConfig.entityRenderMaxDistance;
        if (entity.squaredDistanceTo(x, y, z) > maxSq) {
            cir.setReturnValue(false);
        }
    }
}
