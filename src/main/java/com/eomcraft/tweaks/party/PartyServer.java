package com.eomcraft.tweaks.party;

import com.eomcraft.tweaks.network.C2SPartyActionPacket;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.S2CPartyStatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

public final class PartyServer {
    public static boolean available() {
        return ModList.get().isLoaded("ftbteams");
    }

    public static void registerEvents() {
        if (available()) {
            FtbParty.registerEvents();
        }
    }

    public static void handle(ServerPlayer player, C2SPartyActionPacket.Action action, String arg) {
        if (!available() || !FtbParty.ready()) {
            ParryNetwork.sendTo(player, S2CPartyStatePacket.unavailable());
        } else if (action == C2SPartyActionPacket.Action.REFRESH) {
            ParryNetwork.sendTo(player, FtbParty.snapshot(player));
        } else {
            FtbParty.perform(player, action, arg);

            for (ServerPlayer p : player.server.getPlayerList().getPlayers()) {
                ParryNetwork.sendTo(p, FtbParty.snapshot(p));
            }
        }
    }

    private PartyServer() {
    }
}
