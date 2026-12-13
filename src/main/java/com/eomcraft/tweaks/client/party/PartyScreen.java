package com.eomcraft.tweaks.client.party;

import com.eomcraft.tweaks.client.ClientTitles;
import com.eomcraft.tweaks.client.CoffeeButton;
import com.eomcraft.tweaks.client.CoffeeGui;
import com.eomcraft.tweaks.network.C2SPartyActionPacket;
import com.eomcraft.tweaks.network.S2CPartyStatePacket;
import com.eomcraft.tweaks.network.TitlePackets;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public class PartyScreen extends Screen {
    private static final int W = 256;
    private static final int H = 198;
    private static final int ROW = 18;
    private static final int JOIN_ROWS = 6;
    private static final int MEMBER_ROWS = 7;
    private static final int TITLE_ROWS = 7;
    private static final int TAB_W = 56;
    private static final int TAB_H = 16;
    private static PartyScreen.Tab tab = PartyScreen.Tab.PARTY;
    private int left;
    private int top;
    private EditBox nameBox;
    private String draftName = "";
    private int scrollA = 0;
    private int scrollB = 0;
    private int scrollTitles = 0;
    private boolean confirmDisband = false;

    public PartyScreen() {
        super(Component.translatable("party.eomcraft_tweaks.title"));
    }

    protected void init() {
        this.left = (this.width - 256) / 2;
        this.top = (this.height - 198) / 2 + 8;
        this.rebuild();
    }

    public void rebuild() {
        if (this.nameBox != null) {
            this.draftName = this.nameBox.getValue();
        }

        this.clearWidgets();
        this.nameBox = null;
        if (tab == PartyScreen.Tab.TITLES) {
            this.buildTitles();
        } else {
            S2CPartyStatePacket state = ClientParty.state();
            if (ClientParty.received() && state.available()) {
                if (state.myParty() == null) {
                    this.buildNoParty(state);
                } else {
                    this.buildInParty(state, state.myParty());
                }
            }
        }
    }

    private void buildNoParty(S2CPartyStatePacket state) {
        this.nameBox = new EditBox(this.font, this.left + 14, this.top + 38, 166, 10, Component.translatable("party.eomcraft_tweaks.name"));
        this.nameBox.setBordered(false);
        this.nameBox.setMaxLength(32);
        this.nameBox.setTextColor(14926502);
        this.nameBox.setValue(this.draftName);
        this.nameBox.setHint(Component.translatable("party.eomcraft_tweaks.name_hint").withStyle(s -> s.withColor(10122344)));
        this.addRenderableWidget(this.nameBox);
        this.addRenderableWidget(new CoffeeButton(this.left + 188, this.top + 34, 58, 16, Component.translatable("party.eomcraft_tweaks.create"), () -> {
            String name = this.nameBox.getValue().trim();
            if (!name.isEmpty()) {
                ClientParty.send(C2SPartyActionPacket.Action.CREATE, name);
            }
        }));
        List<S2CPartyStatePacket.PartyEntry> parties = state.parties();
        this.scrollA = Mth.clamp(this.scrollA, 0, Math.max(0, parties.size() - 6));

        for (int i = 0; i < 6 && i + this.scrollA < parties.size(); i++) {
            S2CPartyStatePacket.PartyEntry p = parties.get(i + this.scrollA);
            int y = this.top + 71 + i * 18;
            boolean canJoin = p.invited() || p.isPublic();
            CoffeeButton join = new CoffeeButton(
                this.left + 196,
                y,
                46,
                15,
                Component.translatable(canJoin ? "party.eomcraft_tweaks.join" : "party.eomcraft_tweaks.private"),
                () -> ClientParty.send(C2SPartyActionPacket.Action.JOIN, p.id().toString())
            );
            join.active = canJoin;
            this.addRenderableWidget(join);
        }
    }

    private void buildInParty(S2CPartyStatePacket state, S2CPartyStatePacket.Party party) {
        List<S2CPartyStatePacket.Member> members = party.members();
        this.scrollA = Mth.clamp(this.scrollA, 0, Math.max(0, members.size() - 7));
        if (party.isOwner()) {
            for (int i = 0; i < 7 && i + this.scrollA < members.size(); i++) {
                S2CPartyStatePacket.Member m = members.get(i + this.scrollA);
                if (!m.owner()) {
                    this.addRenderableWidget(
                        new CoffeeButton(
                            this.left + 90,
                            this.top + 42 + i * 18,
                            36,
                            15,
                            Component.translatable("party.eomcraft_tweaks.kick"),
                            () -> ClientParty.send(C2SPartyActionPacket.Action.KICK, m.name()),
                            true
                        )
                    );
                }
            }

            List<String> invitable = state.invitable();
            this.scrollB = Mth.clamp(this.scrollB, 0, Math.max(0, invitable.size() - 7));

            for (int i = 0; i < 7 && i + this.scrollB < invitable.size(); i++) {
                String name = invitable.get(i + this.scrollB);
                this.addRenderableWidget(
                    new CoffeeButton(
                        this.left + 206,
                        this.top + 42 + i * 18,
                        38,
                        15,
                        Component.translatable("party.eomcraft_tweaks.invite"),
                        () -> ClientParty.send(C2SPartyActionPacket.Action.INVITE, name)
                    )
                );
            }

            this.addRenderableWidget(
                new CoffeeButton(
                    this.left + 10,
                    this.top + 174,
                    118,
                    16,
                    Component.translatable(party.isPublic() ? "party.eomcraft_tweaks.public_on" : "party.eomcraft_tweaks.public_off"),
                    () -> ClientParty.send(C2SPartyActionPacket.Action.SET_PUBLIC, String.valueOf(!party.isPublic()))
                )
            );
            this.addRenderableWidget(
                new CoffeeButton(
                    this.left + 132,
                    this.top + 174,
                    114,
                    16,
                    Component.translatable(this.confirmDisband ? "party.eomcraft_tweaks.disband_confirm" : "party.eomcraft_tweaks.disband"),
                    () -> {
                        if (this.confirmDisband) {
                            this.confirmDisband = false;
                            ClientParty.send(C2SPartyActionPacket.Action.DISBAND, "");
                        } else {
                            this.confirmDisband = true;
                            this.rebuild();
                        }
                    },
                    true
                )
            );
        } else {
            this.addRenderableWidget(
                new CoffeeButton(
                    this.left + 10,
                    this.top + 174,
                    236,
                    16,
                    Component.translatable("party.eomcraft_tweaks.leave"),
                    () -> ClientParty.send(C2SPartyActionPacket.Action.LEAVE, ""),
                    true
                )
            );
        }
    }

    private void buildTitles() {
        TitlePackets.Owned owned = ClientTitles.owned();
        if (ClientTitles.received() && owned.available()) {
            List<TitlePackets.Entry> titles = owned.titles();
            this.scrollTitles = Mth.clamp(this.scrollTitles, 0, Math.max(0, titles.size() - 7));

            for (int i = 0; i < 7 && i + this.scrollTitles < titles.size(); i++) {
                TitlePackets.Entry title = titles.get(i + this.scrollTitles);
                boolean worn = title.questId() == owned.selected();
                CoffeeButton use = new CoffeeButton(
                    this.left + 188,
                    this.top + 39 + i * 18,
                    54,
                    15,
                    Component.translatable(worn ? "party.eomcraft_tweaks.title_worn" : "party.eomcraft_tweaks.title_use"),
                    () -> ClientTitles.send(TitlePackets.Action.Kind.SELECT, title.questId())
                );
                use.active = !worn;
                this.addRenderableWidget(use);
            }

            CoffeeButton clear = new CoffeeButton(
                this.left + 10,
                this.top + 174,
                236,
                16,
                Component.translatable("party.eomcraft_tweaks.title_clear"),
                () -> ClientTitles.send(TitlePackets.Action.Kind.CLEAR, 0L)
            );
            clear.active = owned.selected() != 0L;
            this.addRenderableWidget(clear);
        }
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        this.renderTabs(g, mouseX, mouseY);
        CoffeeGui.panel(g, this.left, this.top, 256, 198);
        if (tab == PartyScreen.Tab.TITLES) {
            this.renderTitles(g);
            super.render(g, mouseX, mouseY, partialTick);
        } else {
            S2CPartyStatePacket state = ClientParty.state();
            if (!ClientParty.received()) {
                this.centered(g, Component.translatable("party.eomcraft_tweaks.loading"), this.top + 99 - 4, 10122344);
            } else if (!state.available()) {
                this.centered(g, Component.translatable("party.eomcraft_tweaks.title"), this.top + 8, 15780231);
                this.centered(g, Component.translatable("party.eomcraft_tweaks.unavailable"), this.top + 99 - 4, 15038570);
            } else if (state.myParty() == null) {
                this.renderNoParty(g, state);
            } else {
                this.renderInParty(g, state, state.myParty());
            }

            super.render(g, mouseX, mouseY, partialTick);
        }
    }

    private void renderNoParty(GuiGraphics g, S2CPartyStatePacket state) {
        this.centered(g, Component.translatable("party.eomcraft_tweaks.title"), this.top + 8, 15780231);
        g.drawString(this.font, Component.translatable("party.eomcraft_tweaks.create_header"), this.left + 10, this.top + 23, 14926502, false);
        CoffeeGui.inset(g, this.left + 10, this.top + 34, 174, 16);
        g.drawString(this.font, Component.translatable("party.eomcraft_tweaks.join_header"), this.left + 10, this.top + 57, 14926502, false);
        CoffeeGui.inset(g, this.left + 10, this.top + 68, 236, 112);
        List<S2CPartyStatePacket.PartyEntry> parties = state.parties();
        if (parties.isEmpty()) {
            this.centered(g, Component.translatable("party.eomcraft_tweaks.no_parties"), this.top + 68 + 54 - 2, 10122344);
        }

        for (int i = 0; i < 6 && i + this.scrollA < parties.size(); i++) {
            S2CPartyStatePacket.PartyEntry p = parties.get(i + this.scrollA);
            int y = this.top + 71 + i * 18;
            g.drawString(this.font, this.font.plainSubstrByWidth(p.name(), 90), this.left + 14, y + 4, 15780231, false);
            g.drawString(
                this.font, Component.translatable("party.eomcraft_tweaks.count", new Object[]{p.memberCount()}), this.left + 108, y + 4, 10122344, false
            );
            if (p.invited()) {
                g.drawString(this.font, Component.translatable("party.eomcraft_tweaks.invited"), this.left + 140, y + 4, 10474378, false);
            } else if (p.isPublic()) {
                g.drawString(this.font, Component.translatable("party.eomcraft_tweaks.public"), this.left + 140, y + 4, 8376512, false);
            }
        }

        this.scrollHint(g, parties.size(), 6, this.scrollA, this.left + 240, this.top + 70);
    }

    private void renderInParty(GuiGraphics g, S2CPartyStatePacket state, S2CPartyStatePacket.Party party) {
        this.centered(g, Component.literal(party.name()), this.top + 8, 15780231);
        this.centered(
            g, Component.translatable(party.isOwner() ? "party.eomcraft_tweaks.role_owner" : "party.eomcraft_tweaks.role_member"), this.top + 18, 10122344
        );
        List<S2CPartyStatePacket.Member> members = party.members();
        g.drawString(
            this.font, Component.translatable("party.eomcraft_tweaks.members", new Object[]{members.size()}), this.left + 10, this.top + 29, 14926502, false
        );
        CoffeeGui.inset(g, this.left + 10, this.top + 39, 118, 130);

        for (int i = 0; i < 7 && i + this.scrollA < members.size(); i++) {
            S2CPartyStatePacket.Member m = members.get(i + this.scrollA);
            int y = this.top + 42 + i * 18;
            g.fill(this.left + 14, y + 6, this.left + 18, y + 10, m.online() ? -8400050 : -10859962);
            String name = (m.owner() ? "★ " : "") + m.name();
            int maxW = party.isOwner() && !m.owner() ? 64 : 104;
            g.drawString(
                this.font, this.font.plainSubstrByWidth(name, maxW), this.left + 21, y + 4, m.owner() ? 15780231 : (m.online() ? 14926502 : 10122344), false
            );
        }

        this.scrollHint(g, members.size(), 7, this.scrollA, this.left + 122, this.top + 41);
        if (party.isOwner()) {
            List<String> invitable = state.invitable();
            g.drawString(this.font, Component.translatable("party.eomcraft_tweaks.invite_header"), this.left + 132, this.top + 29, 14926502, false);
            CoffeeGui.inset(g, this.left + 132, this.top + 39, 114, 130);
            if (invitable.isEmpty()) {
                g.drawCenteredString(this.font, Component.translatable("party.eomcraft_tweaks.no_invitable"), this.left + 189, this.top + 39 + 63 - 2, 10122344);
            }

            for (int i = 0; i < 7 && i + this.scrollB < invitable.size(); i++) {
                g.drawString(
                    this.font, this.font.plainSubstrByWidth(invitable.get(i + this.scrollB), 68), this.left + 136, this.top + 46 + i * 18, 14926502, false
                );
            }

            this.scrollHint(g, invitable.size(), 7, this.scrollB, this.left + 240, this.top + 41);
        } else {
            CoffeeGui.inset(g, this.left + 132, this.top + 39, 114, 130);
            int y = this.top + 46;

            for (FormattedCharSequence line : this.font.split(Component.translatable("party.eomcraft_tweaks.member_info"), 104)) {
                g.drawString(this.font, line, this.left + 137, y, 10122344, false);
                y += 10;
            }
        }
    }

    private void centered(GuiGraphics g, Component text, int y, int color) {
        g.drawString(this.font, text, this.left + (256 - this.font.width(text)) / 2, y, color, false);
    }

    private void scrollHint(GuiGraphics g, int size, int rows, int scroll, int x, int y) {
        if (size > rows) {
            if (scroll > 0) {
                g.drawString(this.font, "▲", x, y, 10122344, false);
            }

            if (scroll + rows < size) {
                g.drawString(this.font, "▼", x, y + rows * 18 - 8, 10122344, false);
            }
        }
    }

    private void renderTabs(GuiGraphics g, int mouseX, int mouseY) {
        for (PartyScreen.Tab t : PartyScreen.Tab.values()) {
            int x = this.tabX(t);
            int y = this.top - 16 + 2;
            boolean open = t == tab;
            boolean hovered = this.isOverTab(t, mouseX, mouseY);
            CoffeeGui.button(g, x, y, 56, 18, open ? -6526372 : (hovered ? -8301238 : -11652304));
            Component label = Component.translatable(t.key);
            g.drawString(this.font, label, x + (56 - this.font.width(label)) / 2, y + 4, open ? 15780231 : 10122344, false);
        }
    }

    private int tabX(PartyScreen.Tab t) {
        return this.left + 6 + t.ordinal() * 58;
    }

    private boolean isOverTab(PartyScreen.Tab t, double mouseX, double mouseY) {
        int x = this.tabX(t);
        int y = this.top - 16 + 2;
        return mouseX >= x && mouseX < x + 56 && mouseY >= y && mouseY < this.top;
    }

    private void renderTitles(GuiGraphics g) {
        this.centered(g, Component.translatable("party.eomcraft_tweaks.titles_header"), this.top + 8, 15780231);
        TitlePackets.Owned owned = ClientTitles.owned();
        if (!ClientTitles.received()) {
            this.centered(g, Component.translatable("party.eomcraft_tweaks.loading"), this.top + 99 - 4, 10122344);
        } else if (!owned.available()) {
            this.centered(g, Component.translatable("party.eomcraft_tweaks.titles_unavailable"), this.top + 99 - 4, 15038570);
        } else {
            List<TitlePackets.Entry> titles = owned.titles();
            Component current = titles.stream()
                .filter(t -> t.questId() == owned.selected())
                .findFirst()
                .map(t -> bracketed(t.name(), 15780231))
                .orElse(Component.translatable("party.eomcraft_tweaks.title_none").withStyle(s -> s.withColor(10122344)));
            g.drawString(
                this.font, Component.translatable("party.eomcraft_tweaks.title_current").append(current), this.left + 10, this.top + 24, 14926502, false
            );
            CoffeeGui.inset(g, this.left + 10, this.top + 36, 236, 130);
            if (titles.isEmpty()) {
                int y = this.top + 36 + 63 - 9;
                this.centered(g, Component.translatable("party.eomcraft_tweaks.titles_none"), y, 10122344);
                this.centered(g, Component.translatable("party.eomcraft_tweaks.titles_hint"), y + 12, 10122344);
            }

            for (int i = 0; i < 7 && i + this.scrollTitles < titles.size(); i++) {
                TitlePackets.Entry title = titles.get(i + this.scrollTitles);
                int y = this.top + 39 + i * 18;
                boolean worn = title.questId() == owned.selected();
                g.drawString(this.font, bracketed(title.name(), worn ? 15780231 : 14926502), this.left + 16, y + 4, 14926502, false);
            }

            this.scrollHint(g, titles.size(), 7, this.scrollTitles, this.left + 240, this.top + 38);
        }
    }

    private static Component bracketed(Component name, int color) {
        return Component.empty().withStyle(s -> s.withColor(color)).append(Component.literal("<")).append(name).append(Component.literal(">"));
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (PartyScreen.Tab t : PartyScreen.Tab.values()) {
            if (button == 0 && t != tab && this.isOverTab(t, mouseX, mouseY)) {
                tab = t;
                if (t == PartyScreen.Tab.TITLES) {
                    ClientTitles.refresh();
                }

                this.rebuild();
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int step = delta > 0.0 ? -1 : 1;
        if (tab == PartyScreen.Tab.TITLES) {
            this.scrollTitles += step;
            this.rebuild();
            return true;
        }

        if (ClientParty.state().myParty() != null && ClientParty.state().myParty().isOwner() && mouseX >= this.left + 132) {
            this.scrollB += step;
        } else {
            this.scrollA += step;
        }

        this.rebuild();
        return true;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.nameBox != null && this.nameBox.isFocused() && (keyCode == 257 || keyCode == 335)) {
            String name = this.nameBox.getValue().trim();
            if (!name.isEmpty()) {
                ClientParty.send(C2SPartyActionPacket.Action.CREATE, name);
            }

            return true;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    private enum Tab {
        PARTY("party.eomcraft_tweaks.tab_party"),
        TITLES("party.eomcraft_tweaks.tab_titles");

        final String key;

        Tab(String key) {
            this.key = key;
        }
    }
}
