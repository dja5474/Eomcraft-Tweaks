package com.eomcraft.tweaks.server;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Terramity 총기의 피해를 ranged_weapon:damage 로 통일한다.
 *
 * <p>총마다 기본 피해({@link Gun#damage})가 속성으로 붙고(BowDamageData), 탄환은 쏘는 순간의 속성값으로 때린다.
 * Terramity 가 탄환마다 주는 배율(첫 발 1.5배, Sharper Rounds 등)은 그대로 곱해진다.
 * 산탄총의 속성값은 한 번 쏠 때의 전체 피해이고 탄환 수로 나눈다. 폭발탄은 폭발 피해가 속성값이다.
 * 연사 총은 총 자체 피해에 더해진 보너스의 3분의 1만 받는다.
 */
@EventBusSubscriber(modid = "eomcraft_tweaks")
public final class GunDamage {
    private static final String NAMESPACE = "terramity";
    private static final ResourceLocation DAMAGE_ATTR = new ResourceLocation("ranged_weapon", "damage");
    /** Ranged Weapon API 가 무기 기본 피해에 쓰는 id. */
    public static final UUID BASE_DAMAGE_ID = UUID.nameUUIDFromBytes("ranged_weapon:base_damage".getBytes(StandardCharsets.UTF_8));
    private static final String HIT_TAG = "eomcraft_tweaks_gun_damage";
    private static final String BLAST_TAG = "eomcraft_tweaks_gun_blast";

    /**
     * @param damage  ranged_weapon:damage 기본값
     * @param pellets 한 번에 나가는 탄환 수
     * @param hit     속성값 중 직격이 차지하는 비율(폭발탄은 1보다 작다)
     * @param delay   누른 뒤 이 틱 안에 늦게 나가는 탄환까지 이 총의 것으로 본다
     * @param arrow   Terramity 가 탄환에 주는 기본 피해
     * @param speeds  탄환 속도. 첫 번째가 기준이고, 다른 속도의 탄환은 그 비율만큼 피해가 다르다
     */
    public record Gun(double damage, int pellets, double hit, int delay, double arrow, double... speeds) {
        double multiplier(double arrowDamage, double speed) {
            double nearest = speeds[0];
            for (double s : speeds) {
                // 탄퍼짐 때문에 실제 속도는 조금씩 다르므로 가장 가까운 값으로 맞춘다.
                if (Math.abs(s - speed) < Math.abs(nearest - speed)) {
                    nearest = s;
                }
            }
            return arrowDamage / arrow * (nearest / speeds[0]) * hit / pellets;
        }
    }

    private static final Map<ResourceLocation, Gun> GUNS = new HashMap<>();
    /** 연사 총은 보너스가 탄환마다 붙으므로, 총 자체 피해를 넘는 몫(스탯·장신구 등)을 이만큼만 받는다. */
    private static final double RAPID_BONUS = 1.0 / 3;
    private static final Set<Gun> RAPID = new HashSet<>();

    static {
        // 권총
        single("basic_pistol", 9, 1.35, 6);
        single("six_shooter", 10, 1.33, 7);
        single("flintlock_pistol", 16, 2.6, 6);
        single("plague_pistol", 12, 6, 2);
        single("flare_gun", 6, 1.75, 3);
        single("big_iron", 12, 1.65, 7);
        single("advanced_pistol", 8, 1.25, 6);
        single("suppressed_advanced_pistol", 7, 1.15, 6);
        single("celestial_sixty", 12, 1.5, 8);
        single("requiem", 12, 2, 6);
        single("five_thousand_magnum", 30, 2.5, 12);
        // 소총
        single("basic_rifle", 7, 0.7, 9);
        single("elite_rifle", 14, 1.35, 10);
        single("anti_material_rifle", 23, 2.25, 10);
        single("davy_jones", 29, 2.35, 12);
        single("divine_intervention", 31, 1.7, 18);
        single("antimatter_rifle", 35, 2.33, 15);
        single("blasphemic_rapture", 45, 2.25, 20);
        put("railgun", new Gun(40, 1, 1, 0, 40, 1));
        // 연사: 추가 피해는 RAPID_BONUS 만큼만
        rapid("advanced_automatic_rifle", new Gun(4, 1, 1, 0, 0.45, 8));
        rapid("stairway_to_heaven", new Gun(4, 1, 1, 0, 0.4, 8));
        rapid("nihility", new Gun(4, 1, 1, 0, 0.425, 8));
        rapid("vulcan", new Gun(3, 1, 1, 0, 0.35, 8));
        rapid("titanomachy", new Gun(5, 1, 1, 0, 0.55, 9));
        rapid("advanced_burst_rifle", new Gun(5, 1, 1, 6, 0.45, 9));
        rapid("conductite_laser_rifle", new Gun(4, 1, 1, 8, 1.2, 3, 5));
        // 산탄총
        shotgun("blunderbuss", 16, 8, 0.3, 6);
        shotgun("sawed_off_shotgun", 18, 6, 0.45, 6);
        shotgun("pump_action_shotgun", 24, 8, 0.35, 6);
        shotgun("cosmic_storm", 24, 8, 0.35, 6);
        shotgun("plaguebringer", 21, 7, 0.5, 6);
        shotgun("hellfire_flurry", 30, 10, 0.4, 6);
        shotgun("asphodel", 40, 8, 0.8, 6);
        shotgun("olympus", 42, 7, 0.77, 7);
        shotgun("gaias_tempest", 3, 3, 0.05, 4);
        shotgun("onyx_storm", 18, 6, 0.5, 6);
        // 폭발탄: 폭발 16 / 20, 직격 6 / 8
        put("rocket_launcher", new Gun(16, 1, 6.0 / 16, 0, 2, 3));
        put("meteor_cannon", new Gun(20, 1, 8.0 / 20, 0, 4, 2));
        // 매번 다른 탄이 나간다. 황금 탄(3 × 6)이 기준.
        put("fortunes_favor", new Gun(18, 1, 1, 22, 3, 6, 2, 3, 4, 9, 10, 20));
    }

    private record Shot(ItemStack stack, Gun gun, long time) {
    }

    private static final Map<Player, Shot> LAST_SHOT = new WeakHashMap<>();

    private GunDamage() {
    }

    private static void single(String id, double damage, double arrow, double speed) {
        put(id, new Gun(damage, 1, 1, 0, arrow, speed));
    }

    private static void shotgun(String id, double damage, int pellets, double arrow, double speed) {
        put(id, new Gun(damage, pellets, 1, 0, arrow, speed));
    }

    private static void rapid(String id, Gun gun) {
        put(id, gun);
        RAPID.add(gun);
    }

    private static void put(String id, Gun gun) {
        GUNS.put(new ResourceLocation(NAMESPACE, id), gun);
    }

    public static Gun gun(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        return id == null ? null : GUNS.get(id);
    }

    public static boolean isRapid(Gun gun) {
        return RAPID.contains(gun);
    }

    /** LOWEST: 다른 모드가 사용을 막으면 쏘지 않은 것이다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        Gun gun = gun(event.getItemStack().getItem());
        if (gun != null) {
            LAST_SHOT.put(event.getEntity(), new Shot(event.getItemStack(), gun, event.getLevel().getGameTime()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk()
                || !(event.getEntity() instanceof AbstractArrow arrow) || !(arrow.getOwner() instanceof Player player)
                || !NAMESPACE.equals(EntityType.getKey(arrow.getType()).getNamespace())) {
            return;
        }
        Shot shot = LAST_SHOT.get(player);
        if (shot == null || event.getLevel().getGameTime() - shot.time > shot.gun.delay()) {
            return;
        }
        double damage = damage(player, shot.stack);
        if (damage <= 0) {
            return;
        }
        double multiplier = shot.gun.multiplier(arrow.getBaseDamage(), arrow.getDeltaMovement().length());
        CompoundTag data = arrow.getPersistentData();
        data.putDouble(HIT_TAG, damage * multiplier);
        if (shot.gun.hit() < 1) {
            data.putDouble(BLAST_TAG, damage * multiplier / shot.gun.hit());
        }
    }

    /** 탄환이 직접 맞힐 때의 피해. 총알이 아니면 그대로. */
    static float hitDamage(Entity projectile, float original) {
        CompoundTag data = projectile.getPersistentData();
        return data.contains(HIT_TAG) ? (float) data.getDouble(HIT_TAG) : original;
    }

    /** 로켓·운석이 터질 때의 피해. */
    public static float blastDamage(Entity projectile, float original) {
        CompoundTag data = projectile == null ? null : projectile.getPersistentData();
        return data != null && data.contains(BLAST_TAG) ? (float) data.getDouble(BLAST_TAG) : original;
    }

    /** 탄환 없이 광선으로 때리는 총(레일건, Fortune's Favor 의 행성 파괴 광선). */
    public static double beamDamage(Entity shooter, ItemStack stack, double original) {
        Gun gun = gun(stack.getItem());
        if (gun == null || !(shooter instanceof Player player)) {
            return original;
        }
        double damage = damage(player, stack);
        return damage <= 0 ? original : original * damage / gun.damage();
    }

    /**
     * 이 총으로 쏠 때의 ranged_weapon:damage. 왼손으로도 쏠 수 있는 총이 있으므로, 양손에 든 원거리 무기의 몫을 빼고
     * 쏘는 총의 몫만 넣어 계산한다. 속성이 없으면 0.
     */
    private static double damage(Player player, ItemStack gun) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(DAMAGE_ATTR);
        AttributeInstance current = attribute == null ? null : player.getAttribute(attribute);
        if (current == null) {
            return 0;
        }
        AttributeInstance value = new AttributeInstance(attribute, i -> {
        });
        value.replaceFrom(current);
        strip(value, player.getMainHandItem(), EquipmentSlot.MAINHAND);
        strip(value, player.getOffhandItem(), EquipmentSlot.OFFHAND);
        for (AttributeModifier m : gun.getAttributeModifiers(EquipmentSlot.MAINHAND).get(attribute)) {
            value.removeModifier(m.getId());
            value.addTransientModifier(m);
        }
        double total = value.getValue();
        if (isRapid(gun(gun.getItem()))) {
            double own = BowDamageData.damageFor(gun.getItem()).orElse(0.0);
            return total > own ? own + (total - own) * RAPID_BONUS : total;
        }
        return total;
    }

    private static void strip(AttributeInstance value, ItemStack stack, EquipmentSlot slot) {
        if (stack.getItem() instanceof ProjectileWeaponItem || gun(stack.getItem()) != null) {
            for (AttributeModifier m : stack.getAttributeModifiers(slot).get(value.getAttribute())) {
                value.removeModifier(m.getId());
            }
        }
    }
}
