package com.eomcraft.tweaks;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** eomcraft_tweaks attributes (players only). */
public final class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(ForgeRegistries.ATTRIBUTES, "eomcraft_tweaks");

    /**
     * Chance (0~1, 1 = always) that a shot from any bow / crossbow does not use up a plain arrow (minecraft:arrow only;
     * tipped, spectral and modded arrows are still used). At 1, shooting works with no arrows at all.
     * See server.InfinityArrows.
     */
    public static final RegistryObject<Attribute> INFINITY_ARROW = ATTRIBUTES.register(
        "infinity_arrow", () -> new RangedAttribute("attribute.name.eomcraft_tweaks.infinity_arrow", 0.0, 0.0, 1.0).setSyncable(true)
    );

    /**
     * How much of the movement slowdown while drawing a bow / charging a crossbow is removed (0~1). 0 = vanilla
     * (20% speed), 1 = no slowdown at all (sprinting allowed too). See mixin.LocalPlayerDrawMovementMixin.
     */
    public static final RegistryObject<Attribute> DRAW_MOVEMENT = ATTRIBUTES.register(
        "draw_movement", () -> new RangedAttribute("attribute.name.eomcraft_tweaks.draw_movement", 0.0, 0.0, 1.0).setSyncable(true)
    );

    private ModAttributes() {
    }

    public static void onEntityAttributes(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, INFINITY_ARROW.get());
        event.add(EntityType.PLAYER, DRAW_MOVEMENT.get());
    }

    public static double value(Player player, RegistryObject<Attribute> attribute) {
        var instance = player.getAttribute(attribute.get());
        return instance == null ? 0.0 : instance.getValue();
    }
}
