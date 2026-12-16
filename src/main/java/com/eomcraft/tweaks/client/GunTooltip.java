package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.server.GunDamage;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** 원거리 피해 줄 아래에, 산탄총은 탄환 수를, 연사 총은 추가 피해가 3분의 1만 적용된다는 것을 적는다. */
@EventBusSubscriber(modid = "eomcraft_tweaks", value = Dist.CLIENT)
public final class GunTooltip {
    private GunTooltip() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {
        GunDamage.Gun gun = GunDamage.gun(event.getItemStack().getItem());
        if (gun == null) {
            return;
        }
        Component note;
        if (gun.pellets() > 1) {
            note = Component.translatable("tooltip.eomcraft_tweaks.gun_pellets", gun.pellets());
        } else if (GunDamage.isRapid(gun)) {
            note = Component.translatable("tooltip.eomcraft_tweaks.gun_rapid");
        } else {
            return;
        }
        List<Component> lines = event.getToolTip();
        for (int i = 0; i < lines.size(); i++) {
            if (mentionsDamage(lines.get(i))) {
                lines.add(i + 1, Component.literal(" ").append(note).withStyle(ChatFormatting.GRAY));
                return;
            }
        }
    }

    private static boolean mentionsDamage(Component line) {
        if (line.getContents() instanceof TranslatableContents t) {
            if (t.getKey().equals("attribute.name.ranged_weapon.damage")) {
                return true;
            }
            for (Object arg : t.getArgs()) {
                if (arg instanceof Component c && mentionsDamage(c)) {
                    return true;
                }
            }
        }
        return line.getSiblings().stream().anyMatch(GunTooltip::mentionsDamage);
    }
}
