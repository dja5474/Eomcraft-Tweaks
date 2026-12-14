package com.eomcraft.tweaks.client;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.trading.Merchant;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 거래 가능한 개체(주민, 떠돌이 상인, 다른 모드의 상인 등 바닐라 Merchant를 쓰는 모든 개체)를 우클릭해서
 * 실제로 거래창이 열릴 때만, 그 거래창 대신 대화창을 먼저 보여 준다.
 * 거래 조건은 각 모드의 원래 우클릭 처리에 그대로 맡기므로 "거래 가능한 상태일 때만" 대화창이 뜬다.
 */
@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE, value = Dist.CLIENT)
public final class MerchantDialogue {
    /** 우클릭 뒤 이 시간(틱) 안에 열린 거래창만 그 개체의 것으로 본다. */
    private static final long WINDOW_TICKS = 40L;
    /** 자체 대화 시스템이 있는 개체는 건드리지 않는다. */
    private static final Set<String> OWN_DIALOGUE_MODS = Set.of("saintsdragons");
    private static final Set<ResourceLocation> OWN_DIALOGUE_TYPES = Set.of(
        new ResourceLocation("bielgg_spells", "mae"),
        new ResourceLocation("bielgg_spells", "shada"),
        new ResourceLocation("bielgg_spells", "game_master")
    );
    private static final String VILLAGER = "dialogue.eomcraft_tweaks.villager.";
    private static final String MERCHANT = "dialogue.eomcraft_tweaks.merchant.";
    /** 대사 키 접두어 → 대사 개수(언어 파일 기준). */
    private static final Object2IntOpenHashMap<String> LINE_COUNTS = new Object2IntOpenHashMap<>();

    private static int lastTarget = -1;
    private static long lastTargetTime;

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide || !(event.getTarget() instanceof Merchant)) {
            return;
        }
        // 웅크리고 우클릭하면 대화 없이 바로 거래창
        if (event.getEntity().isSecondaryUseActive()) {
            lastTarget = -1;
            return;
        }
        lastTarget = event.getTarget().getId();
        lastTargetTime = event.getLevel().getGameTime();
    }

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        // 다른 화면(다른 모드의 대화창 등)에서 열린 거래창이나, 대화창에서 "거래하자"로 넘어가는 경우는 그대로 둔다.
        if (!(event.getNewScreen() instanceof MerchantScreen trade) || event.getCurrentScreen() != null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        int target = lastTarget;
        lastTarget = -1;
        if (mc.level == null || target < 0 || mc.level.getGameTime() - lastTargetTime > WINDOW_TICKS) {
            return;
        }

        Entity entity = mc.level.getEntity(target);
        if (entity == null || !(entity instanceof Merchant) || hasOwnDialogue(entity)) {
            return;
        }

        event.setNewScreen(new VillagerDialogueScreen(entity, trade, line(entity)));
    }

    private static boolean hasOwnDialogue(Entity entity) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id == null || OWN_DIALOGUE_MODS.contains(id.getNamespace()) || OWN_DIALOGUE_TYPES.contains(id);
    }

    /** 개체에 맞는 대사 하나. 언어 파일에 있는 묶음 중 가장 구체적인 것을 고른다. */
    private static Component line(Entity entity) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        String path = id == null ? "" : id.getPath();
        String[] prefixes;
        if (entity instanceof Villager villager) {
            String profession = villager.getVillagerData().getProfession().name();
            prefixes = random.nextBoolean()
                ? new String[]{VILLAGER + profession, VILLAGER + "generic"}
                : new String[]{VILLAGER + "generic"};
        } else if (path.startsWith("fading_mage")) {
            prefixes = new String[]{MERCHANT + "fading_mage"};
        } else if (entity instanceof WanderingTrader) {
            prefixes = new String[]{MERCHANT + path, VILLAGER + "wandering"};
        } else {
            prefixes = new String[]{MERCHANT + path, MERCHANT + "merchant"};
        }

        for (String prefix : prefixes) {
            int count = lineCount(prefix);
            if (count > 0) {
                return Component.translatable(prefix + "." + (random.nextInt(count) + 1));
            }
        }
        return Component.translatable(MERCHANT + "merchant.1");
    }

    private static int lineCount(String prefix) {
        if (!LINE_COUNTS.containsKey(prefix)) {
            Language language = Language.getInstance();
            int count = 0;
            while (language.has(prefix + "." + (count + 1))) {
                count++;
            }
            LINE_COUNTS.put(prefix, count);
        }
        return LINE_COUNTS.getInt(prefix);
    }

    @SubscribeEvent
    public static void onLogout(LoggingOut event) {
        lastTarget = -1;
        // 언어를 바꿨을 수 있으므로 다시 센다.
        LINE_COUNTS.clear();
    }

    private MerchantDialogue() {
    }
}
