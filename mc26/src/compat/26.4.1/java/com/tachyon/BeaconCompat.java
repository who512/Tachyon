package com.tachyon;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;

/** 26.2+：方块实体类型常量移到了 BlockEntityTypes 类。 */
public final class BeaconCompat {
    private BeaconCompat() {}

    public static boolean isBeacon(BlockEntityType<?> type) {
        return type == BlockEntityTypes.BEACON;
    }
}
