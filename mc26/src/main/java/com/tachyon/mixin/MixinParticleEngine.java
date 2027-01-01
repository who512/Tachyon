package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 客户端粒子优化（26.x Mojang 映射版）：
 * 距离裁剪 + 雨雪降密 + 每刻粒子上限。
 */
@Mixin(ParticleEngine.class)
public abstract class MixinParticleEngine {

    @Unique
    private static int tachyon$particlesThisTick;

    @Inject(method = "tick", at = @At("HEAD"))
    private void tachyon$resetParticleCounter(CallbackInfo ci) {
        tachyon$particlesThisTick = 0;
    }

    @Inject(
            method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void tachyon$cullAndThin(ParticleOptions parameters, double x, double y, double z,
                                     double velocityX, double velocityY, double velocityZ,
                                     CallbackInfoReturnable<Particle> cir) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        if (TachyonConfig.particleCulling) {
            double distSq = player.distanceToSqr(x, y, z);
            double maxSq = TachyonConfig.particleMaxDistance * TachyonConfig.particleMaxDistance;
            if (distSq > maxSq) {
                cir.setReturnValue(null);
                return;
            }
        }

        if (TachyonConfig.weatherParticleThinning
                && parameters instanceof SimpleParticleType type
                && (type == ParticleTypes.RAIN || type == ParticleTypes.SNOWFLAKE)) {
            if (ThreadLocalRandom.current().nextDouble() > TachyonConfig.weatherDensityMultiplier) {
                cir.setReturnValue(null);
                return;
            }
        }

        if (TachyonConfig.particleCap && TachyonConfig.particleMaxPerTick > 0) {
            if (tachyon$particlesThisTick >= TachyonConfig.particleMaxPerTick) {
                cir.setReturnValue(null);
                return;
            }
            tachyon$particlesThisTick++;
        }
    }
}
