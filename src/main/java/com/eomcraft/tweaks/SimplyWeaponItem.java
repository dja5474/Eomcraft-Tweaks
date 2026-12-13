package com.eomcraft.tweaks;

import com.eomcraft.tweaks.compat.SimplySwordsImplicits;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Stone / emerald versions of Simply Swords' weapon types. With Simply Swords 1.70+ they get the weapon type's
 * implicit (rolled when the weapon is in an inventory, shown in the tooltip), like Simply Swords' own weapons.
 */
public class SimplyWeaponItem extends SwordItem {
    public final ParryItems.WeaponType type;

    public SimplyWeaponItem(Tier tier, ParryItems.WeaponType type, Properties properties) {
        super(tier, type.damage, type.speed, properties);
        this.type = type;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!level.isClientSide) {
            SimplySwordsImplicits.roll(stack);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        SimplySwordsImplicits.appendTooltip(stack, tooltip);
    }
}
