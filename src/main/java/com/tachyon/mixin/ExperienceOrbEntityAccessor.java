package com.tachyon.mixin;

import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.data.TrackedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 经验球 Accessor：暴露原版内部的 VALUE TrackedData 常量。
 * 用于合并时读写经验值，保证客户端同步正确。
 */
@Mixin(ExperienceOrbEntity.class)
public interface ExperienceOrbEntityAccessor {
    @Accessor("VALUE")
    static TrackedData<Integer> getValueTrackedData() {
        throw new AssertionError();
    }
}