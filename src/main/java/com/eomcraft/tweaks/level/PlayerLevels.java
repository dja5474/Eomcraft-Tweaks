package com.eomcraft.tweaks.level;

import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.S2CLevelSyncPacket;
import com.eomcraft.tweaks.network.S2CMobLevelPacket;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class PlayerLevels {
   private static final String TAG = "eomcraft_tweaks_level";
   private static final String LEVEL = "level";
   private static final String XP = "xp";
   private static final String DEFEATED = "defeated";
   private static final String STATS = "stats";
   private static final UUID LEVEL_HEALTH_ID = UUID.fromString("7c1e4b2a-9f3d-4e6a-8b5c-2d9f1a3e6b06");

   public static int getLevel(Player player) {
      return Math.max(1, data(player).getInt("level"));
   }

   public static int getXp(Player player) {
      return Math.max(0, data(player).getInt("xp"));
   }

   public static int xpToNext(int level) {
      long xp = (long)((Integer)LevelConfig.XP_BASE.get()).intValue() + (long)((Integer)LevelConfig.XP_PER_LEVEL.get()).intValue() * (long)(level - 1);
      return (int)Math.min(2147483647L, Math.max(1L, xp));
   }

   public static boolean isMaxLevel(int level) {
      return level >= LevelConfig.MAX_LEVEL.get();
   }

   public static void setLevel(ServerPlayer player, int level) {
      level = Math.max(1, Math.min(level, LevelConfig.MAX_LEVEL.get()));
      write(player, level, 0);
      if (spentPoints(player) > totalPoints(level)) {
         clearStats(player);
      }

      applyStats(player);
      sync(player);
   }

   public static void addXp(ServerPlayer player, int amount) {
      if (amount > 0) {
         progress(player, amount);
      }

   }

   private static void progress(ServerPlayer player, int amount) {
      int level = getLevel(player);
      if (!isMaxLevel(level)) {
         int oldXp = getXp(player);
         long xp = (long)oldXp + (long)amount;
         int gained = 0;

         ResourceLocation blockedBy;
         for(blockedBy = null; !isMaxLevel(level) && xp >= (long)xpToNext(level); ++gained) {
            ResourceLocation gate = pendingGate(player, level);
            if (gate != null) {
               xp = (long)xpToNext(level);
               blockedBy = gate;
               break;
            }

            xp -= (long)xpToNext(level);
            ++level;
         }

         if (isMaxLevel(level)) {
            xp = 0L;
         }

         write(player, level, (int)xp);
         if (gained > 0) {
            applyLevelHealth(player, true);
            onLevelUp(player, level, gained * LevelConfig.POINTS_PER_LEVEL.get());
         } else if (blockedBy != null && oldXp < xpToNext(level)) {
            player.displayClientMessage(Component.translatable("message.eomcraft_tweaks.level_gate", new Object[]{entityName(blockedBy)}).withStyle(ChatFormatting.RED), true);
         }

         sync(player);
      }
   }

   public static ResourceLocation pendingGate(Player player, int level) {
      ResourceLocation gate = LevelConfig.gateAt(level);
      return gate != null && !hasDefeated(player, gate) ? gate : null;
   }

   public static boolean hasDefeated(Player player, ResourceLocation type) {
      ListTag list = data(player).getList("defeated", 8);

      for(int i = 0; i < list.size(); ++i) {
         if (list.getString(i).equals(type.toString())) {
            return true;
         }
      }

      return false;
   }

   public static void creditGateKill(ServerPlayer player, ResourceLocation type) {
      if (!hasDefeated(player, type)) {
         CompoundTag root = player.getPersistentData();
         CompoundTag persisted = root.getCompound("PlayerPersisted");
         CompoundTag tag = persisted.getCompound("eomcraft_tweaks_level");
         ListTag list = tag.getList("defeated", 8);
         list.add(StringTag.valueOf(type.toString()));
         tag.put("defeated", list);
         persisted.put("eomcraft_tweaks_level", tag);
         root.put("PlayerPersisted", persisted);
         player.displayClientMessage(Component.translatable("message.eomcraft_tweaks.gate_cleared", new Object[]{entityName(type)}).withStyle(ChatFormatting.GREEN), true);
         progress(player, 0);
      }
   }

   @SubscribeEvent
   public static void onGateMobDeath(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      if (!victim.level().isClientSide) {
         ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(victim.getType());
         if (type != null && LevelConfig.isGateMob(type)) {
            Set<ServerPlayer> credited = new HashSet();
            Entity var5 = event.getSource().getEntity();
            if (var5 instanceof ServerPlayer) {
               ServerPlayer killer = (ServerPlayer)var5;
               credited.add(killer);
            }

            double radius = LevelConfig.GATE_SHARE_RADIUS.get();
            if (radius > 0.0D) {
               Level p_ = victim.level();
               if (p_ instanceof ServerLevel) {
                  ServerLevel level = (ServerLevel)p_;

                  for(ServerPlayer p : level.players()) {
                     if (!p.isSpectator() && p.distanceToSqr(victim) <= radius * radius) {
                        credited.add(p);
                     }
                  }
               }
            }

            for(ServerPlayer p : credited) {
               creditGateKill(p, type);
            }

         }
      }
   }

   private static Component entityName(ResourceLocation type) {
      EntityType<?> entityType = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(type);
      return (Component)(entityType != null ? entityType.getDescription() : Component.literal(type.toString()));
   }

   private static void onLevelUp(ServerPlayer player, int level, int points) {
      player.level().playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.0F);
      Component message = points > 0 ? Component.translatable("message.eomcraft_tweaks.level_up_points", new Object[]{level, points}) : Component.translatable("message.eomcraft_tweaks.level_up", new Object[]{level});
      player.displayClientMessage(message.copy().withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD}), true);
   }

   public static int totalPoints(int level) {
      return Math.max(0, level * LevelConfig.POINTS_PER_LEVEL.get());
   }

   public static int spent(Player player, LevelStat stat) {
      return Math.max(0, data(player).getCompound("stats").getInt(stat.key));
   }

   public static int spentPoints(Player player) {
      int sum = 0;

      for(LevelStat stat : LevelStat.values()) {
         sum += spent(player, stat);
      }

      return sum;
   }

   public static int unspentPoints(Player player) {
      return Math.max(0, totalPoints(getLevel(player)) - spentPoints(player));
   }

   public static void spend(ServerPlayer player, LevelStat stat, int count) {
      count = Math.min(count, unspentPoints(player));
      if (count > 0 && stat.available()) {
         int spent = spent(player, stat) + count;
         edit(player, (tag) -> {
            CompoundTag stats = tag.getCompound("stats");
            stats.putInt(stat.key, spent);
            tag.put("stats", stats);
         });
         float healthBefore = player.getMaxHealth();
         applyStats(player);
         if (stat == LevelStat.HEALTH) {
            player.heal(player.getMaxHealth() - healthBefore);
         }

         sync(player);
      }
   }

   public static void resetStats(ServerPlayer player) {
      clearStats(player);
      applyStats(player);
      sync(player);
   }

   private static void clearStats(ServerPlayer player) {
      edit(player, (tag) -> tag.remove("stats"));
   }

   public static int highestOnlineLevel(MinecraftServer server) {
      int best = 0;

      for(ServerPlayer p : server.getPlayerList().getPlayers()) {
         best = Math.max(best, getLevel(p));
      }

      return Math.max(1, best);
   }

   public static double levelHealth(int level) {
      return LevelConfig.LEVEL_HEALTH.at(Math.min(level, LevelConfig.LEVEL_HEALTH_MAX_LEVEL.get()));
   }

   private static void applyLevelHealth(ServerPlayer player, boolean fill) {
      float before = player.getMaxHealth();
      setBonus(player, Attributes.MAX_HEALTH, LEVEL_HEALTH_ID, "Player level health", levelHealth(getLevel(player)));
      if (fill && player.getMaxHealth() > before) {
         player.heal(player.getMaxHealth() - before);
      }

   }

   public static void applyStats(ServerPlayer player) {
      applyLevelHealth(player, false);

      for(LevelStat stat : LevelStat.values()) {
         Attribute attribute = stat.attribute();
         if (attribute != null) {
            setBonus(player, attribute, stat.modifierId, "Player stat points " + stat.key, (double)spent(player, stat) * stat.perPoint());
         }
      }

      Attribute legacyArrow = (Attribute)ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("irons_lib", "arrow_damage"));
      if (legacyArrow != null) {
         setBonus(player, legacyArrow, LevelStat.ARROW_DAMAGE.modifierId, "", 0.0D);
      }

      if (player.getHealth() > player.getMaxHealth()) {
         player.setHealth(player.getMaxHealth());
      }

   }

   private static void setBonus(ServerPlayer player, Attribute attribute, UUID id, String name, double amount) {
      AttributeInstance inst = player.getAttribute(attribute);
      if (inst != null) {
         inst.removeModifier(id);
         if (amount > 0.0D) {
            inst.addPermanentModifier(new AttributeModifier(id, name, amount, Operation.ADDITION));
         }

      }
   }

   private static String gateFor(Player player, int level) {
      ResourceLocation gate = isMaxLevel(level) ? null : pendingGate(player, level);
      return gate == null ? "" : gate.toString();
   }

   public static void sync(ServerPlayer player) {
      int level = getLevel(player);
      ParryNetwork.sendToTrackers(player, new S2CMobLevelPacket(player.getId(), level));
      LevelStat[] stats = LevelStat.values();
      int[] spent = new int[stats.length];
      float[] perPoint = new float[stats.length];
      boolean[] available = new boolean[stats.length];

      for(LevelStat stat : stats) {
         spent[stat.ordinal()] = spent(player, stat);
         perPoint[stat.ordinal()] = (float)stat.perPoint();
         available[stat.ordinal()] = stat.available();
      }

      ParryNetwork.sendTo(player, new S2CLevelSyncPacket(level, getXp(player), xpToNext(level), isMaxLevel(level), unspentPoints(player), spent, perPoint, available, gateFor(player, level)));
   }

   @SubscribeEvent
   public static void onStartTracking(PlayerEvent.StartTracking event) {
      Entity var3 = event.getTarget();
      if (var3 instanceof ServerPlayer target) {
         Player var4 = event.getEntity();
         if (var4 instanceof ServerPlayer viewer) {
            ParryNetwork.sendTo(viewer, new S2CMobLevelPacket(target.getId(), getLevel(target)));
         }
      }

   }

   @SubscribeEvent
   public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer p) {
         applyStats(p);
         sync(p);
      }

   }

   @SubscribeEvent
   public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer p) {
         applyStats(p);
         if (!event.isEndConquered()) {
            p.setHealth(p.getMaxHealth());
         }

         sync(p);
      }

   }

   @SubscribeEvent
   public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer p) {
         sync(p);
      }

   }

   private static CompoundTag data(Player player) {
      return player.getPersistentData().getCompound("PlayerPersisted").getCompound("eomcraft_tweaks_level");
   }

   private static void write(Player player, int level, int xp) {
      edit(player, (tag) -> {
         tag.putInt("level", level);
         tag.putInt("xp", xp);
      });
   }

   private static void edit(Player player, Consumer<CompoundTag> change) {
      CompoundTag root = player.getPersistentData();
      CompoundTag persisted = root.getCompound("PlayerPersisted");
      CompoundTag tag = persisted.getCompound("eomcraft_tweaks_level");
      change.accept(tag);
      persisted.put("eomcraft_tweaks_level", tag);
      root.put("PlayerPersisted", persisted);
   }

   private PlayerLevels() {
   }
}
