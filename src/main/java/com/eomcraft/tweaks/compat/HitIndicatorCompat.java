package com.eomcraft.tweaks.compat;

import com.eomcraft.tweaks.ParryConfig;
import com.misanthropy.hit_indicator.api.HitIndicatorApi;
import com.misanthropy.hit_indicator.api.HitIndicatorApi.HeavyKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

public final class HitIndicatorCompat {
   public static final String MOD_ID = "hit_indicator";
   private static final boolean LOADED = ModList.get().isLoaded("hit_indicator");

   public static boolean unparryable(ServerPlayer player) {
      return LOADED && ParryConfig.HIT_INDICATOR_COLORS.get() && HitIndicatorCompat.Api.delivering(player) == 1;
   }

   public static boolean undodgeable(ServerPlayer player) {
      return LOADED && ParryConfig.HIT_INDICATOR_COLORS.get() && HitIndicatorCompat.Api.delivering(player) == 2;
   }

   private HitIndicatorCompat() {
   }

   private static final class Api {
      static int delivering(ServerPlayer player) {
         HitIndicatorApi.HeavyKind kind = HitIndicatorApi.getDeliveringHeavy(player);
         if (kind == null) {
            return 0;
         } else {
            return kind == HeavyKind.SURE_HIT ? 2 : 1;
         }
      }
   }
}
