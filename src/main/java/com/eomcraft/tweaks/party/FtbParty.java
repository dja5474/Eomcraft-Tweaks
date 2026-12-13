package com.eomcraft.tweaks.party;

import com.eomcraft.tweaks.network.C2SPartyActionPacket;
import com.eomcraft.tweaks.network.S2CPartyStatePacket;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.TeamManager;
import dev.ftb.mods.ftbteams.api.TeamRank;
import dev.ftb.mods.ftbteams.api.property.TeamProperties;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;

final class FtbParty {
   private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
   private static final Pattern TEAM_NAME = Pattern.compile("[^\\s\"'\\\\]{1,64}");

   static void registerEvents() {
      MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, FtbParty::onAttack);
   }

   static boolean ready() {
      return FTBTeamsAPI.api().isManagerLoaded();
   }

   private static TeamManager manager() {
      return FTBTeamsAPI.api().getManager();
   }

   private static Optional<Team> partyOf(UUID player) {
      return manager().getTeamForPlayerID(player).filter(Team::isPartyTeam);
   }

   static S2CPartyStatePacket snapshot(ServerPlayer player) {
      TeamManager manager = manager();
      MinecraftServer server = player.server;
      Optional<Team> mine = partyOf(player.getUUID());
      S2CPartyStatePacket.Party party = mine.map((tx) -> new S2CPartyStatePacket.Party(tx.getId(), tx.getName().getString(), player.getUUID().equals(tx.getOwner()), isPublic(tx), members(tx, server))).orElse(null);
      List<S2CPartyStatePacket.PartyEntry> parties = new ArrayList();
      if (mine.isEmpty()) {
         for(Team t : manager.getTeams()) {
            if (t.isPartyTeam() && t.isValid()) {
               boolean invited = t.getRankForPlayer(player.getUUID()) == TeamRank.INVITED;
               parties.add(new S2CPartyStatePacket.PartyEntry(t.getId(), t.getName().getString(), nameOf(server, t.getOwner()), t.getMembers().size(), isPublic(t), invited));
            }
         }

         parties.sort(Comparator.comparing((S2CPartyStatePacket.PartyEntry e) -> !e.invited()).thenComparing((e) -> !e.isPublic()).thenComparing(S2CPartyStatePacket.PartyEntry::name));
      }

      List<String> invitable = new ArrayList();
      if (party != null && party.isOwner()) {
         for(ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != player && !partyOf(other.getUUID()).isPresent()) {
               invitable.add(other.getGameProfile().getName());
            }
         }

         invitable.sort(String.CASE_INSENSITIVE_ORDER);
      }

      return new S2CPartyStatePacket(true, party, parties, invitable);
   }

   private static List<S2CPartyStatePacket.Member> members(Team team, MinecraftServer server) {
      List<S2CPartyStatePacket.Member> list = new ArrayList();

      for(UUID id : team.getMembers()) {
         list.add(new S2CPartyStatePacket.Member(id, nameOf(server, id), server.getPlayerList().getPlayer(id) != null, id.equals(team.getOwner())));
      }

      list.sort(Comparator.comparing((S2CPartyStatePacket.Member m) -> !m.owner()).thenComparing((m) -> !m.online()).thenComparing(S2CPartyStatePacket.Member::name, String.CASE_INSENSITIVE_ORDER));
      return list;
   }

   private static boolean isPublic(Team team) {
      return Boolean.TRUE.equals(team.getProperty(TeamProperties.FREE_TO_JOIN));
   }

   private static String nameOf(MinecraftServer server, UUID id) {
      ServerPlayer online = server.getPlayerList().getPlayer(id);
      if (online != null) {
         return online.getGameProfile().getName();
      } else {
         return server.getProfileCache() == null ? id.toString().substring(0, 8) : (String)server.getProfileCache().get(id).map(GameProfile::getName).orElse(id.toString().substring(0, 8));
      }
   }

   static void perform(ServerPlayer player, C2SPartyActionPacket.Action action, String arg) {
      Optional<Team> mine = partyOf(player.getUUID());
      boolean owner = mine.map((t) -> player.getUUID().equals(t.getOwner())).orElse(false);
      switch (action) {
         case CREATE:
            if (mine.isPresent()) {
               fail(player, "already_in_party");
               return;
            }

            String name = arg.trim();
            if (!TEAM_NAME.matcher(name.replace(' ', '_')).matches()) {
               fail(player, "bad_name");
               return;
            }

            try {
               manager().createPartyTeam(player, name, "", Color4I.hsb(player.getRandom().nextFloat(), 0.6F, 1.0F));
            } catch (CommandSyntaxException var9) {
               player.sendSystemMessage(Component.literal(var9.getRawMessage().getString()).withStyle(ChatFormatting.RED));
            }
            break;
         case INVITE:
            if (!owner) {
               fail(player, "not_owner");
               return;
            }

            if (PLAYER_NAME.matcher(arg).matches()) {
               run(player, "ftbteams party invite " + arg);
            }
            break;
         case KICK:
            if (!owner) {
               fail(player, "not_owner");
               return;
            }

            if (PLAYER_NAME.matcher(arg).matches() && !arg.equalsIgnoreCase(player.getGameProfile().getName())) {
               run(player, "ftbteams party kick " + arg);
            }
            break;
         case LEAVE:
            if (mine.isEmpty()) {
               return;
            }

            if (owner && ((Team)mine.get()).getMembers().size() > 1) {
               fail(player, "owner_cannot_leave");
               return;
            }

            run(player, "ftbteams party leave");
            break;
         case DISBAND:
            if (!owner) {
               fail(player, "not_owner");
               return;
            }

            Team team = (Team)mine.get();

            for(UUID member : List.copyOf(team.getMembers())) {
               if (!member.equals(player.getUUID())) {
                  run(player, "ftbteams party kick " + nameOf(player.server, member));
               }
            }

            if (partyOf(player.getUUID()).map((t) -> t.getMembers().size() <= 1).orElse(false)) {
               run(player, "ftbteams party leave");
            } else {
               fail(player, "disband_failed");
            }
            break;
         case JOIN:
            if (mine.isPresent()) {
               fail(player, "already_in_party");
               return;
            }

            try {
               manager().getTeamByID(UUID.fromString(arg)).filter(Team::isPartyTeam).ifPresent((t) -> run(player, "ftbteams party join " + t.getShortName()));
            } catch (IllegalArgumentException var8) {
            }
            break;
         case SET_PUBLIC:
            if (!owner) {
               fail(player, "not_owner");
               return;
            }

            ((Team)mine.get()).setProperty(TeamProperties.FREE_TO_JOIN, Boolean.parseBoolean(arg));
            ((Team)mine.get()).markDirty();
      }

   }

   private static void run(ServerPlayer player, String command) {
      player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
   }

   private static void fail(ServerPlayer player, String key) {
      player.sendSystemMessage(Component.translatable("party.eomcraft_tweaks.error." + key).withStyle(ChatFormatting.RED));
   }

   private static void onAttack(LivingAttackEvent event) {
      LivingEntity source_ = event.getEntity();
      if (source_ instanceof ServerPlayer victim) {
         if (ready()) {
            Entity source = event.getSource().getEntity();
            UUID attacker = null;
            if (source instanceof Player) {
               Player p = (Player)source;
               attacker = p.getUUID();
            } else if (source instanceof OwnableEntity) {
               OwnableEntity pet = (OwnableEntity)source;
               attacker = pet.getOwnerUUID();
            }

            if (attacker != null && !attacker.equals(victim.getUUID())) {
               UUID attackerId = attacker;
               if (partyOf(victim.getUUID()).map((t) -> t.getMembers().contains(attackerId)).orElse(false)) {
                  event.setCanceled(true);
               }

               return;
            }

            return;
         }
      }

   }

   private FtbParty() {
   }
}
