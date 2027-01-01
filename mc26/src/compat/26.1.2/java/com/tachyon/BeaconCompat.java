package com.tachyon;

import net.minecraft.world.level.block.entity.BlockEntityType;

/** 26.1.2：方块实体类型常量还在 BlockEntityType 类里。 */
public final class BeaconCompat {
    private BeaconCompat() {}

    public static boolean isBeacon(BlockEntityType<?> type) {
        return type == BlockEntityType.BEACON;
    }
}
