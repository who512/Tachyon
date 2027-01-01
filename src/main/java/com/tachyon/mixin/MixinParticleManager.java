package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 客户端粒子优化：
 * 1) 距离裁剪 —— 超过 particleMaxDistance 的粒子不再生成；
 * 2) 天气降密 —— 雨点/雪花粒子按 weatherDensityMultiplier 概率丢弃；
 * 3) 每刻粒子上限 —— 单刻放行数超过 particleMaxPerTick 后直接丢弃，防止爆破/农场瞬间尖峰。
 */
@Mixin(ParticleManager.class)
public abstract class MixinParticleManager {

    @Unique
    private static int tachyon$particlesThisTick;

    @Inject(method = "tick", at = @At("HEAD"))
    private void tachyon$resetParticleCounter(CallbackInfo ci) {
        tachyon$particlesThisTick = 0;
    }

    @Inject(
            method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void tachyon$cullAndThin(ParticleEffect parameters, double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ,
                                       CallbackInfoReturnable<Particle> cir) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }

        // 1) 距离裁剪
        if (TachyonConfig.particleCulling) {
            double distSq = player.squaredDistanceTo(x, y, z);
            double maxSq = TachyonConfig.particleMaxDistance * TachyonConfig.particleMaxDistance;
            if (distSq > maxSq) {
                cir.setReturnValue(null);
                return;
            }
        }

        // 2) 天气降密：仅雨点与雪花
        if (TachyonConfig.weatherParticleThinning
                && parameters instanceof SimpleParticleType type
                && (type == ParticleTypes.RAIN || type == ParticleTypes.SNOWFLAKE)) {
            if (ThreadLocalRandom.current().nextDouble() > TachyonConfig.weatherDensityMultiplier) {
                cir.setReturnValue(null);
                return;
            }
        }

        // 3) 每刻总数上限
        if (TachyonConfig.particleCap && TachyonConfig.particleMaxPerTick > 0) {
            if (tachyon$particlesThisTick >= TachyonConfig.particleMaxPerTick) {
                cir.setReturnValue(null);
                return;
            }
            tachyon$particlesThisTick++;
        }
    }
}
