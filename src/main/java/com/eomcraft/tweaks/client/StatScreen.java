package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.level.LevelStat;
import com.eomcraft.tweaks.network.C2SSpendStatPacket;
import com.eomcraft.tweaks.network.ParryNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class StatScreen extends Screen {
    private static final int W = 240;
    private static final int ROW = 24;
    private static final int H = 40 + LevelStat.values().length * 24 + 16;
    private static final int SHIFT_COUNT = 10;
    private final Screen parent;
    private final List<CoffeeButton> plusButtons = new ArrayList<>();
    private int left;
    private int top;

    public StatScreen(Screen parent) {
        super(Component.translatable("gui.eomcraft_tweaks.stats_title"));
        this.parent = parent;
    }

    protected void init() {
        this.left = (this.width - 240) / 2;
        this.top = (this.height - H) / 2;
        this.plusButtons.clear();

        for (LevelStat stat : LevelStat.values()) {
            int y = this.rowY(stat) + 3;
            CoffeeButton plus = new CoffeeButton(this.left + 240 - 30, y, 18, 14, Component.literal("+"), () -> this.spend(stat));
            this.plusButtons.add((CoffeeButton)this.addRenderableWidget(plus));
        }

        this.updateButtons();
    }

    private int rowY(LevelStat stat) {
        return this.top + 38 + stat.ordinal() * 24;
    }

    private void spend(LevelStat stat) {
        ParryNetwork.sendToServer(new C2SSpendStatPacket(stat.ordinal(), hasShiftDown() ? 10 : 1));
    }

    private void updateButtons() {
        boolean any = ClientLevelState.points() > 0;

        for (LevelStat stat : LevelStat.values()) {
            CoffeeButton plus = this.plusButtons.get(stat.ordinal());
            plus.visible = ClientLevelState.available(stat);
            plus.active = any;
        }
    }

    public void tick() {
        this.updateButtons();
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        CoffeeGui.panel(g, this.left, this.top, 240, H);
        g.drawCenteredString(this.font, this.title, this.left + 120, this.top + 8, 15780231);
        int points = ClientLevelState.points();
        g.drawCenteredString(
            this.font,
            Component.translatable("gui.eomcraft_tweaks.stats_points", new Object[]{points}),
            this.left + 120,
            this.top + 22,
            points > 0 ? 10474378 : 10122344
        );

        for (LevelStat stat : LevelStat.values()) {
            int y = this.rowY(stat);
            CoffeeGui.inset(g, this.left + 8, y, 224, 20);
            boolean available = ClientLevelState.available(stat);
            if (!available) {
                g.drawString(this.font, Component.translatable(stat.langKey, new Object[]{"0"}), this.left + 14, y + 6, 10122344, false);
                Component missing = Component.translatable("gui.eomcraft_tweaks.stats_missing");
                g.drawString(this.font, missing, this.left + 240 - 14 - this.font.width(missing), y + 6, 10122344, false);
            } else {
                g.drawString(this.font, LevelBadge.statText(stat, ClientLevelState.bonus(stat)), this.left + 14, y + 6, 14926502, false);
                Component spent = Component.translatable("gui.eomcraft_tweaks.stats_spent", new Object[]{ClientLevelState.spent(stat)});
                int spentX = this.left + 240 - 36 - this.font.width(spent);
                g.drawString(this.font, spent, spentX, y + 6, 14926502, false);
                Component perPoint = Component.translatable(
                    "gui.eomcraft_tweaks.stats_per_point", new Object[]{LevelBadge.value(stat, ClientLevelState.perPoint(stat))}
                );
                g.drawString(this.font, perPoint, spentX - 8 - this.font.width(perPoint), y + 6, 10122344, false);
            }
        }

        g.drawCenteredString(this.font, Component.translatable("gui.eomcraft_tweaks.stats_hint"), this.left + 120, this.top + H - 13, 10122344);
        super.render(g, mouseX, mouseY, partialTick);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    public boolean isPauseScreen() {
        return false;
    }
}
