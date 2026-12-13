package com.eomcraft.tweaks.bossrush;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

public final class ArenaGuard {
   private static final ThreadLocal<Boolean> BUILDING = ThreadLocal.withInitial(() -> false);
   private static final ResourceLocation OBSIDILITH = new ResourceLocation("bosses_of_mass_destruction", "obsidilith");
   private static final ResourceLocation OBSIDILITH_RUNE = new ResourceLocation("bosses_of_mass_destruction", "obsidilith_rune");

   public static boolean canChange(Level level, BlockPos pos, BlockState state) {
      if (!level.isClientSide && level.dimension() == BossRush.ARENA && !BUILDING.get()) {
         if (ArenaShape.at(pos, BossRush.origin(BossRush.slotOf(pos))) != null) {
            return false;
         } else if (state.hasBlockEntity()) {
            return false;
         } else {
            return !state.is(Blocks.OBSIDIAN) || obsidilithFighting(level, BossRush.slotOf(pos));
         }
      } else {
         return true;
      }
   }

   private static boolean obsidilithFighting(Level level, int slot) {
      if (!ForgeRegistries.ENTITY_TYPES.containsKey(OBSIDILITH)) {
         return false;
      } else {
         EntityType<?> type = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(OBSIDILITH);
         return !level.getEntities((Entity)null, BossRush.bounds(slot), (e) -> {
            if (e.getType() == type && e instanceof LivingEntity living) {
               if (living.isAlive() && !living.isDeadOrDying()) {
                  return true;
               }
            }

            return false;
         }).isEmpty();
      }
   }

   public static boolean isObsidilithRune(BlockState state) {
      return OBSIDILITH_RUNE.equals(ForgeRegistries.BLOCKS.getKey(state.getBlock()));
   }

   public static boolean playerMayBreak(BlockPos pos, BlockState state) {
      return isObsidilithRune(state) && ArenaShape.at(pos, BossRush.origin(BossRush.slotOf(pos))) == null;
   }

   public static void clearObsidilithBlocks(ServerLevel level, int slot) {
      BlockPos origin = BossRush.origin(slot);
      BlockState air = Blocks.AIR.defaultBlockState();
      BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

      for(int dy = -4; dy <= 65; ++dy) {
         for(int dz = -38; dz <= 38; ++dz) {
            for(int dx = -38; dx <= 38; ++dx) {
               if (ArenaShape.at(dx, dy, dz) == null) {
                  pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                  BlockState state = level.getBlockState(pos);
                  if (state.is(Blocks.OBSIDIAN) || isObsidilithRune(state)) {
                     level.setBlock(pos, air, 3);
                  }
               }
            }
         }
      }

   }

   public static void place(ServerLevel level, BlockPos pos, BlockState state) {
      BUILDING.set(true);

      try {
         level.setBlock(pos, state, 3);
      } finally {
         BUILDING.set(false);
      }

   }

   public static void build(ServerLevel level, int slot) {
      BlockPos origin = BossRush.origin(slot);
      BlockState air = Blocks.AIR.defaultBlockState();
      BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
      BUILDING.set(true);

      try {
         for(int dy = -4; dy <= 65; ++dy) {
            for(int dz = -38; dz <= 38; ++dz) {
               for(int dx = -38; dx <= 38; ++dx) {
                  BlockState want = ArenaShape.at(dx, dy, dz);
                  if (want == null) {
                     want = air;
                  }

                  pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                  if (level.getBlockState(pos) != want) {
                     level.setBlock(pos, want, 18);
                  }
               }
            }
         }
      } finally {
         BUILDING.set(false);
      }

   }

   public static void clearEntities(ServerLevel level, int slot) {
      for(Entity e : level.getEntities((Entity)null, BossRush.bounds(slot).inflate(8.0D), (ex) -> !(ex instanceof Player))) {
         e.discard();
      }

   }

   private ArenaGuard() {
   }
}
