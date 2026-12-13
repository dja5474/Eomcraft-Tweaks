package com.eomcraft.tweaks.bossrush;

import com.eomcraft.tweaks.EomcraftTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BossRush {
    public static final ResourceKey<Level> ARENA = ResourceKey.create(Registries.DIMENSION, EomcraftTweaks.id("bossrush_arena"));
    public static final String SESSION_TAG = "eomcraft_tweaks_bossrush";
    public static final String RETURN_TAG = "eomcraft_tweaks_bossrush_return";
    public static final String BEST_TAG = "eomcraft_tweaks_bossrush_best";
    public static final int SLOT_SPACING = 1000;
    public static final int FLOOR_Y = 100;

    public static BlockPos origin(int slot) {
        return new BlockPos(slot * 1000, 100, 0);
    }

    public static int slotOf(double x) {
        return (int)Math.floor((x + 500.0) / 1000.0);
    }

    public static int slotOf(BlockPos pos) {
        return slotOf(pos.getX() + 0.5);
    }

    public static Vec3 playerSpawn(int slot) {
        BlockPos o = origin(slot);
        return new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5 - 24.0);
    }

    public static BlockPos tombstone(int slot) {
        return origin(slot);
    }

    public static Vec3 bossSpawn(int slot) {
        BlockPos o = origin(slot);
        return new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
    }

    public static AABB bounds(int slot) {
        BlockPos o = origin(slot);
        return new AABB(o.getX() + -38, o.getY() + -4, o.getZ() + -38, o.getX() + 38 + 1, o.getY() + 65 + 1, o.getZ() + 38 + 1);
    }

    public static boolean inside(int slot, Vec3 pos) {
        BlockPos o = origin(slot);
        double x = pos.x - (o.getX() + 0.5);
        double z = pos.z - (o.getZ() + 0.5);
        double y = pos.y - o.getY();
        return x * x + z * z <= 1190.25 && y >= -1.0 && y < 64.0;
    }

    private BossRush() {
    }
}
