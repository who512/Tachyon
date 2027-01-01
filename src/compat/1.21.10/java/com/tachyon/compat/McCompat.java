package com.tachyon.compat;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/**
 * 1.21.10 兼容层：该版本里 Entity 的取世界方法是 getEntityWorld()。
 */
public final class McCompat {
    private McCompat() {}

    public static World worldOf(Entity entity) {
        return entity.getEntityWorld();
    }
}
