package com.tachyon.mixin;

import com.tachyon.TachyonConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 音效节流（客户端）：
 * 1) 距离裁剪：带定位且非相对的、超出 soundMaxDistance 的音效不播放；
 * 2) 每刻上限：单刻最多播放 soundMaxPerTick 个音效，防止刷怪笼/箭雨/踩草同帧爆发。
 * 音乐、UI 音效（衰减类型 NONE 或相对定位）只受每刻上限约束，不受距离裁剪影响。
 */
@Mixin(SoundManager.class)
public abstract class MixinSoundManager {

    @Unique
    private static int tachyon$soundsThisTick;

    @Inject(method = "tick", at = @At("HEAD"))
    private void tachyon$resetSoundCounter(CallbackInfo ci) {
        tachyon$soundsThisTick = 0;
    }

    @Inject(
            method = "play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void tachyon$throttleSound(SoundInstance sound, CallbackInfoReturnable<SoundSystem.PlayResult> cir) {
        if (tachyon$shouldBlock(sound)) {
            cir.setReturnValue(SoundSystem.PlayResult.NOT_STARTED);
        }
    }

    @Inject(
            method = "play(Lnet/minecraft/client/sound/SoundInstance;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void tachyon$throttleDelayedSound(SoundInstance sound, int delay, CallbackInfo ci) {
        if (tachyon$shouldBlock(sound)) {
            ci.cancel();
        }
    }

    @Unique
    private static boolean tachyon$shouldBlock(SoundInstance sound) {
        if (!TachyonConfig.soundThrottling || sound == null) {
            return false;
        }
        // 1) 定位音效距离裁剪
        if (TachyonConfig.soundDistanceCulling) {
            ClientPlayerEntity player = MinecraftClient.getInstance().player;
            if (player != null
                    && sound.getAttenuationType() != SoundInstance.AttenuationType.NONE
                    && !sound.isRelative()) {
                double maxSq = TachyonConfig.soundMaxDistance * TachyonConfig.soundMaxDistance;
                if (player.squaredDistanceTo(sound.getX(), sound.getY(), sound.getZ()) > maxSq) {
                    return true;
                }
            }
        }
        // 2) 每刻上限
        if (TachyonConfig.soundMaxPerTick > 0) {
            if (tachyon$soundsThisTick >= TachyonConfig.soundMaxPerTick) {
                return true;
            }
            tachyon$soundsThisTick++;
        }
        return false;
    }
}
