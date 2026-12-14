package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.EomcraftTweaks;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ParryNetwork {
   private static final String PROTOCOL = "29";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(EomcraftTweaks.id("main"), () -> "29", "29"::equals, "29"::equals);

   public static void register() {
      int id = 0;
      CHANNEL.registerMessage(id++, C2SParryPacket.class, C2SParryPacket::encode, C2SParryPacket::decode, C2SParryPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, S2CParryAnimPacket.class, S2CParryAnimPacket::encode, S2CParryAnimPacket::decode, S2CParryAnimPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, S2CCooldownPacket.class, S2CCooldownPacket::encode, S2CCooldownPacket::decode, S2CCooldownPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, S2CParrySuccessPacket.class, S2CParrySuccessPacket::encode, S2CParrySuccessPacket::decode, S2CParrySuccessPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, S2CLevelSyncPacket.class, S2CLevelSyncPacket::encode, S2CLevelSyncPacket::decode, S2CLevelSyncPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, S2CMobLevelPacket.class, S2CMobLevelPacket::encode, S2CMobLevelPacket::decode, S2CMobLevelPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, C2SPartyActionPacket.class, C2SPartyActionPacket::encode, C2SPartyActionPacket::decode, C2SPartyActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, S2CPartyStatePacket.class, S2CPartyStatePacket::encode, S2CPartyStatePacket::decode, S2CPartyStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, RollPackets.Roll.class, RollPackets.Roll::encode, RollPackets.Roll::decode, RollPackets.Roll::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, RollPackets.RollAnim.class, RollPackets.RollAnim::encode, RollPackets.RollAnim::decode, RollPackets.RollAnim::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, RollPackets.Cooldown.class, RollPackets.Cooldown::encode, RollPackets.Cooldown::decode, RollPackets.Cooldown::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, C2SWeaponSlashPacket.class, C2SWeaponSlashPacket::encode, C2SWeaponSlashPacket::decode, C2SWeaponSlashPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, TitlePackets.Action.class, TitlePackets.Action::encode, TitlePackets.Action::decode, TitlePackets.Action::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, TitlePackets.Owned.class, TitlePackets.Owned::encode, TitlePackets.Owned::decode, TitlePackets.Owned::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, TitlePackets.PlayerTitle.class, TitlePackets.PlayerTitle::encode, TitlePackets.PlayerTitle::decode, TitlePackets.PlayerTitle::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, C2SSpendStatPacket.class, C2SSpendStatPacket::encode, C2SSpendStatPacket::decode, C2SSpendStatPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, C2SAnvilTabPacket.class, C2SAnvilTabPacket::encode, C2SAnvilTabPacket::decode, C2SAnvilTabPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, ItemSharePackets.Share.class, ItemSharePackets.Share::encode, ItemSharePackets.Share::decode, ItemSharePackets.Share::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, ItemSharePackets.Range.class, ItemSharePackets.Range::encode, ItemSharePackets.Range::decode, ItemSharePackets.Range::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, BossRushPackets.Sync.class, BossRushPackets.Sync::encode, BossRushPackets.Sync::decode, BossRushPackets.Sync::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, BowDamagePackets.Sync.class, BowDamagePackets.Sync::encode, BowDamagePackets.Sync::decode, BowDamagePackets.Sync::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, RefinePackets.Sync.class, RefinePackets.Sync::encode, RefinePackets.Sync::decode, RefinePackets.Sync::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, PetPackets.Action.class, PetPackets.Action::encode, PetPackets.Action::decode, PetPackets.Action::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(id++, PetPackets.Sync.class, PetPackets.Sync::encode, PetPackets.Sync::decode, PetPackets.Sync::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, VillagerTalkPackets.Open.class, VillagerTalkPackets.Open::encode, VillagerTalkPackets.Open::decode, VillagerTalkPackets.Open::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(id++, VillagerTalkPackets.Choice.class, VillagerTalkPackets.Choice::encode, VillagerTalkPackets.Choice::decode, VillagerTalkPackets.Choice::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
   }

   public static void sendToServer(Object msg) {
      CHANNEL.sendToServer(msg);
   }

   public static void sendTo(ServerPlayer player, Object msg) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
   }

   public static void sendToTrackers(ServerPlayer player, Object msg) {
      CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player), msg);
   }

   public static void sendToTrackersAndSelf(ServerPlayer player, Object msg) {
      CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), msg);
   }

   private ParryNetwork() {
   }
}
