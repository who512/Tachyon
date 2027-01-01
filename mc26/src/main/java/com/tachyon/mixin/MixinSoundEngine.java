package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 音效节流（客户端，26.x Mojang 映射版）：
 * 定位音效距离裁剪 + 每刻播放上限。
 */
@Mixin(SoundEngine.class)
public abstract class MixinSoundEngine {

    @Unique
    private static int tachyon$soundsThisTick;

    @Inject(method = "tick", at = @At("HEAD"))
    private void tachyon$resetSoundCounter(CallbackInfo ci) {
        tachyon$soundsThisTick = 0;
    }

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void tachyon$throttleSound(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (!TachyonConfig.soundThrottling || sound == null) {
            return;
        }
        if (TachyonConfig.soundDistanceCulling) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null
                    && sound.getAttenuation() != SoundInstance.Attenuation.NONE
                    && !sound.isRelative()) {
                double maxSq = TachyonConfig.soundMaxDistance * TachyonConfig.soundMaxDistance;
                if (player.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) > maxSq) {
                    cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
                    return;
                }
            }
        }
        if (TachyonConfig.soundMaxPerTick > 0) {
            if (tachyon$soundsThisTick >= TachyonConfig.soundMaxPerTick) {
                cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
                return;
            }
            tachyon$soundsThisTick++;
        }
    }
}
