package com.eomcraft.tweaks.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Saint's Dragons(Ivy) 대화창과 같은 텍스처·연출을 쓰는 상인 대화창.
 * 상자가 아래에서 미끄러져 올라오고, 글자가 한 자씩 찍히며, 카메라가 상인 쪽으로 돌아간다.
 *
 * <p>서버가 이미 연 거래창({@link MerchantScreen}) 대신 먼저 보여 준다. 거래는 서버에서 이미 시작된 상태이므로
 * "거래하자"는 그 거래창을 그대로 보여 주고, 닫으면 거래도 닫힌다.
 */
@OnlyIn(Dist.CLIENT)
public class VillagerDialogueScreen extends Screen {
    private static final ResourceLocation TEXTURE = new ResourceLocation("saintsdragons", "textures/gui/dialogue/dialogue_box.png");
    private static final SoundEvent VOICE_BLIP = SoundEvent.createVariableRangeEvent(new ResourceLocation("saintsdragons", "ivy_voice_blip"));
    private static final int BOX_W = 256;
    private static final int BOX_H = 96;
    private static final int TEXT_X = 8;
    private static final int TEXT_Y = 13;
    private static final int TEXT_W = 242;
    private static final int TEXT_COLOR = 0x3A2A1E;
    private static final int CHOICE_HOVER_COLOR = 0x2A1B12;
    private static final long SLIDE_IN_MS = 270L;
    private static final long TEXT_DELAY_MS = 120L;
    private static final long CHAR_INTERVAL_MS = 36L;
    private static final long BLIP_INTERVAL_MS = 72L;
    private static final long CAMERA_TURN_MS = 260L;
    private static final int CHOICE_MAX_W = 240;
    private static final int CHOICE_MIN_H = 16;
    private static final int CHOICE_GAP = 5;
    private static final int CHOICE_PADDING_Y = 4;
    private static final int CHOICE_BOTTOM_GAP = 10;
    private static final double MAX_DISTANCE_SQR = 8.0 * 8.0;

    private static final int CHOICE_TRADE = 0;
    private static final int CHOICE_LEAVE = 1;

    private record Option(int id, Component text) {
    }

    /** 선택지 줄바꿈 결과. 화면 크기가 바뀔 때만 다시 계산한다(매 프레임 계산하지 않음). */
    private final List<List<FormattedCharSequence>> optionLines = new ArrayList<>();
    private int optionsHeight;

    private final Entity entity;
    private final MerchantScreen tradeScreen;
    private final Component speakerName;
    private final Component text;
    /** 거래창으로 넘어가는 중이면 거래를 닫지 않는다. */
    private boolean toTrade;
    private final List<Option> options = new ArrayList<>();
    private final long boxStartTime;
    private final long textStartTime;
    private boolean textSkipped;
    private int lastBlipCodePoints;
    private long lastBlipTime;
    private boolean cameraTurnStarted;
    private boolean cameraTurnActive;
    private long cameraTurnStartTime;
    private float cameraStartYaw;
    private float cameraStartPitch;
    private float cameraTargetYaw;
    private float cameraTargetPitch;

    public VillagerDialogueScreen(Entity entity, MerchantScreen tradeScreen, Component text) {
        super(Component.translatable("dialogue.eomcraft_tweaks.villager.title"));
        this.entity = entity;
        this.tradeScreen = tradeScreen;
        this.speakerName = entity.getDisplayName();
        this.text = text;
        this.options.add(new Option(CHOICE_TRADE, Component.translatable("dialogue.eomcraft_tweaks.villager.choice.trade")));
        this.options.add(new Option(CHOICE_LEAVE, Component.translatable("dialogue.eomcraft_tweaks.villager.choice.leave")));
        long now = System.currentTimeMillis();
        this.boxStartTime = now;
        this.textStartTime = now;
    }

    @Override
    protected void init() {
        super.init();
        this.optionLines.clear();
        this.optionsHeight = 0;
        int width = this.choiceWidth();
        for (Option option : this.options) {
            List<FormattedCharSequence> lines = this.font.split(option.text(), width);
            this.optionLines.add(lines);
            this.optionsHeight += choiceHeight(lines) + (this.optionLines.size() > 1 ? CHOICE_GAP : 0);
        }
        this.beginCameraTurn();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        Entity speaker = this.speaker();
        if (speaker == null || !speaker.isAlive() || this.minecraft.player.distanceToSqr(speaker) > MAX_DISTANCE_SQR) {
            this.onClose();
        }
    }

