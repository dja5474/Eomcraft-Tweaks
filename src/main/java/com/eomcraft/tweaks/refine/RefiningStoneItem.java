package com.eomcraft.tweaks.refine;

import java.util.List;
import java.util.function.IntSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class RefiningStoneItem extends Item {
    private final RefineGrade lower;
    private final RefineGrade higher;
    private final IntSupplier lowerChance;
    private final IntSupplier higherChance;

    public RefiningStoneItem(Properties properties, RefineGrade lower, RefineGrade higher, IntSupplier higherChance) {
        this(properties, lower, higher, null, higherChance);
    }

    public RefiningStoneItem(Properties properties, RefineGrade lower, RefineGrade higher, IntSupplier lowerChance, IntSupplier higherChance) {
        super(properties);
        this.lower = lower;
        this.higher = higher;
        this.lowerChance = lowerChance;
        this.higherChance = higherChance;
    }

    public RefineGrade roll(RandomSource random) {
        int r = random.nextInt(100);
        int high = this.higherChance();
        if (r < high) {
            return this.higher;
        } else {
            return r < high + this.lowerChance() ? this.lower : null;
        }
    }

    private int higherChance() {
        return get(this.higherChance);
    }

    private int lowerChance() {
        if (this.lower == null) {
            return 0;
        } else {
            return this.lowerChance == null ? 100 - this.higherChance() : Math.min(get(this.lowerChance), 100 - this.higherChance());
        }
    }

    private static int get(IntSupplier chance) {
        try {
            return chance.getAsInt();
        } catch (IllegalStateException configNotLoaded) {
            return 0;
        }
    }

    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        int high = this.higherChance();
        int low = this.lowerChance();
        int fail = 100 - high - low;
        MutableComponent grades = Component.empty();
        if (this.lower != null) {
            grades.append(this.lower.displayName())
                .append(Component.literal(" " + low + "%").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(" / ").withStyle(ChatFormatting.GRAY))
                .append(this.higher.displayName())
                .append(Component.literal(" " + high + "%").withStyle(ChatFormatting.GRAY));
            if (fail > 0) {
                grades.append(Component.translatable("item.eomcraft_tweaks.refining_stone.fail", new Object[]{fail}).withStyle(ChatFormatting.RED));
            }
        } else {
            grades.append(this.higher.displayName())
                .append(Component.translatable("item.eomcraft_tweaks.refining_stone.success", new Object[]{high}).withStyle(ChatFormatting.GRAY));
        }

        tooltip.add(Component.translatable("item.eomcraft_tweaks.refining_stone.grades", new Object[]{grades}).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.eomcraft_tweaks.refining_stone.desc").withStyle(ChatFormatting.DARK_GRAY));
    }
}
