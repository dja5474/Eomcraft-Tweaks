package com.eomcraft.tweaks.refine;

import java.util.Locale;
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
    public final int color;

    RefineGrade(int color) {
        this.color = color;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("refine.eomcraft_tweaks.grade." + this.id()).withStyle(s -> s.withColor(this.color));
    }

    @Nullable
    public static RefineGrade of(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("eomcraft_refine")) {
            String id = tag.getString("eomcraft_refine");
            if (id.equals("unique")) {
                id = "mythic";
            }

            for (RefineGrade grade : values()) {
                if (grade.id().equals(id)) {
                    return grade;
                }
            }

            return null;
        } else {
            return null;
        }
    }

    public void apply(ItemStack stack, int variant) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("eomcraft_refine", this.id());
        tag.putInt("eomcraft_refine_variant", variant);
    }
}