    private Entity speaker() {
        return this.entity.isRemoved() ? null : this.entity;
    }

    // ---- 렌더링

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.updateCameraTurn();
        int boxX = (this.width - BOX_W) / 2;
        int boxY = this.boxY();
        this.renderChoices(graphics, boxY, mouseX, mouseY);
        graphics.blit(TEXTURE, boxX, boxY, 0.0F, 80.0F, BOX_W, BOX_H, 256, 256);
        graphics.drawString(this.font, this.speakerName, boxX + TEXT_X, boxY + TEXT_Y, TEXT_COLOR, false);

        String visible = this.visibleText();
        this.playVoiceBlip(visible);
        graphics.drawWordWrap(this.font, this.visibleComponent(visible), boxX + TEXT_X, boxY + TEXT_Y + 12, TEXT_W, TEXT_COLOR);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderChoices(GuiGraphics graphics, int boxY, int mouseX, int mouseY) {
        if (!this.textComplete()) {
            return;
        }

        int width = this.choiceWidth();
        int x = (this.width - width) / 2;
        int y = boxY - CHOICE_BOTTOM_GAP - this.optionsHeight;
        for (List<FormattedCharSequence> lines : this.optionLines) {
            int height = choiceHeight(lines);
            boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
            graphics.fill(x - 4, y - 2, x + width + 4, y + height + 2, hovered ? 0xAAFFF5E1 : 0x66FFF5E1);
            int lineY = y + CHOICE_PADDING_Y;
            for (FormattedCharSequence line : lines) {
                graphics.drawString(this.font, line, x, lineY, hovered ? CHOICE_HOVER_COLOR : TEXT_COLOR, false);
                lineY += 9;
            }
            y += height + CHOICE_GAP;
        }
    }

    private int choiceWidth() {
        return Math.max(80, Math.min(CHOICE_MAX_W, this.width - 32));
    }

    private static int choiceHeight(List<FormattedCharSequence> lines) {
        return Math.max(CHOICE_MIN_H, lines.size() * 9 + CHOICE_PADDING_Y * 2);
    }

    private int choiceAt(double mouseX, double mouseY) {
        int width = this.choiceWidth();
        int x = (this.width - width) / 2;
        int y = this.boxY() - CHOICE_BOTTOM_GAP - this.optionsHeight;
        for (int i = 0; i < this.optionLines.size(); i++) {
            int height = choiceHeight(this.optionLines.get(i));
            if (mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height) {
                return this.options.get(i).id();
            }
            y += height + CHOICE_GAP;
        }
        return -1;
    }

    private int boxY() {
        int target = this.height - BOX_H - 1;
        int start = this.height + 8;
        float t = Math.min(1.0F, (float) (System.currentTimeMillis() - this.boxStartTime) / SLIDE_IN_MS);
        float f = 1.0F - t;
        return Math.round(start + (target - start) * (1.0F - f * f * f));
    }

    // ---- 입력

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        if (!this.textComplete()) {
            this.skipText();
            return true;
        }

