package com.eomcraft.tweaks.bossrush;

import com.eomcraft.tweaks.ParryConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;

public class BossRushTicketItem extends Item {
    private static final int USE_TICKS = 100;

    public BossRushTicketItem(Properties properties) {
        super(properties);
    }

    private static boolean spellEngine() {
        return ModList.get().isLoaded("spell_engine");
    }

    public boolean isFoil(ItemStack stack) {
        return true;
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (spellEngine()) {
            return InteractionResultHolder.pass(stack);
        }

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            Component reason = BossRushManager.cannotStart(serverPlayer);
            if (reason != null) {
                serverPlayer.displayClientMessage(reason.copy().withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }
        }

        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    public int getUseDuration(ItemStack stack) {
        return spellEngine() ? 0 : 100;
    }

    public UseAnim getUseAnimation(ItemStack stack) {
        return spellEngine() ? UseAnim.NONE : UseAnim.BOW;
    }

    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level instanceof ServerLevel server && remaining % 2 == 0) {
            double progress = 1.0 - remaining / 100.0;
            double angle = remaining * 0.45;

            for (int i = 0; i < 3; i++) {
                double a = angle + i * (Math.PI * 2.0 / 3.0);
                double r = 1.2 - progress * 0.5;
                server.sendParticles(
                    ParticleTypes.REVERSE_PORTAL,
                    entity.getX() + Math.cos(a) * r,
                    entity.getY() + 0.1 + progress * 1.8,
                    entity.getZ() + Math.sin(a) * r,
                    2,
                    0.05,
                    0.05,
                    0.05,
                    0.02
                );
            }

            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, entity.getX(), entity.getY() + 0.1, entity.getZ(), 2, 0.6, 0.0, 0.6, 0.01);
        }
    }

    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            enter(player, stack);
        }

        return stack;
    }

    public static boolean enterFromCast(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof BossRushTicketItem) {
                return enter(player, stack);
            }
        }

        return false;
    }

    private static boolean enter(ServerPlayer player, ItemStack stack) {
        Component reason = BossRushManager.cannotStart(player);
        if (reason != null) {
            player.displayClientMessage(reason.copy().withStyle(ChatFormatting.RED), true);
            return false;
        }

        if (!BossRushManager.start(player)) {
            return false;
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        return true;
    }

    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        int minutes;
        try {
            minutes = (Integer)ParryConfig.BOSS_RUSH_TIME_LIMIT.get() / 60;
        } catch (IllegalStateException notLoaded) {
            minutes = 15;
        }

        tooltip.add(Component.translatable("item.eomcraft_tweaks.boss_rush_ticket.desc", new Object[]{minutes}).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.eomcraft_tweaks.boss_rush_ticket.hold").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.eomcraft_tweaks.boss_rush_ticket.desc2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
