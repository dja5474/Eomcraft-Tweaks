package com.eomcraft.tweaks.level;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class StatResetScrollItem extends Item {
    public StatResetScrollItem(Properties properties) {
        super(properties);
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            if (PlayerLevels.spentPoints(serverPlayer) <= 0) {
                serverPlayer.displayClientMessage(Component.translatable("message.eomcraft_tweaks.stats_reset_nothing").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }

            PlayerLevels.resetStats(serverPlayer);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            serverPlayer.displayClientMessage(
                Component.translatable("message.eomcraft_tweaks.stats_reset_scroll", new Object[]{PlayerLevels.unspentPoints(serverPlayer)})
                    .withStyle(ChatFormatting.GOLD),
                true
            );
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }

            return InteractionResultHolder.consume(stack);
        } else {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
    }

    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.eomcraft_tweaks.stat_reset_scroll.desc").withStyle(ChatFormatting.GRAY));
    }
}
