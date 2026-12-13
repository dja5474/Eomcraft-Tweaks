package com.eomcraft.tweaks.client.party;

import com.eomcraft.tweaks.client.ClientTitles;
import com.eomcraft.tweaks.network.C2SPartyActionPacket;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.S2CPartyStatePacket;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class ClientParty {
    private static S2CPartyStatePacket state = new S2CPartyStatePacket(true, null, List.of(), List.of());
    private static boolean received = false;

    public static S2CPartyStatePacket state() {
        return state;
    }

    public static boolean received() {
        return received;
    }

    public static void update(S2CPartyStatePacket newState) {
        state = newState;
        received = true;
        if (Minecraft.getInstance().screen instanceof PartyScreen screen) {
            screen.rebuild();
        }
    }

    public static void open() {
        received = false;
        Minecraft.getInstance().setScreen(new PartyScreen());
        send(C2SPartyActionPacket.Action.REFRESH, "");
        ClientTitles.refresh();
    }

    public static void send(C2SPartyActionPacket.Action action, String arg) {
        ParryNetwork.sendToServer(new C2SPartyActionPacket(action, arg));
    }

    private ClientParty() {
    }
}
