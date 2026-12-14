package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.VillagerTalkPackets;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.item.NameTagItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.util.RandomSource;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

/**
 * 주민/떠돌이 상인을 우클릭하면 바로 거래창 대신 Saint's Dragons 스타일 대화창을 띄운다.
 * 대화창에서 "거래하자"를 고르면 원래 거래창이 열린다.
 * 웅크리기 + 우클릭, 이름표·끈·스폰알을 든 상태는 바닐라 동작 그대로 둔다.
 */
@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE)
public final class VillagerTalk {
    public static final int CHOICE_TRADE = 0;
    public static final int CHOICE_LEAVE = 1;
    private static final double MAX_DISTANCE_SQR = 8.0 * 8.0;

    private static final int GENERIC_LINES = 5;
    private static final int PROFESSION_LINES = 2;
    private static final Map<String, Integer> GROUP_LINES = Map.of(
        "baby", 3,
        "nitwit", 3,
        "jobless", 2,
        "wandering", 3
    );

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof AbstractVillager villager) || !shouldIntercept(event.getEntity(), villager)) {
            return;
        }

        // 양쪽(클라/서버)에서 똑같이 취소해야 손 흔들기·오프핸드 처리가 어긋나지 않는다.
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        open(player, villager);
    }

    private static boolean shouldIntercept(Player player, AbstractVillager villager) {
        if (player.isSecondaryUseActive() || !villager.isAlive() || villager.isSleeping()) {
            return false;
        }

        if (!(villager instanceof Villager) && !(villager instanceof WanderingTrader)) {
            return false;
        }

        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof NameTagItem || stack.getItem() instanceof LeadItem || stack.getItem() instanceof SpawnEggItem) {
                return false;
            }
        }

        return true;
    }

    private static void open(ServerPlayer player, AbstractVillager villager) {
        RandomSource random = villager.getRandom();
        String group;
        boolean canTrade;
        if (villager instanceof Villager v) {
            VillagerProfession profession = v.getVillagerData().getProfession();
            if (v.isBaby()) {
                group = "baby";
                canTrade = false;
            } else if (profession == VillagerProfession.NITWIT) {
                group = "nitwit";
                canTrade = false;
            } else if (profession == VillagerProfession.NONE) {
                group = "jobless";
                canTrade = false;
            } else {
                group = random.nextBoolean() ? profession.name() : "generic";
                canTrade = true;
            }
        } else {
            group = "wandering";
            canTrade = true;
        }

        int lines = group.equals("generic") ? GENERIC_LINES : GROUP_LINES.getOrDefault(group, PROFESSION_LINES);
        Component text = Component.translatable("dialogue.eomcraft_tweaks.villager." + group + "." + (random.nextInt(lines) + 1));

        villager.getLookControl().setLookAt(player);
        villager.playAmbientSound();
        ParryNetwork.sendTo(player, new VillagerTalkPackets.Open(villager.getId(), villager.getDisplayName(), text, canTrade));
    }

    public static void handleChoice(ServerPlayer player, int entityId, int choice) {
        if (choice != CHOICE_TRADE) {
            return;
        }

        Entity entity = player.level().getEntity(entityId);
        if (!(entity instanceof AbstractVillager villager) || !villager.isAlive() || player.distanceToSqr(villager) > MAX_DISTANCE_SQR) {
            return;
        }

        // Entity.interact는 Forge 상호작용 이벤트(Player.interactOn에서 발생)를 거치지 않으므로 대화창이 다시 뜨지 않고 바로 거래창이 열린다.
        villager.interact(player, InteractionHand.MAIN_HAND);
    }

    private VillagerTalk() {
    }
}
