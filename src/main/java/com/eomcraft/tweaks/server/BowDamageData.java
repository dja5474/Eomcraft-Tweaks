package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.network.BowDamagePackets;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

/**
 * Per-bow damage from datapacks: {@code data/<namespace>/bow_damage/<name>.json}
 * <pre>
 * {
 *   "minecraft:bow": 6,
 *   "too_many_bows:dark_bow": 20,
 *   "#forge:tools/bows": 7
 * }
 * </pre>
 * The value replaces the bow's own {@code ranged_weapon:damage} (its base ADDITION modifier) in main hand and off hand,
 * so the tooltip, refining %, level-up stat and BowDamage all use it. Item ids win over tags; for the same key, packs
 * loaded later override earlier ones. Synced to clients so tooltips match. Terramity guns work the same way and fall back
 * to the defaults in GunDamage when no datapack lists them.
 */
@EventBusSubscriber(modid = "eomcraft_tweaks")
public final class BowDamageData extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation DAMAGE_ATTR = new ResourceLocation("ranged_weapon", "damage");
    private static final UUID FALLBACK_ID = UUID.fromString("5c0b3f1e-7a2d-4e9b-9c41-000000000001");

    /** Raw "key -> damage" (key = item id or #tag), as loaded or as received from the server. */
    private static volatile Map<String, Double> raw = Map.of();
    private static final Map<Item, Optional<Double>> CACHE = new ConcurrentHashMap<>();

    private BowDamageData() {
        super(new Gson(), "bow_damage");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new BowDamageData());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Double> values = new LinkedHashMap<>();
        for (Entry<ResourceLocation, JsonElement> file : files.entrySet()) {
            if (!file.getValue().isJsonObject()) {
                LOGGER.warn("Bow damage: {} is not a JSON object, skipped", file.getKey());
                continue;
            }
            JsonObject obj = file.getValue().getAsJsonObject();
            for (Entry<String, JsonElement> e : obj.entrySet()) {
                try {
                    values.put(e.getKey().trim(), e.getValue().getAsDouble());
                } catch (RuntimeException ex) {
                    LOGGER.warn("Bow damage: {} -> '{}' is not a number, skipped", file.getKey(), e.getKey());
                }
            }
        }
        set(values);
        LOGGER.info("Bow damage: {} entries loaded", values.size());
    }

    /** Also used by the client when the server sends its table. */
    public static void set(Map<String, Double> values) {
        raw = Map.copyOf(values);
        CACHE.clear();
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        CACHE.clear();
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        BowDamagePackets.Sync msg = new BowDamagePackets.Sync(raw);
        if (event.getPlayer() != null) {
            ParryNetwork.sendTo(event.getPlayer(), msg);
        } else {
            ParryNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), msg);
        }
    }

    public static Optional<Double> damageFor(Item item) {
        return CACHE.computeIfAbsent(item, BowDamageData::resolve);
    }

    private static Optional<Double> resolve(Item item) {
        Map<String, Double> table = raw;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id != null && table.containsKey(id.toString())) {
            return Optional.of(table.get(id.toString()));
        }
        Double tagged = null;
        for (Entry<String, Double> e : table.entrySet()) {
            String key = e.getKey();
            if (key.startsWith("#")) {
                ResourceLocation tagId = ResourceLocation.tryParse(key.substring(1));
                if (tagId != null && item.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, tagId))) {
                    tagged = e.getValue(); // later entries win
                }
            }
        }
        if (tagged != null) {
            return Optional.of(tagged);
        }
        GunDamage.Gun gun = GunDamage.gun(item);
        return gun == null ? Optional.empty() : Optional.of(gun.damage());
    }

    /** HIGH: before refining (LOW) scales the bow's damage by %. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlot.MAINHAND && event.getSlotType() != EquipmentSlot.OFFHAND) {
            return;
        }
        ItemStack stack = event.getItemStack();
        boolean gun = GunDamage.gun(stack.getItem()) != null;
        if (gun && event.getSlotType() == EquipmentSlot.OFFHAND) {
            return; // a gun fired from the off hand works out its own damage (GunDamage)
        }
        Optional<Double> damage = damageFor(stack.getItem());
        if (damage.isEmpty()) {
            return;
        }
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(DAMAGE_ATTR);
        if (attribute == null) {
            return;
        }
        // Replace the item's own base damage (its default ADDITION modifiers); keep anything other mods added.
        UUID id = null;
        List<AttributeModifier> base = new ArrayList<>();
        for (AttributeModifier m : event.getOriginalModifiers().get(attribute)) {
            if (m.getOperation() == Operation.ADDITION) {
                base.add(m);
            }
        }
        for (AttributeModifier m : base) {
            if (id == null) {
                id = m.getId(); // reuse Ranged Weapon API's id so its tooltip shows it as the bow's base stat
            }
            event.removeModifier(attribute, m);
        }
        if (id == null) {
            id = gun ? GunDamage.BASE_DAMAGE_ID : FALLBACK_ID;
        }
        event.addModifier(attribute, new AttributeModifier(id, "Bow damage (datapack)", damage.get(), Operation.ADDITION));
    }
}
