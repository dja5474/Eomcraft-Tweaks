package com.eomcraft.tweaks.bossrush;

import com.eomcraft.tweaks.network.BossRushPackets;
import com.eomcraft.tweaks.network.ParryNetwork;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.ForgeRegistries;

public final class BossRushSession {
   private static final int PHASE_GRACE = 40;
   private static final int CLEAR_DELAY = 200;
   private static final int FAIL_DELAY = 100;
   private static final int SUMMON_TICKS = 60;
   private static final ResourceLocation TOMBSTONE = new ResourceLocation("cataclysm", "cursed_tombstone");
   private static final ResourceLocation TOMBSTONE_BREAK = new ResourceLocation("cataclysm", "kobolediator_death");
   private static final int FLY_LIMIT = 10;
   public final UUID id = UUID.randomUUID();
   public final UUID playerId;
   public final int slot;
   final List<BossOrder.Boss> bosses;
   BossRushState state = BossRushState.ENTERING;
   int remainingTicks;
   int restTicks;
   int stateTimer;
   int bossIndex;
   private final int timeLimit;
   private UUID bossId;
   private int goneTicks;
   private int syncTimer;
   private int lastSecond = -1;

   BossRushSession(ServerPlayer player, int slot, List<BossOrder.Boss> bosses, int timeLimit) {
      this.playerId = player.getUUID();
      this.slot = slot;
      this.bosses = bosses;
      this.timeLimit = timeLimit;
      this.remainingTicks = timeLimit;
   }

   public BossOrder.Boss currentBoss() {
      return this.bossIndex < this.bosses.size() ? (BossOrder.Boss)this.bosses.get(this.bossIndex) : null;
   }

   public BossRushState state() {
      return this.state;
   }

   boolean tick(ServerLevel arena, ServerPlayer player) {
      switch (this.state) {
         case ENTERING:
            this.keepTombstone(arena);
            break;
         case FIGHTING:
            --this.remainingTicks;
            if (this.remainingTicks <= 0) {
               this.fail(arena, player, Component.translatable("message.eomcraft_tweaks.bossrush.timeout"));
            } else {
               this.checkBoss(arena, player);
               this.countdownSound(player);
            }
            break;
         case REST:
            this.keepTombstone(arena);
            if (--this.restTicks <= 0) {
               this.summon(arena, player);
            }
            break;
         case SUMMONING:
            this.summonCountdown(player);
            if (--this.stateTimer <= 0) {
               this.startNext(arena, player);
            }
            break;
         case CLEAR:
         case FAILED:
            if (--this.stateTimer <= 0) {
               return false;
            }
      }

      if (++this.syncTimer >= 20) {
         this.sync(player);
      }

      return true;
   }

