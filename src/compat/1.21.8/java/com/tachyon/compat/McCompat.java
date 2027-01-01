package com.tachyon.compat;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/**
 * 1.21.8 兼容层：该版本里 Entity 的取世界方法叫 getWorld()。
 * 1.21.9 起 Yarn 改名为 getEntityWorld()，因此每个版本各有一份实现。
 */
public final class McCompat {
    private McCompat() {}

    public static World worldOf(Entity entity) {
        return entity.getWorld();
    }
}
