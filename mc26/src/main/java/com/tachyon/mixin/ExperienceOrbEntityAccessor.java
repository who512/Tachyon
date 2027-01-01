package com.tachyon.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 经验球 Accessor（26.x Mojang 映射）：暴露 DATA_VALUE。
 */
@Mixin(ExperienceOrb.class)
public interface ExperienceOrbEntityAccessor {
    @Accessor("DATA_VALUE")
    static EntityDataAccessor<Integer> getValueData() {
        throw new AssertionError();
    }
}