   private void countdownSound(ServerPlayer player) {
      int seconds = (this.remainingTicks + 19) / 20;
      if (seconds <= 10 && seconds != this.lastSecond) {
         this.lastSecond = seconds;
         player.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.get(), SoundSource.MASTER, 1.0F, seconds <= 3 ? 1.6F : 1.2F);
      }

   }

   public static BlockState tombstone() {
      Block block = (Block)ForgeRegistries.BLOCKS.getValue(TOMBSTONE);
      return (block != null && block != Blocks.AIR ? block : Blocks.CRYING_OBSIDIAN).defaultBlockState();
   }

   public static boolean isTombstone(BlockState state) {
      return state.is(tombstone().getBlock());
   }

   void placeTombstone(ServerLevel arena, ServerPlayer player) {
      BlockPos pos = BossRush.tombstone(this.slot);
      if (player != null && player.getBoundingBox().inflate(0.5D).intersects(new AABB(pos))) {
         Vec3 at = BossRush.playerSpawn(this.slot);
         player.teleportTo(at.x, at.y, at.z);
      }

      ArenaGuard.place(arena, pos, tombstone());
   }

   private void keepTombstone(ServerLevel arena) {
      BlockPos pos = BossRush.tombstone(this.slot);
      if (!isTombstone(arena.getBlockState(pos))) {
         ArenaGuard.place(arena, pos, tombstone());
      }

   }

   private void breakTombstone(ServerLevel arena) {
      BlockPos pos = BossRush.tombstone(this.slot);
      BlockState state = arena.getBlockState(pos);
      if (!state.isAir()) {
         arena.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), (double)pos.getX() + 0.5D, (double)pos.getY() + 0.8D, (double)pos.getZ() + 0.5D, 80, 0.4D, 0.6D, 0.4D, 0.15D);
      }

      arena.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(TOMBSTONE_BREAK);
      arena.playSound((Player)null, pos, sound != null ? sound : SoundEvents.WITHER_BREAK_BLOCK, SoundSource.HOSTILE, 2.0F, 1.0F);
   }

   void summon(ServerLevel arena, ServerPlayer player) {
      if (this.state == BossRushState.ENTERING || this.state == BossRushState.REST) {
         this.breakTombstone(arena);
         this.stateTimer = 60;
         this.lastSecond = -1;
         this.setState(player, BossRushState.SUMMONING);
      }
   }

   private void summonCountdown(ServerPlayer player) {
      int seconds = (this.stateTimer + 19) / 20;
      if (seconds != this.lastSecond && seconds > 0) {
         this.lastSecond = seconds;
         BossOrder.Boss next = this.currentBoss();
         Component subtitle = next == null ? Component.empty() : Component.translatable("message.eomcraft_tweaks.bossrush.next_boss", new Object[]{next.type().getDescription()}).withStyle(ChatFormatting.GRAY);
         title(player, Component.literal(String.valueOf(seconds)).withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}), subtitle, 0, 22, 4);
         player.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BASEDRUM.get(), SoundSource.MASTER, 1.0F, 0.6F + 0.2F * (float)(3 - Math.min(3, seconds)));
      }
   }

   void startNext(ServerLevel arena, ServerPlayer player) {
      while(this.bossIndex < this.bosses.size()) {
         Entity boss = this.spawnBoss(arena, player, (BossOrder.Boss)this.bosses.get(this.bossIndex));
         if (boss != null) {
            this.bossId = boss.getUUID();
            this.goneTicks = 0;
            this.setState(player, BossRushState.FIGHTING);
            player.displayClientMessage(Component.translatable("message.eomcraft_tweaks.bossrush.boss", new Object[]{this.bossIndex + 1, this.bosses.size(), boss.getDisplayName()}).withStyle(ChatFormatting.GOLD), false);
            return;
         }

         ++this.bossIndex;
      }

      this.clear(arena, player);
   }

   private Entity spawnBoss(ServerLevel arena, ServerPlayer player, BossOrder.Boss entry) {
      Entity boss = entry.type().create(arena);
      if (boss == null) {
         return null;
      } else {
         Vec3 at = BossRush.bossSpawn(this.slot);
         boss.moveTo(at.x, at.y, at.z, 180.0F, 0.0F);
         boss.getPersistentData().putUUID("eomcraft_tweaks_bossrush", this.id);
         if (boss instanceof Mob) {
            Mob mob = (Mob)boss;
            ForgeEventFactory.onFinalizeSpawn(mob, arena, arena.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, (SpawnGroupData)null, (CompoundTag)null);
            mob.setPersistenceRequired();
         }

         BossRushManager.spawning = true;

         try {
            if (!arena.addFreshEntity(boss)) {
               return null;
            }
         } finally {
            BossRushManager.spawning = false;
         }

         if (boss instanceof Mob) {
            Mob mob = (Mob)boss;
            mob.setTarget(player);
         }

         arena.playSound((Player)null, at.x, at.y, at.z, SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 2.0F, 1.0F);
         arena.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.x, at.y + (double)(boss.getBbHeight() / 2.0F), at.z, 120, (double)(boss.getBbWidth() / 2.0F) + 0.5D, (double)(boss.getBbHeight() / 2.0F) + 0.5D, (double)(boss.getBbWidth() / 2.0F) + 0.5D, 0.6D);
         return boss;
      }
   }

   private void checkBoss(ServerLevel arena, ServerPlayer player) {
      Entity boss = this.bossId == null ? null : arena.getEntity(this.bossId);
      if (boss != null && boss.isAlive()) {
         this.goneTicks = 0;
         this.limitFlight(boss);
         if (!BossRush.inside(this.slot, boss.position())) {
            Vec3 at = BossRush.bossSpawn(this.slot);
            boss.teleportTo(at.x, at.y, at.z);
         }

         if (boss instanceof Mob) {
            Mob mob = (Mob)boss;
            if (mob.getTarget() == null) {
               mob.setTarget(player);
            }
         }

      } else if (boss == null) {
         if (++this.goneTicks >= 40) {
            BossOrder.Boss entry = (BossOrder.Boss)this.bosses.get(this.bossIndex);
            Iterator var5 = arena.getEntities((Entity)null, BossRush.bounds(this.slot), (ex) -> ex instanceof LivingEntity && ex.isAlive() && !(ex instanceof Player) && entry.matches(ex.getType())).iterator();
            if (var5.hasNext()) {
               Entity e = (Entity)var5.next();
               this.bossId = e.getUUID();
               this.goneTicks = 0;
            } else {
               this.onBossKilled(arena, player);
            }
         }
      }
   }

   private void limitFlight(Entity boss) {
      double maxY = (double)(BossRush.origin(this.slot).getY() + 10);
      if (!(boss.getY() <= maxY)) {
         Vec3 v = boss.getDeltaMovement();
         boss.setDeltaMovement(v.x, Math.min(v.y, 0.0D), v.z);
         boss.teleportTo(boss.getX(), maxY, boss.getZ());
      }
   }

   void onBossKilled(ServerLevel arena, ServerPlayer player) {
      ArenaGuard.clearEntities(arena, this.slot);
      ArenaGuard.clearObsidilithBlocks(arena, this.slot);
      this.bossId = null;
      ++this.bossIndex;
      if (this.bossIndex >= this.bosses.size()) {
         this.clear(arena, player);
      } else {
         this.restTicks = BossRushManager.restTicks();
         this.placeTombstone(arena, player);
         this.setState(player, BossRushState.REST);
         Component start = Component.translatable("message.eomcraft_tweaks.bossrush.start_now").withStyle((s) -> s.withColor(ChatFormatting.GREEN).withUnderlined(true).withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/bossrush next")).withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.translatable("message.eomcraft_tweaks.bossrush.start_now.hover"))));
         player.displayClientMessage(Component.translatable("message.eomcraft_tweaks.bossrush.rest", new Object[]{this.restTicks / 20, start}).withStyle(ChatFormatting.GRAY), false);
      }
   }

   void skip(ServerLevel arena, ServerPlayer player) {
      if (this.state == BossRushState.FIGHTING) {
         this.onBossKilled(arena, player);
      }
   }

   private void clear(ServerLevel arena, ServerPlayer player) {
      ArenaGuard.clearEntities(arena, this.slot);
      int used = this.timeLimit - this.remainingTicks;
      this.stateTimer = 200;
      this.setState(player, BossRushState.CLEAR);
      CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
      int best = persisted.getInt("eomcraft_tweaks_bossrush_best");
      boolean record = best <= 0 || used < best;
      if (record) {
         persisted.putInt("eomcraft_tweaks_bossrush_best", used);
         player.getPersistentData().put("PlayerPersisted", persisted);
      }

      title(player, Component.translatable("message.eomcraft_tweaks.bossrush.clear").withStyle(ChatFormatting.GOLD), Component.translatable("message.eomcraft_tweaks.bossrush.clear_time", new Object[]{time(used)}).withStyle(ChatFormatting.YELLOW));
      player.displayClientMessage(Component.translatable(record ? "message.eomcraft_tweaks.bossrush.record" : "message.eomcraft_tweaks.bossrush.best", new Object[]{time(used), time(record ? used : best)}).withStyle(ChatFormatting.GOLD), false);
      player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1.0F, 1.0F);
   }

   void fail(ServerLevel arena, ServerPlayer player, Component reason) {
      if (this.state != BossRushState.CLEAR && this.state != BossRushState.FAILED) {
         ArenaGuard.clearEntities(arena, this.slot);
         this.stateTimer = 100;
         this.setState(player, BossRushState.FAILED);
         title(player, Component.translatable("message.eomcraft_tweaks.bossrush.failed").withStyle(ChatFormatting.RED), reason.copy().withStyle(ChatFormatting.GRAY));
      }
   }

   private void setState(ServerPlayer player, BossRushState next) {
      this.state = next;
      this.sync(player);
   }

   void sync(ServerPlayer player) {
      this.syncTimer = 0;
      int shown = Math.min(this.bossIndex + (this.state != BossRushState.FIGHTING && this.state != BossRushState.CLEAR ? 0 : 1), this.bosses.size());
      if (this.state == BossRushState.CLEAR) {
         shown = this.bosses.size();
      }

      ParryNetwork.sendTo(player, new BossRushPackets.Sync(this.state.ordinal(), this.remainingTicks, this.state == BossRushState.SUMMONING ? this.stateTimer : this.restTicks, shown, this.bosses.size()));
   }

   private static void title(ServerPlayer player, Component title, Component subtitle) {
      title(player, title, subtitle, 10, 60, 20);
   }

   private static void title(ServerPlayer player, Component title, Component subtitle, int fadeIn, int stay, int fadeOut) {
      player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
      player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
      player.connection.send(new ClientboundSetTitleTextPacket(title));
   }

   public static String time(int ticks) {
      int seconds = Math.max(0, (ticks + 19) / 20);
      return String.format("%02d:%02d", seconds / 60, seconds % 60);
   }
}