        int choice = this.choiceAt(mouseX, mouseY);
        if (choice >= 0) {
            this.choose(choice);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean advance = keyCode == 32 || keyCode == 257 || keyCode == 335;
        if (advance && !this.textComplete()) {
            this.skipText();
            return true;
        }

        // 숫자키 1, 2... 로 선택지 고르기
        int index = keyCode - 49;
        if (this.textComplete() && index >= 0 && index < this.options.size()) {
            this.choose(this.options.get(index).id());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Esc·"그럼 이만"·멀어짐: 서버에 열려 있는 거래도 닫는다(상인이 다시 자유롭게 움직임). */
    @Override
    public void onClose() {
        if (!this.toTrade && this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.closeContainer();
        } else {
            super.onClose();
        }
    }

    private void choose(int choice) {
        if (choice == CHOICE_TRADE) {
            this.toTrade = true;
            this.minecraft.setScreen(this.tradeScreen);
        } else {
            this.onClose();
        }
    }

    // ---- 타자 효과

    private String visibleText() {
        String full = this.text.getString();
        if (this.textSkipped) {
            return full;
        }

        long elapsed = System.currentTimeMillis() - this.textStartTime - TEXT_DELAY_MS;
        if (elapsed <= 0L) {
            return "";
        }

        int count = (int) (elapsed / CHAR_INTERVAL_MS);
        if (count >= full.codePointCount(0, full.length())) {
            return full;
        }
        return full.substring(0, full.offsetByCodePoints(0, count));
    }

    private Component visibleComponent(String visible) {
        int[] remaining = {visible.codePointCount(0, visible.length())};
        MutableComponent result = Component.empty();
        this.text.visit((style, text) -> {
            if (remaining[0] > 0) {
                int kept = Math.min(remaining[0], text.codePointCount(0, text.length()));
                result.append(Component.literal(text.substring(0, text.offsetByCodePoints(0, kept))).withStyle(style));
                remaining[0] -= kept;
            }
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }

    private boolean textComplete() {
        if (this.textSkipped) {
            return true;
        }
        String full = this.text.getString();
        return System.currentTimeMillis() - this.textStartTime >= TEXT_DELAY_MS + full.codePointCount(0, full.length()) * CHAR_INTERVAL_MS;
    }

    private void skipText() {
        this.textSkipped = true;
    }

    private void playVoiceBlip(String visible) {
        if (this.textSkipped || this.minecraft == null) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - this.lastBlipTime < BLIP_INTERVAL_MS) {
            return;
        }

        int shown = visible.codePointCount(0, visible.length());
        for (int i = this.lastBlipCodePoints; i < shown; i++) {
            int codePoint = visible.codePointAt(visible.offsetByCodePoints(0, i));
            if (!Character.isWhitespace(codePoint) && ".,!?;:()[]{}\"'~…".indexOf(codePoint) < 0 && i % 2 == 0) {
                // Ivy보다 낮은 음으로 주민 목소리 느낌을 낸다.
                float pitch = (float) ThreadLocalRandom.current().nextDouble(0.62, 0.74);
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(VOICE_BLIP, pitch, 0.42F));
                this.lastBlipTime = now;
                this.lastBlipCodePoints = i + 1;
                return;
            }
        }
        this.lastBlipCodePoints = shown;
    }

    // ---- 카메라

    private void beginCameraTurn() {
        Entity speaker = this.speaker();
        if (this.cameraTurnStarted || speaker == null || this.minecraft.player == null) {
            return;
        }

        Vec3 eye = this.minecraft.player.getEyePosition();
        Vec3 target = speaker.getEyePosition().add(0.0, -0.25, 0.0);
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        this.cameraStartYaw = this.minecraft.player.getYRot();
        this.cameraStartPitch = this.minecraft.player.getXRot();
        this.cameraTargetYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        this.cameraTargetPitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
        this.cameraTurnStartTime = System.currentTimeMillis();
        this.cameraTurnStarted = true;
        this.cameraTurnActive = true;
    }

    private void updateCameraTurn() {
        if (!this.cameraTurnStarted) {
            this.beginCameraTurn();
        }
        if (!this.cameraTurnActive || this.minecraft == null || this.minecraft.player == null) {
            return;
        }

        float t = Math.min(1.0F, (float) (System.currentTimeMillis() - this.cameraTurnStartTime) / CAMERA_TURN_MS);
        float eased = t < 0.5F ? 4.0F * t * t * t : 1.0F - (float) Math.pow(-2.0F * t + 2.0F, 3) / 2.0F;
        float yaw = this.cameraStartYaw + Mth.wrapDegrees(this.cameraTargetYaw - this.cameraStartYaw) * eased;
        this.minecraft.player.setYRot(yaw);
        this.minecraft.player.setYHeadRot(yaw);
        this.minecraft.player.setXRot(Mth.lerp(eased, this.cameraStartPitch, this.cameraTargetPitch));
        if (t >= 1.0F) {
            this.cameraTurnActive = false;
        }
    }
}
