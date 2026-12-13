package com.eomcraft.tweaks.client.pet;

import com.eomcraft.tweaks.client.CoffeeButton;
import com.eomcraft.tweaks.client.CoffeeGui;
import com.eomcraft.tweaks.network.PetPackets;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class PetScreen extends Screen {
    private static final int W = 276;
    private static final int H = 200;
    private static final int ROW = 18;
    private static final int LIST_ROWS = 9;
    private static final int NEARBY_ROWS = 8;
    private static final int TAB_W = 64;
    private static final int SIDE = 146;
    private static final int SIDE_W = 120;

    private static Tab tab = Tab.STORED;
    private static UUID selected;

    private int left;
    private int top;
    private int scroll = 0;
    private int scrollNearby = 0;
    private EditBox nameBox;
    private UUID draftFor;
    private String draftName = "";
    private boolean confirmRelease = false;

    public PetScreen() {
        super(Component.translatable("pets.eomcraft_tweaks.title"));
    }

    @Override
    protected void init() {
        this.left = (this.width - W) / 2;
        this.top = (this.height - H) / 2 + 8;
        this.rebuild();
    }

    private PetPackets.Entry selectedEntry() {
        List<PetPackets.Entry> entries = ClientPets.state().entries();
        for (PetPackets.Entry e : entries) {
            if (e.id().equals(selected)) {
                return e;
            }
        }
        if (!entries.isEmpty()) {
            selected = entries.get(0).id();
            return entries.get(0);
        }
        selected = null;
        return null;
    }

    public void rebuild() {
        if (this.nameBox != null) {
            this.draftName = this.nameBox.getValue();
        }
        this.clearWidgets();
        this.nameBox = null;

        this.addRenderableWidget(new CoffeeButton(
            this.left + W - 28, this.top + 5, 20, 14, Component.literal("↻"),
            () -> ClientPets.send(PetPackets.Kind.REFRESH, null, "")
        ));

        if (!ClientPets.received()) {
            return;
        }
        if (tab == Tab.STORED) {
            this.buildStored();
        } else {
            this.buildNearby();
        }
    }

    private void buildStored() {
        PetPackets.Sync state = ClientPets.state();
        this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, state.entries().size() - LIST_ROWS));
        PetPackets.Entry entry = this.selectedEntry();
        if (entry == null) {
            return;
        }

        if (!entry.id().equals(this.draftFor)) {
            this.draftFor = entry.id();
            this.draftName = entry.name();
            this.confirmRelease = false;
        }

        int x = this.left + SIDE;
        boolean summoned = entry.id().equals(state.summoned());
        UUID id = entry.id();

        this.addRenderableWidget(new CoffeeButton(
            x, this.top + 136, 58, 16,
            Component.translatable(summoned ? "pets.eomcraft_tweaks.recall" : "pets.eomcraft_tweaks.summon"),
            () -> ClientPets.send(summoned ? PetPackets.Kind.RECALL : PetPackets.Kind.SUMMON, id, "")
        ));

        CoffeeButton ride = new CoffeeButton(
            x + 62, this.top + 136, 58, 16,
            Component.translatable(entry.rideable() ? "pets.eomcraft_tweaks.ride" : "pets.eomcraft_tweaks.not_rideable"),
            () -> {
                ClientPets.send(PetPackets.Kind.RIDE, id, "");
                this.onClose();
            }
        );
        ride.active = entry.rideable();
        this.addRenderableWidget(ride);

        this.nameBox = new EditBox(this.font, x + 4, this.top + 159, 76, 10, Component.translatable("pets.eomcraft_tweaks.rename_hint"));
        this.nameBox.setBordered(false);
        this.nameBox.setMaxLength(32);
        this.nameBox.setTextColor(CoffeeGui.TEXT);
        this.nameBox.setValue(this.draftName);
        this.nameBox.setHint(Component.translatable("pets.eomcraft_tweaks.rename_hint").withStyle(s -> s.withColor(CoffeeGui.TEXT_MUTED)));
        this.addRenderableWidget(this.nameBox);
        this.addRenderableWidget(new CoffeeButton(
            x + 86, this.top + 155, 34, 16, Component.translatable("pets.eomcraft_tweaks.rename"), this::submitRename
        ));

        this.addRenderableWidget(new CoffeeButton(
            x, this.top + 174, SIDE_W, 16,
            Component.translatable(this.confirmRelease ? "pets.eomcraft_tweaks.release_confirm" : "pets.eomcraft_tweaks.release"),
            () -> {
                if (this.confirmRelease) {
                    this.confirmRelease = false;
                    ClientPets.send(PetPackets.Kind.RELEASE, id, "");
                } else {
                    this.confirmRelease = true;
                    this.rebuild();
                }
            },
            true
        ));
    }

    private void submitRename() {
        PetPackets.Entry entry = this.selectedEntry();
        if (entry != null && this.nameBox != null) {
            ClientPets.send(PetPackets.Kind.RENAME, entry.id(), this.nameBox.getValue().trim());
        }
    }

    private void buildNearby() {
        PetPackets.Sync state = ClientPets.state();
        List<PetPackets.Nearby> nearby = state.nearby();
        this.scrollNearby = Mth.clamp(this.scrollNearby, 0, Math.max(0, nearby.size() - NEARBY_ROWS));
        boolean full = state.entries().size() >= state.max();

        for (int i = 0; i < NEARBY_ROWS && i + this.scrollNearby < nearby.size(); i++) {
            PetPackets.Nearby pet = nearby.get(i + this.scrollNearby);
            CoffeeButton store = new CoffeeButton(
                this.left + W - 62, this.top + 35 + i * ROW, 48, 15,
                Component.translatable("pets.eomcraft_tweaks.store"),
                () -> ClientPets.send(PetPackets.Kind.STORE, null, String.valueOf(pet.entityId()))
            );
            store.active = !full;
            this.addRenderableWidget(store);
        }
    }

    // ---------------------------------------------------------------- 렌더

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        this.renderTabs(g, mouseX, mouseY);
        CoffeeGui.panel(g, this.left, this.top, W, H);

        if (!ClientPets.received()) {
            this.centered(g, Component.translatable("pets.eomcraft_tweaks.loading"), this.left + W / 2, this.top + H / 2 - 4, CoffeeGui.TEXT_MUTED);
        } else if (tab == Tab.STORED) {
            this.renderStored(g, mouseX, mouseY);
        } else {
            this.renderNearby(g);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderStored(GuiGraphics g, int mouseX, int mouseY) {
        PetPackets.Sync state = ClientPets.state();
        List<PetPackets.Entry> entries = state.entries();
        this.centered(
            g, Component.translatable("pets.eomcraft_tweaks.header", entries.size(), state.max()),
            this.left + W / 2, this.top + 8, CoffeeGui.TEXT_TITLE
        );

        int lx = this.left + 10;
        int ly = this.top + 22;
        CoffeeGui.inset(g, lx, ly, 130, LIST_ROWS * ROW + 6);
        if (entries.isEmpty()) {
            int y = ly + (LIST_ROWS * ROW + 6) / 2 - 10;
            for (var line : this.font.split(Component.translatable("pets.eomcraft_tweaks.empty"), 118)) {
                g.drawCenteredString(this.font, line, lx + 65, y, CoffeeGui.TEXT_MUTED);
                y += 10;
            }
        }

        for (int i = 0; i < LIST_ROWS && i + this.scroll < entries.size(); i++) {
            PetPackets.Entry e = entries.get(i + this.scroll);
            int y = ly + 3 + i * ROW;
            boolean isSelected = e.id().equals(selected);
            boolean hovered = mouseX >= lx + 2 && mouseX < lx + 128 && mouseY >= y && mouseY < y + ROW - 1;
            if (isSelected) {
                g.fill(lx + 2, y, lx + 128, y + ROW - 1, CoffeeGui.BUTTON);
            } else if (hovered) {
                g.fill(lx + 2, y, lx + 128, y + ROW - 1, CoffeeGui.BUTTON_DISABLED);
            }

            boolean summoned = e.id().equals(state.summoned());
            String name = ClientPets.displayName(e.type(), e.name()).getString();
            int color = summoned ? CoffeeGui.TEXT_GOOD : (isSelected ? CoffeeGui.TEXT_TITLE : CoffeeGui.TEXT);
            g.drawString(this.font, this.font.plainSubstrByWidth(name, 100), lx + 6, y + 5, color, false);
            if (summoned) {
                g.drawString(this.font, "●", lx + 116, y + 5, CoffeeGui.TEXT_GOOD, false);
            }
        }
        this.scrollHint(g, entries.size(), LIST_ROWS, this.scroll, lx + 120, ly + 3);

        PetPackets.Entry entry = this.selectedEntry();
        int x = this.left + SIDE;
        CoffeeGui.inset(g, x, this.top + 22, SIDE_W, 78);
        if (entry == null) {
            this.centered(g, Component.translatable("pets.eomcraft_tweaks.select"), x + SIDE_W / 2, this.top + 57, CoffeeGui.TEXT_MUTED);
            return;
        }

        this.renderPreview(g, entry, x, this.top + 22, mouseX, mouseY);

        boolean summoned = entry.id().equals(state.summoned());
        Component name = ClientPets.displayName(entry.type(), entry.name());
        this.centered(g, Component.literal(this.font.plainSubstrByWidth(name.getString(), SIDE_W)), x + SIDE_W / 2, this.top + 104, CoffeeGui.TEXT_TITLE);
        Component info = Component.translatable(
            "pets.eomcraft_tweaks.health", Math.round(entry.health()), Math.round(entry.maxHealth())
        );
        this.centered(g, info, x + SIDE_W / 2, this.top + 114, CoffeeGui.TEXT_HEALTH);
        Component sub = summoned
            ? Component.translatable("pets.eomcraft_tweaks.summoned")
            : ClientPets.typeName(entry.type());
        this.centered(g, sub, x + SIDE_W / 2, this.top + 124, summoned ? CoffeeGui.TEXT_GOOD : CoffeeGui.TEXT_MUTED);

        CoffeeGui.inset(g, x, this.top + 155, 82, 16);
    }

    private void renderPreview(GuiGraphics g, PetPackets.Entry entry, int x, int y, int mouseX, int mouseY) {
        LivingEntity living = ClientPets.preview(entry);
        if (living == null) {
            this.centered(g, Component.literal("?"), x + SIDE_W / 2, y + 35, CoffeeGui.TEXT_MUTED);
            return;
        }

        int cx = x + SIDE_W / 2;
        int feet = y + 70;
        float size = Math.max(living.getBbHeight(), living.getBbWidth());
        int scale = (int) Mth.clamp(56.0F / Math.max(size, 0.3F), 6.0F, 40.0F);
        g.enableScissor(x + 1, y + 1, x + SIDE_W - 1, y + 77);
        try {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                g, cx, feet, scale, (float) (cx - mouseX), (float) (feet - 30 - mouseY), living
            );
        } catch (Throwable ignored) {
        }
        g.disableScissor();
    }

    private void renderNearby(GuiGraphics g) {
        PetPackets.Sync state = ClientPets.state();
        List<PetPackets.Nearby> nearby = state.nearby();
        this.centered(g, Component.translatable("pets.eomcraft_tweaks.nearby_header"), this.left + W / 2, this.top + 8, CoffeeGui.TEXT_TITLE);
        boolean full = state.entries().size() >= state.max();
        this.centered(
            g,
            full ? Component.translatable("pets.eomcraft_tweaks.full", state.max())
                : Component.translatable("pets.eomcraft_tweaks.nearby_hint", state.entries().size(), state.max()),
            this.left + W / 2, this.top + 20, full ? CoffeeGui.TEXT_BAD : CoffeeGui.TEXT_MUTED
        );

        int lx = this.left + 10;
        int ly = this.top + 32;
        CoffeeGui.inset(g, lx, ly, W - 20, NEARBY_ROWS * ROW + 6);
        if (nearby.isEmpty()) {
            this.centered(g, Component.translatable("pets.eomcraft_tweaks.nearby_empty"), this.left + W / 2, ly + (NEARBY_ROWS * ROW + 6) / 2 - 4, CoffeeGui.TEXT_MUTED);
        }

        for (int i = 0; i < NEARBY_ROWS && i + this.scrollNearby < nearby.size(); i++) {
            PetPackets.Nearby pet = nearby.get(i + this.scrollNearby);
            int y = ly + 3 + i * ROW;
            g.drawString(this.font, this.font.plainSubstrByWidth(pet.name(), 110), lx + 6, y + 4, CoffeeGui.TEXT, false);
            String type = ClientPets.typeName(pet.type()).getString();
            g.drawString(this.font, this.font.plainSubstrByWidth(type, 80), lx + 122, y + 4, CoffeeGui.TEXT_MUTED, false);
        }
        this.scrollHint(g, nearby.size(), NEARBY_ROWS, this.scrollNearby, this.left + W - 14, ly + 3);
    }

    private void renderTabs(GuiGraphics g, int mouseX, int mouseY) {
        for (Tab t : Tab.values()) {
            int x = this.tabX(t);
            int y = this.top - 14;
            boolean open = t == tab;
            boolean hovered = this.isOverTab(t, mouseX, mouseY);
            CoffeeGui.button(g, x, y, TAB_W, 18, open ? CoffeeGui.BUTTON_HOVER : (hovered ? CoffeeGui.BUTTON : CoffeeGui.BUTTON_DISABLED));
            Component label = Component.translatable(t.key);
            g.drawString(this.font, label, x + (TAB_W - this.font.width(label)) / 2, y + 4, open ? CoffeeGui.TEXT_TITLE : CoffeeGui.TEXT_MUTED, false);
        }
    }

    private int tabX(Tab t) {
        return this.left + 6 + t.ordinal() * (TAB_W + 2);
    }

    private boolean isOverTab(Tab t, double mouseX, double mouseY) {
        int x = this.tabX(t);
        return mouseX >= x && mouseX < x + TAB_W && mouseY >= this.top - 14 && mouseY < this.top;
    }

    private void centered(GuiGraphics g, Component text, int cx, int y, int color) {
        g.drawString(this.font, text, cx - this.font.width(text) / 2, y, color, false);
    }

    private void scrollHint(GuiGraphics g, int size, int rows, int scroll, int x, int y) {
        if (size > rows) {
            if (scroll > 0) {
                g.drawString(this.font, "▲", x, y, CoffeeGui.TEXT_MUTED, false);
            }
            if (scroll + rows < size) {
                g.drawString(this.font, "▼", x, y + rows * ROW - 8, CoffeeGui.TEXT_MUTED, false);
            }
        }
    }

    // ---------------------------------------------------------------- 입력

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (Tab t : Tab.values()) {
                if (t != tab && this.isOverTab(t, mouseX, mouseY)) {
                    tab = t;
                    ClientPets.send(PetPackets.Kind.REFRESH, null, "");
                    this.rebuild();
                    return true;
                }
            }

            if (tab == Tab.STORED && ClientPets.received()) {
                int lx = this.left + 10;
                int ly = this.top + 25;
                if (mouseX >= lx + 2 && mouseX < lx + 128 && mouseY >= ly && mouseY < ly + LIST_ROWS * ROW) {
                    int index = (int) ((mouseY - ly) / ROW) + this.scroll;
                    List<PetPackets.Entry> entries = ClientPets.state().entries();
                    if (index >= 0 && index < entries.size() && !Objects.equals(selected, entries.get(index).id())) {
                        selected = entries.get(index).id();
                        this.rebuild();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int step = delta > 0.0 ? -1 : 1;
        if (tab == Tab.STORED) {
            this.scroll += step;
        } else {
            this.scrollNearby += step;
        }
        this.rebuild();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.nameBox != null && this.nameBox.isFocused()) {
            if (keyCode == 257 || keyCode == 335) {
                this.submitRename();
                return true;
            }
            if (keyCode != 256) {
                // 이름 입력 중에는 인벤토리 키 등이 화면을 닫지 않도록 한다.
                return this.nameBox.keyPressed(keyCode, scanCode, modifiers) || this.nameBox.canConsumeInput();
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private enum Tab {
        STORED("pets.eomcraft_tweaks.tab_stored"),
        NEARBY("pets.eomcraft_tweaks.tab_nearby");

        final String key;

        Tab(String key) {
            this.key = key;
        }
    }
}
