package com.eomcraft.tweaks.compat;

import com.eomcraft.tweaks.ParryConfig;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class PhotonFx {
   private static Field fxField;
   private static Method locationMethod;
   private static boolean broken;

   public static boolean blocked(Object effect) {
      if (!broken && ParryConfig.SPEC.isLoaded()) {
         String namespace = namespace(effect);
         if (namespace == null) {
            return false;
         } else {
            return namespace.equals("brutality") && ParryConfig.DISABLE_BRUTALITY_FX.get() ? true : ((List)ParryConfig.DISABLED_FX_NAMESPACES.get()).contains(namespace);
         }
      } else {
         return false;
      }
   }

   private static String namespace(Object effect) {
      try {
         if (fxField == null) {
            fxField = effect.getClass().getField("fx");
         }

         Object fx = fxField.get(effect);
         if (fx == null) {
            return null;
         } else {
            if (locationMethod == null) {
               locationMethod = fx.getClass().getMethod("getFxLocation");
            }

            Object location = locationMethod.invoke(fx);
            String var10000;
            if (location instanceof ResourceLocation) {
               ResourceLocation id = (ResourceLocation)location;
               var10000 = id.getNamespace();
            } else {
               var10000 = null;
            }

            return var10000;
         }
      } catch (RuntimeException | ReflectiveOperationException var4) {
         broken = true;
         return null;
      }
   }

   private PhotonFx() {
   }
}
