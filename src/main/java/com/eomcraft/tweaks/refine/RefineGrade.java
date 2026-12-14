package com.eomcraft.tweaks.refine;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public enum RefineGrade {
    COMMON(14211288),
    UNCOMMON(5635946),
    RARE(5219327),
    EPIC(12606719),
    LEGENDARY(16756782),
    MYTHIC(16730972),
    SHADOW(6169520);

    public static final String TAG = "eomcraft_refine";
    private static final Map<String, RefineGrade> BY_ID = new HashMap<>();
    public final int color;
    private final String id;

    static {
        for (RefineGrade grade : values()) {
            BY_ID.put(grade.id, grade);
        }
        BY_ID.put("unique", MYTHIC);
    }

    RefineGrade(int color) {
        this.color = color;
        this.id = this.name().toLowerCase(Locale.ROOT);
    }

    public String id() {
        return this.id;
    }

    public Component displayName() {
        return Component.translatable("refine.eomcraft_tweaks.grade." + this.id()).withStyle(s -> s.withColor(this.color));
    }

    @Nullable
    public static RefineGrade of(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        // 아이템 그림을 그릴 때마다 불리므로 문자열을 새로 만들지 않고 한 번에 찾는다.
        return tag == null ? null : BY_ID.get(tag.getString(TAG));
    }

    public void apply(ItemStack stack, int variant) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("eomcraft_refine", this.id());
        tag.putInt("eomcraft_refine_variant", variant);
    }
}
