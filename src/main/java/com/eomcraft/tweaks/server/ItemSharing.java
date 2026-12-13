package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "eomcraft_tweaks")
public final class ItemSharing {
    private static final long SHARE_TIMEOUT_MS = 600000L;
    private static final long RANGE_TIMEOUT_MS = 10000L;
    private static final Map<UUID, ItemSharing.Pending> PENDING = new ConcurrentHashMap<>();

    public static boolean enabled() {
        try {
            return (Boolean)ParryConfig.CHAT_ITEM_SHARING.get();
        } catch (IllegalStateException notLoaded) {
            return (Boolean)ParryConfig.CHAT_ITEM_SHARING.getDefault();
        }
    }

    public static void onShare(ServerPlayer player, int containerId, int slot, ItemStack clientStack) {
        if (enabled()) {
            ItemStack stack = ItemStack.EMPTY;
            if (player.isCreative()) {
                stack = clientStack;
            } else {
                AbstractContainerMenu menu = player.containerMenu;
                if (menu.containerId == containerId && slot >= 0 && slot < menu.slots.size()) {
                    stack = menu.getSlot(slot).getItem();
                }
            }

            if (!stack.isEmpty()) {
                ItemSharing.Pending pending = new ItemSharing.Pending();
                pending.stack = stack.copy();
                pending.sharedAt = System.currentTimeMillis();
                PENDING.put(player.getUUID(), pending);
            }
        }
    }

    public static void onRange(ServerPlayer player, int start, int end) {
        ItemSharing.Pending pending = PENDING.get(player.getUUID());
        if (pending != null && start >= 0 && end > start) {
            pending.start = start;
            pending.end = end;
            pending.rangeAt = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ItemSharing.Pending pending = PENDING.get(event.getPlayer().getUUID());
        if (pending != null && pending.start >= 0) {
            PENDING.remove(event.getPlayer().getUUID());
            long now = System.currentTimeMillis();
            String raw = event.getRawText();
            if (enabled() && now - pending.sharedAt <= 600000L && now - pending.rangeAt <= 10000L && pending.end <= raw.length()) {
                event.setMessage(
                    Component.empty()
                        .append(Component.literal(raw.substring(0, pending.start)))
                        .append(pending.stack.getDisplayName())
                        .append(Component.literal(raw.substring(pending.end)))
                );
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
    }

    private ItemSharing() {
    }

    private static final class Pending {
        ItemStack stack;
        long sharedAt;
        int start = -1;
        int end = -1;
        long rangeAt;
    }
}
