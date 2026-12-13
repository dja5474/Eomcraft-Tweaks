package com.eomcraft.tweaks.bossrush;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class ArenaShape {
   public static final double RADIUS = 35.5D;
   private static final int REACH = 36;
   public static final int WALL_HEIGHT = 64;
   public static final int MIN_XZ = -38;
   public static final int MAX_XZ = 38;
   public static final int MIN_Y = -4;
   public static final int MAX_Y = 65;
   private static final int SIZE_XZ = 77;
   private static final int SIZE_Y = 70;
   private static final int SPIKES = 40;
   private static final double BARRIER_OUTER = 37.1D;
   private static BlockState[] shape;

   public static BlockState at(int dx, int dy, int dz) {
      return dx >= -38 && dx <= 38 && dz >= -38 && dz <= 38 && dy >= -4 && dy <= 65 ? shape()[index(dx, dy, dz)] : null;
   }

   public static BlockState at(BlockPos pos, BlockPos origin) {
      return at(pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
   }

   private static int index(int dx, int dy, int dz) {
      return ((dy - -4) * 77 + (dz - -38)) * 77 + (dx - -38);
   }

   private static synchronized BlockState[] shape() {
      if (shape == null) {
         BlockState[] s = new BlockState[415030];

         for(int dy = -4; dy <= 65; ++dy) {
            for(int dz = -38; dz <= 38; ++dz) {
               for(int dx = -38; dx <= 38; ++dx) {
                  s[index(dx, dy, dz)] = compute(dx, dy, dz);
               }
            }
         }

         shape = s;
      }

      return shape;
   }

   private static double radius(int dx, int dz) {
      double x = (double)dx;
      double z = (double)dz;
      return Math.sqrt(x * x + z * z);
   }

   private static BlockState compute(int dx, int dy, int dz) {
      double r = radius(dx, dz);
      if (dy == 64 && r <= 37.1D) {
         return Blocks.BARRIER.defaultBlockState();
      } else if (r > 35.5D && r <= 37.1D && dy >= -3 && dy < 64) {
         return Blocks.BARRIER.defaultBlockState();
      } else if (r > 35.5D) {
         return null;
      } else if (dy == -1) {
         return floor(dx, dz, r);
      } else if (dy != -2 && dy != -3) {
         if (dy < -3) {
            return null;
         } else {
            BlockState spike = spike(dx, dy, dz, r);
            if (spike != null) {
               return spike;
            } else if (r >= 33.0D && dy <= 1) {
               return dy == 0 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
            } else {
               return (dy != 5 || Math.floorMod(dx, 8) != 4 || Math.floorMod(dz, 8) != 4 || !(r < 31.5D)) && (dy != 16 || Math.floorMod(dx, 12) != 6 || Math.floorMod(dz, 12) != 6 || !(r < 29.5D)) ? null : (BlockState)Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13);
            }
         }
      } else {
         return Blocks.BLACKSTONE.defaultBlockState();
      }
   }

   private static BlockState floor(int dx, int dz, double r) {
      if (r < 2.5D) {
         return Blocks.CRYING_OBSIDIAN.defaultBlockState();
      } else if (r < 4.5D) {
         return Blocks.OBSIDIAN.defaultBlockState();
      } else if (r >= 29.5D) {
         return (hash(dx, dz, 1) % 5 == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES).defaultBlockState();
      } else if (!(Math.abs(r - 12.0D) < 0.55D) && !(Math.abs(r - 22.0D) < 0.55D)) {
         if (Math.abs(r - 5.0D) < 0.55D) {
            return Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
         } else {
            double x = (double)dx;
            double z = (double)dz;

            for(int i = 0; i < 4; ++i) {
               double a = 0.7853981633974483D * (double)i;
               double distance = Math.abs(x * Math.sin(a) - z * Math.cos(a));
               if (distance < 0.55D) {
                  return Blocks.DEEPSLATE_TILES.defaultBlockState();
               }
            }

            return (hash(dx, dz, 2) % 6 == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState();
         }
      } else {
         return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
      }
   }

   private static BlockState spike(int dx, int dy, int dz, double r) {
      if (!(r < 24.5D) && dy >= 0) {
         double x = (double)dx;
         double y = (double)dy + 0.5D;
         double z = (double)dz;

         for(int i = 0; i < 40; ++i) {
            boolean tall = i % 2 == 0;
            int height = tall ? 16 + hash(i, 0, 3) % 9 : 8 + hash(i, 0, 4) % 6;
            if (!(y > (double)height)) {
               double base = tall ? 2.7D : 2.1D;
               double t = y / (double)height;
               double width = base * (1.0D - t);
               if (!(width < 0.35D)) {
                  double angle = 6.283185307179586D * (double)i / 40.0D + (double)(hash(i, 0, 5) % 7 - 3) * 0.01D;
                  double reach = 33.7D - t * t * (tall ? 7.0D : 4.0D);
                  double cx = Math.cos(angle) * reach;
                  double cz = Math.sin(angle) * reach;
                  double ox = x - cx;
                  double oz = z - cz;
                  if (!(ox * ox + oz * oz > width * width)) {
                     if (t > 0.78D) {
                        return Blocks.OBSIDIAN.defaultBlockState();
                     }

                     if (t > 0.4D) {
                        return (BlockState)Blocks.POLISHED_BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Y);
                     }

                     return (hash(dx * 31 + dy, dz, 6) % 9 == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.BLACKSTONE).defaultBlockState();
                  }
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static int hash(int a, int b, int salt) {
      int h = a * 73856093 ^ b * 19349663 ^ salt * 83492791;
      h ^= h >>> 13;
      h *= 1540483477;
      h ^= h >>> 15;
      return h & 2147483647;
   }

   private ArenaShape() {
   }
}
