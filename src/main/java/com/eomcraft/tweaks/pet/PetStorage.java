package com.eomcraft.tweaks.pet;

import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.PetPackets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PlayerRideable;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import cpw.mods.modlauncher.api.INameMappingService;

/**
 * 소환수 보관함. 길들인 펫을 NBT로 플레이어 데이터(PlayerPersisted)에 보관하고,
 * 소환하면 무적 상태의 복사본을 월드에 꺼낸다. 회수할 때 현재 상태를 다시 저장한다.
 */
public final class PetStorage {
    private static final String PERSISTED = "PlayerPersisted";
    private static final String ROOT = "eomcraft_tweaks_pets";
    /** 소환된 펫의 ForgeData에 붙는 표식. 무적 처리와 잔여 복사본 제거에 쓴다. */
    public static final String SUMMON_TAG = "eomcraft_tweaks_summon";
    public static final int MAX_PETS = 36;
    public static final double STORE_RANGE = 16.0;
    private static final double FOLLOW_RANGE = 24.0;

    /** 플레이어 UUID → 현재 소환 중인 펫. */
    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    /** Entity.getControllingPassenger, in whatever names the game runs with. */
    private static final String CONTROL_METHOD = ObfuscationReflectionHelper.remapName(INameMappingService.Domain.METHOD, "m_6688_");
    /** Per entity type: can a player ride and steer it without a saddle? */
    private static final Map<EntityType<?>, Boolean> RIDE_WITHOUT_SADDLE = new ConcurrentHashMap<>();

    record Active(UUID entryId, UUID entityId) {
    }

    // ---------------------------------------------------------------- 데이터

    private static ListTag list(ServerPlayer player) {
        return player.getPersistentData().getCompound(PERSISTED).getList(ROOT, Tag.TAG_COMPOUND);
    }

    private static void save(ServerPlayer player, ListTag list) {
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(PERSISTED);
        persisted.put(ROOT, list);
        root.put(PERSISTED, persisted);
    }

