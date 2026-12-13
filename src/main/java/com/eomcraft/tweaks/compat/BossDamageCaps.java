package com.eomcraft.tweaks.compat;

import com.eomcraft.tweaks.ParryConfig;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

public final class BossDamageCaps {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final String ROARING_CAP = "net.mcreator.roaring.procedures.RoaringKnightDamageCapProcedure";

   public static void apply() {
      if (ParryConfig.BOSS_NO_DAMAGE_CAP.get() && ModList.get().isLoaded("roaring")) {
         try {
            MinecraftForge.EVENT_BUS.unregister(Class.forName("net.mcreator.roaring.procedures.RoaringKnightDamageCapProcedure"));
            LOGGER.info("Roaring Knight damage cap removed");
         } catch (ClassNotFoundException var1) {
            LOGGER.warn("Roaring Knight damage cap not found ({}), left as is", "net.mcreator.roaring.procedures.RoaringKnightDamageCapProcedure");
         }

      }
   }

   private BossDamageCaps() {
   }
}
