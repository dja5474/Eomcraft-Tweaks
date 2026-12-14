package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.VillagerTalkPackets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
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

    /** 대화 중에는 이동 속도를 0으로 만든다(다른 AI가 걷게 해도 제자리에 있음). */
    private static final UUID FREEZE_ID = UUID.fromString("6c1f2d0e-7b3a-4f59-9a21-3e8c5d7b1a44");
    /** 대화가 비정상적으로 남지 않도록 최대 5분 뒤에는 풀어 준다. */
    private static final int MAX_TALK_TICKS = 20 * 60 * 5;
    /** 대화 중인 플레이어 → 상대 주민. */
    private static final Map<UUID, Talk> TALKS = new HashMap<>();

    private record Talk(AbstractVillager villager, long startTick) {
    }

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

        // 다른 플레이어와 거래·대화 중인 주민은 바닐라에 맡긴다(서버만 알 수 있음).
        if (!villager.level().isClientSide && villager.isTrading()) {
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

        startTalk(player, villager);
        villager.playAmbientSound();
        ParryNetwork.sendTo(player, new VillagerTalkPackets.Open(villager.getId(), villager.getDisplayName(), text, canTrade));
    }

    public static void handleChoice(ServerPlayer player, int entityId, int choice) {
        Talk talk = TALKS.get(player.getUUID());
        if (talk != null && talk.villager.getId() == entityId) {
            endTalk(player.getUUID());
        }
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

    // ---- 대화 중 주민 붙잡아 두기

    private static void startTalk(ServerPlayer player, AbstractVillager villager) {
        endTalk(player.getUUID());
        // 바닐라 "거래 중" 상태: 주민 AI가 플레이어를 쳐다보고, 다른 플레이어가 끼어들지 못한다.
        villager.setTradingPlayer(player);
        villager.getNavigation().stop();
        villager.getLookControl().setLookAt(player);
        AttributeInstance speed = villager.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(FREEZE_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(FREEZE_ID, "Villager talk freeze", -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        TALKS.put(player.getUUID(), new Talk(villager, player.serverLevel().getGameTime()));
    }

    private static void endTalk(UUID playerId) {
        Talk talk = TALKS.remove(playerId);
        if (talk == null) {
            return;
        }

        AbstractVillager villager = talk.villager;
        AttributeInstance speed = villager.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(FREEZE_ID);
        }
        Player trading = villager.getTradingPlayer();
        if (trading != null && trading.getUUID().equals(playerId) && !(trading.containerMenu instanceof MerchantMenu)) {
            villager.setTradingPlayer(null);
        }
    }

    /** 주민이 매 틱 AI보다 먼저 플레이어 쪽을 보게 하고, 대화가 끝났어야 하는 상황이면 풀어 준다. */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (TALKS.isEmpty() || !(event.getEntity() instanceof AbstractVillager villager) || villager.level().isClientSide) {
            return;
        }

        Player trading = villager.getTradingPlayer();
        if (trading instanceof ServerPlayer player) {
            Talk talk = TALKS.get(player.getUUID());
            if (talk != null && talk.villager == villager) {
                villager.getNavigation().stop();
                villager.getLookControl().setLookAt(player);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TALKS.isEmpty()) {
            return;
        }

        List<UUID> ended = new ArrayList<>();
        for (Map.Entry<UUID, Talk> entry : TALKS.entrySet()) {
            AbstractVillager villager = entry.getValue().villager;
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            boolean over = player == null
                || !player.isAlive()
                || !villager.isAlive()
                || villager.isRemoved()
                || player.level() != villager.level()
                || player.distanceToSqr(villager) > MAX_DISTANCE_SQR
                || villager.hurtTime > 0
                || villager.getTradingPlayer() != player
                || villager.level().getGameTime() - entry.getValue().startTick > MAX_TALK_TICKS;
            if (over) {
                ended.add(entry.getKey());
            }
        }
        ended.forEach(VillagerTalk::endTalk);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        endTalk(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TALKS.clear();
    }

    private VillagerTalk() {
    }
}