    private static int indexOf(ListTag list, UUID entryId) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (entry.hasUUID("Id") && entry.getUUID("Id").equals(entryId)) {
                return i;
            }
        }
        return -1;
    }

    /** 엔티티의 현재 상태로 보관 항목을 만든다. 엔티티 자체는 건드리지 않는다(청크 저장 중에도 안전). */
    private static CompoundTag snapshot(LivingEntity entity, UUID entryId) {
        CompoundTag data = new CompoundTag();
        entity.saveWithoutId(data);
        for (String key : new String[]{"Passengers", "Leash", "UUID", "Pos", "Motion", "FallDistance", "Fire"}) {
            data.remove(key);
        }

        if (data.contains("ForgeData", Tag.TAG_COMPOUND)) {
            CompoundTag forgeData = data.getCompound("ForgeData");
            CompoundTag summon = forgeData.getCompound(SUMMON_TAG);
            if (forgeData.contains(SUMMON_TAG)) {
                data.putBoolean("Invulnerable", summon.getBoolean("WasInvulnerable"));
                forgeData.remove(SUMMON_TAG);
            }
        }

        CompoundTag entry = new CompoundTag();
        entry.putUUID("Id", entryId);
        entry.putString("Type", EntityType.getKey(entity.getType()).toString());
        entry.put("Data", data);
        entry.putBoolean("Rideable", isRideable(entity));
        entry.putFloat("Health", entity.getHealth());
        entry.putFloat("MaxHealth", entity.getMaxHealth());
        return entry;
    }

    /**
     * Whether a player can ride and steer this entity right now. Saddle mobs (horses, pigs, striders...) need their
     * saddle; other mounts count when they let a player steer them without one: PlayerRideable, or a mod mount whose
     * own class decides who controls it (overrides getControllingPassenger).
     */
    public static boolean isRideable(Entity entity) {
        if (entity instanceof Saddleable saddleable && saddleable.isSaddleable()) {
            return saddleable.isSaddled();
        }
        return entity instanceof PlayerRideable || steersItself(entity.getClass());
    }

    /** Ride button state for a stored pet: its saddle state when stored, or a type players steer without a saddle. */
    static boolean isRideable(CompoundTag entry, ServerLevel level) {
        if (entry.getBoolean("Rideable")) {
            return true;
        }
        return EntityType.byString(entry.getString("Type"))
            .map(type -> RIDE_WITHOUT_SADDLE.computeIfAbsent(type, t -> rideableWithoutSaddle(t, level)))
            .orElse(false);
    }

    private static boolean rideableWithoutSaddle(EntityType<?> type, ServerLevel level) {
        Entity probe;
        try {
            probe = type.create(level);
        } catch (RuntimeException e) {
            return false;
        }
        if (probe == null) {
            return false;
        }
        boolean rideable = !(probe instanceof Saddleable saddleable && saddleable.isSaddleable())
            && (probe instanceof PlayerRideable || steersItself(probe.getClass()));
        probe.discard();
        return rideable;
    }

    /**
     * True when a mod class (below the vanilla classes) declares getControllingPassenger: the mount picks its own
     * controller, which is how mod mounts that need no saddle let the rider steer. Vanilla mounts are left to the
     * saddle check above.
     */
    private static boolean steersItself(Class<?> type) {
        for (Class<?> c = type; c != null && c != Entity.class; c = c.getSuperclass()) {
            if (c.getName().startsWith("net.minecraft.")) {
                return false;
            }
            try {
                c.getDeclaredMethod(CONTROL_METHOD);
                return true;
            } catch (NoSuchMethodException ignored) {
            }
        }
        return false;
    }

    public static boolean isSummon(Entity entity) {
        return entity.getPersistentData().contains(SUMMON_TAG);
    }

    static boolean isTracked(Entity entity) {
        UUID id = entity.getUUID();
        for (Active active : ACTIVE.values()) {
            if (active.entityId.equals(id)) {
                return true;
            }
        }
        return false;
    }

    private static boolean canStore(ServerPlayer player, Entity entity) {
        return entity instanceof LivingEntity
            && !(entity instanceof Player)
            && entity instanceof OwnableEntity ownable
            && player.getUUID().equals(ownable.getOwnerUUID())
            && entity.isAlive()
            && !isSummon(entity)
            && entity.level() == player.level()
            && entity.distanceToSqr(player) <= STORE_RANGE * STORE_RANGE;
    }

    private static List<LivingEntity> nearbyStorable(ServerPlayer player) {
        return player.level().getEntitiesOfClass(
            LivingEntity.class, player.getBoundingBox().inflate(STORE_RANGE), e -> canStore(player, e)
        );
    }

    // ---------------------------------------------------------------- 동작

    public static void handle(ServerPlayer player, PetPackets.Kind kind, UUID entryId, String arg) {
        switch (kind) {
            case STORE -> {
                try {
                    store(player, player.level().getEntity(Integer.parseInt(arg)));
                } catch (NumberFormatException ignored) {
                }
            }
            case SUMMON -> summon(player, entryId, false);
            case RIDE -> summon(player, entryId, true);
            case RECALL -> {
                Active active = ACTIVE.get(player.getUUID());
                if (active != null) {
                    recall(player, true);
                }
            }
            case RENAME -> rename(player, entryId, arg);
            case RELEASE -> release(player, entryId);
            case REFRESH -> {
            }
        }
        sync(player);
    }

    private static void store(ServerPlayer player, Entity target) {
        if (target == null || !canStore(player, target)) {
            message(player, Component.translatable("message.eomcraft_tweaks.pet.cannot_store"), ChatFormatting.RED);
            return;
        }

        ListTag list = list(player);
        if (list.size() >= MAX_PETS) {
            message(player, Component.translatable("message.eomcraft_tweaks.pet.full", MAX_PETS), ChatFormatting.RED);
            return;
        }

        LivingEntity living = (LivingEntity) target;
        living.ejectPassengers();
        living.stopRiding();
        if (living instanceof Mob mob && mob.isLeashed()) {
            mob.dropLeash(true, true);
        }

        Component name = living.getDisplayName();
        list.add(snapshot(living, UUID.randomUUID()));
        save(player, list);
        effects(living);
        living.discard();
        message(player, Component.translatable("message.eomcraft_tweaks.pet.stored", name), ChatFormatting.GREEN);
    }

    private static void summon(ServerPlayer player, UUID entryId, boolean ride) {
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }

        Active active = ACTIVE.get(player.getUUID());
        if (active != null) {
            if (active.entryId.equals(entryId)) {
                // 이미 소환 중인 펫: 탑승 요청이면 그대로 태운다.
                Entity current = findEntity(player.server, active.entityId);
                if (ride && current != null && current.isAlive() && isRideable(current)) {
                    mount(player, current);
                }
                return;
            }
            recall(player, false);
        }

        ListTag list = list(player);
        int index = indexOf(list, entryId);
        if (index < 0) {
            return;
        }

        CompoundTag entry = list.getCompound(index);
        if (ride && !isRideable(entry, player.serverLevel())) {
            message(player, Component.translatable("message.eomcraft_tweaks.pet.not_rideable"), ChatFormatting.RED);
            return;
        }

        ServerLevel level = player.serverLevel();
        Optional<EntityType<?>> type = EntityType.byString(entry.getString("Type"));
        Entity raw = type.map(t -> t.create(level)).orElse(null);
        if (!(raw instanceof LivingEntity living)) {
            message(player, Component.translatable("message.eomcraft_tweaks.pet.summon_failed"), ChatFormatting.RED);
            return;
        }

        living.load(entry.getCompound("Data").copy());
        living.setUUID(UUID.randomUUID());

        Vec3 pos = player.position();
        if (!ride) {
            Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0);
            if (look.lengthSqr() > 1.0E-4) {
                Vec3 ahead = pos.add(look.normalize().scale(1.5));
                if (level.noCollision(living, living.getType().getDimensions().makeBoundingBox(ahead))) {
                    pos = ahead;
                }
            }
        }

        living.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
        living.setYHeadRot(player.getYRot());
        living.setYBodyRot(player.getYRot());
        living.setDeltaMovement(Vec3.ZERO);
        living.fallDistance = 0.0F;
        if (living.getHealth() <= 0.0F) {
            living.setHealth(living.getMaxHealth());
        }

        CompoundTag tag = new CompoundTag();
        tag.putUUID("Owner", player.getUUID());
        tag.putUUID("Entry", entryId);
        tag.putBoolean("WasInvulnerable", living.isInvulnerable());
        living.getPersistentData().put(SUMMON_TAG, tag);
        living.setInvulnerable(true);
        if (living instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
        if (living instanceof TamableAnimal tamable) {
            tamable.setOrderedToSit(false);
            tamable.setInSittingPose(false);
        }

        ACTIVE.put(player.getUUID(), new Active(entryId, living.getUUID()));
        if (!level.addFreshEntity(living)) {
            ACTIVE.remove(player.getUUID());
            message(player, Component.translatable("message.eomcraft_tweaks.pet.summon_failed"), ChatFormatting.RED);
            return;
        }

        effects(living);
        if (ride) {
            mount(player, living);
        }
        message(player, Component.translatable("message.eomcraft_tweaks.pet.summoned", living.getDisplayName()), ChatFormatting.AQUA);
    }

    private static void mount(ServerPlayer player, Entity vehicle) {
        if (player.getVehicle() == vehicle) {
            return;
        }
        player.stopRiding();
        vehicle.ejectPassengers();
        player.startRiding(vehicle, true);
    }

    /** 소환 중인 펫의 상태를 보관함에 저장하고 월드에서 없앤다. */
    public static boolean recall(ServerPlayer player, boolean notify) {
        Active active = ACTIVE.remove(player.getUUID());
        if (active == null) {
            return false;
        }

        Entity entity = findEntity(player.server, active.entityId);
        if (entity instanceof LivingEntity living && living.isAlive()) {
            updateEntry(player, active.entryId, living);
            effects(living);
            living.ejectPassengers();
            living.discard();
            if (notify) {
                message(player, Component.translatable("message.eomcraft_tweaks.pet.recalled", living.getDisplayName()), ChatFormatting.GRAY);
            }
        }
        return true;
    }

    private static void updateEntry(ServerPlayer player, UUID entryId, LivingEntity living) {
        ListTag list = list(player);
        int index = indexOf(list, entryId);
        if (index >= 0) {
            list.set(index, snapshot(living, entryId));
            save(player, list);
        }
    }

    private static void rename(ServerPlayer player, UUID entryId, String raw) {
        ListTag list = list(player);
        int index = indexOf(list, entryId);
        if (index < 0) {
            return;
        }

        String name = raw.trim();
        if (name.length() > 32) {
            name = name.substring(0, 32);
        }
        Component custom = name.isEmpty() ? null : Component.literal(name);

        CompoundTag data = list.getCompound(index).getCompound("Data");
        if (custom == null) {
            data.remove("CustomName");
        } else {
            data.putString("CustomName", Component.Serializer.toJson(custom));
        }
        save(player, list);

        Active active = ACTIVE.get(player.getUUID());
        if (active != null && active.entryId.equals(entryId)) {
            Entity entity = findEntity(player.server, active.entityId);
            if (entity != null) {
                entity.setCustomName(custom);
            }
        }
        message(player, Component.translatable("message.eomcraft_tweaks.pet.renamed"), ChatFormatting.GREEN);
    }

    /** 보관함에서 빼고 평범한(무적이 아닌) 펫으로 월드에 내보낸다. */
    private static void release(ServerPlayer player, UUID entryId) {
        ListTag list = list(player);
        int index = indexOf(list, entryId);
        if (index < 0) {
            return;
        }

        Active active = ACTIVE.get(player.getUUID());
        LivingEntity released = null;
        if (active != null && active.entryId.equals(entryId)) {
            ACTIVE.remove(player.getUUID());
            Entity entity = findEntity(player.server, active.entityId);
            if (entity instanceof LivingEntity living) {
                CompoundTag tag = living.getPersistentData().getCompound(SUMMON_TAG);
                living.setInvulnerable(tag.getBoolean("WasInvulnerable"));
                living.getPersistentData().remove(SUMMON_TAG);
                released = living;
            }
        }

        if (released == null) {
            CompoundTag entry = list.getCompound(index);
            ServerLevel level = player.serverLevel();
            Entity raw = EntityType.byString(entry.getString("Type")).map(t -> t.create(level)).orElse(null);
            if (!(raw instanceof LivingEntity living)) {
                message(player, Component.translatable("message.eomcraft_tweaks.pet.summon_failed"), ChatFormatting.RED);
                return;
            }
            living.load(entry.getCompound("Data").copy());
            living.setUUID(UUID.randomUUID());
            living.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
            if (living.getHealth() <= 0.0F) {
                living.setHealth(living.getMaxHealth());
            }
            if (!level.addFreshEntity(living)) {
                message(player, Component.translatable("message.eomcraft_tweaks.pet.summon_failed"), ChatFormatting.RED);
                return;
            }
            released = living;
        }

        list.remove(index);
        save(player, list);
        effects(released);
        message(player, Component.translatable("message.eomcraft_tweaks.pet.released", released.getDisplayName()), ChatFormatting.YELLOW);
    }

    // ---------------------------------------------------------------- 틱·이벤트용

    /** 10틱마다: 소환수가 사라졌거나 다른 차원에 있으면 정리, 너무 멀면 플레이어 곁으로 순간이동. */
    static void tick(ServerPlayer player) {
        Active active = ACTIVE.get(player.getUUID());
        if (active == null) {
            return;
        }

        Entity entity = player.serverLevel().getEntity(active.entityId);
        if (entity == null) {
            if (findEntity(player.server, active.entityId) != null) {
                recall(player, false);
                message(player, Component.translatable("message.eomcraft_tweaks.pet.auto_recalled"), ChatFormatting.GRAY);
            } else {
                ACTIVE.remove(player.getUUID());
            }
            sync(player);
            return;
        }

        if (!entity.isAlive()) {
            ACTIVE.remove(player.getUUID());
            sync(player);
            return;
        }

        entity.clearFire();
        if (!entity.hasPassenger(player) && entity.distanceToSqr(player) > FOLLOW_RANGE * FOLLOW_RANGE) {
            entity.ejectPassengers();
            entity.teleportTo(player.getX(), player.getY(), player.getZ());
            entity.fallDistance = 0.0F;
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
            }
        }
    }

    /** 소환수가 청크와 함께 언로드될 때: 상태만 저장하고 추적을 끝낸다. 청크에 남은 복사본은 다음 로드 때 제거된다. */
    static void onUnloaded(LivingEntity entity) {
        MinecraftServer server = entity.getServer();
        CompoundTag tag = entity.getPersistentData().getCompound(SUMMON_TAG);
        if (server == null || !tag.hasUUID("Owner")) {
            return;
        }

        ServerPlayer owner = server.getPlayerList().getPlayer(tag.getUUID("Owner"));
        if (owner == null) {
            return;
        }

        Active active = ACTIVE.get(owner.getUUID());
        if (active != null && active.entityId.equals(entity.getUUID())) {
            ACTIVE.remove(owner.getUUID());
            updateEntry(owner, active.entryId, entity);
        }
    }

    static ServerPlayer owner(Entity entity) {
        MinecraftServer server = entity.getServer();
        CompoundTag tag = entity.getPersistentData().getCompound(SUMMON_TAG);
        return server != null && tag.hasUUID("Owner") ? server.getPlayerList().getPlayer(tag.getUUID("Owner")) : null;
    }

    static void clear() {
        ACTIVE.clear();
    }

    private static Entity findEntity(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                return entity;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- 동기화

    public static void sync(ServerPlayer player) {
        ListTag list = list(player);
        List<PetPackets.Entry> entries = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (!entry.hasUUID("Id")) {
                continue;
            }
            CompoundTag data = entry.getCompound("Data");
            String name = "";
            if (data.contains("CustomName", Tag.TAG_STRING)) {
                try {
                    Component custom = Component.Serializer.fromJson(data.getString("CustomName"));
                    if (custom != null) {
                        name = custom.getString();
                    }
                } catch (Exception ignored) {
                }
            }
            entries.add(new PetPackets.Entry(
                entry.getUUID("Id"), entry.getString("Type"), name, isRideable(entry, player.serverLevel()),
                entry.getFloat("Health"), entry.getFloat("MaxHealth"), data
            ));
        }

        List<PetPackets.Nearby> nearby = new ArrayList<>();
        for (LivingEntity e : nearbyStorable(player)) {
            nearby.add(new PetPackets.Nearby(e.getId(), EntityType.getKey(e.getType()).toString(), e.getDisplayName().getString()));
        }

        Active active = ACTIVE.get(player.getUUID());
        ParryNetwork.sendTo(player, new PetPackets.Sync(entries, active == null ? null : active.entryId, nearby, MAX_PETS));
    }

    private static void effects(Entity entity) {
        if (entity.level() instanceof ServerLevel level) {
            level.sendParticles(
                ParticleTypes.POOF, entity.getX(), entity.getY() + entity.getBbHeight() / 2.0, entity.getZ(),
                16, entity.getBbWidth() / 2.0, entity.getBbHeight() / 2.0, entity.getBbWidth() / 2.0, 0.02
            );
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.NEUTRAL, 0.6F, 1.2F);
        }
    }

    private static void message(ServerPlayer player, Component text, ChatFormatting color) {
        player.displayClientMessage(text.copy().withStyle(color), true);
    }

    private PetStorage() {
    }
}
