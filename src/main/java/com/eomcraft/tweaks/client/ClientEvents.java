package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.client.party.ClientParty;
import com.eomcraft.tweaks.client.pet.ClientPets;
import com.eomcraft.tweaks.network.C2SParryPacket;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.S2CParryAnimPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private static S2CParryAnimPacket.Motion nextMotion = S2CParryAnimPacket.Motion.TWO_HANDED_HEAVY_LR;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && !mc.isPaused()) {
                ClientParryState.tick();
                ParryScreenFlash.tick();

                while (ClientSetup.PARTY_KEY.consumeClick()) {
                    if (mc.screen == null) {
                        ClientParty.open();
                    }
                }

                while (ClientSetup.PETS_KEY.consumeClick()) {
                    if (mc.screen == null) {
                        ClientPets.open();
                    }
                }

                while (ClientSetup.PARRY_KEY.consumeClick()) {
                    if (ClientParryState.isReady() && !player.isSpectator() && !player.isSleeping()) {
                        ClientParryState.predictParry();
                        S2CParryAnimPacket.Motion motion = nextMotion;
                        nextMotion = motion.next();
                        ParryAnimations.play(player, motion, 1.0F);
                        ParryNetwork.sendToServer(new C2SParryPacket(motion));
                    }
                }
            }
        }
    }

    static void setNextMotion(S2CParryAnimPacket.Motion motion) {
        nextMotion = motion;
    }

    @SubscribeEvent
    public static void onLogout(LoggingOut event) {
        ClientParryState.reset();
        ParryScreenFlash.reset();
        ClientPets.reset();
    }

    private ClientEvents() {
    }
}
