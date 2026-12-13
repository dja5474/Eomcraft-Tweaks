package com.eomcraft.tweaks.refine;

import com.eomcraft.tweaks.ParryConfig;
import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries.Keys;
import org.jetbrains.annotations.NotNull;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE)
public final class NaturalGrades {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(
        Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, "eomcraft_tweaks"
    );
    public static final RegistryObject<Codec<NaturalGrades.ChestLoot>> CHEST_LOOT = LOOT_MODIFIERS.register(
        "natural_grade", () -> NaturalGrades.ChestLoot.CODEC.get()
    );

    public static void grade(ItemStack stack, RandomSource random) {
        if (!stack.isEmpty() && (Boolean)ParryConfig.NATURAL_GRADES.get() && RefineGrade.of(stack) == null && Refining.canRefine(stack)) {
            int worn = (Integer)ParryConfig.NATURAL_WORN.get();
            int common = (Integer)ParryConfig.NATURAL_COMMON.get();
            int rare = (Integer)ParryConfig.NATURAL_RARE.get();
            int total = worn + common + rare;
            if (total > 0) {
                int roll = random.nextInt(total);
                RefineGrade grade = roll < worn ? RefineGrade.COMMON : (roll < worn + common ? RefineGrade.UNCOMMON : RefineGrade.RARE);
                grade.apply(stack, random.nextInt(RefineStats.variants(stack, grade)));
            }
        }
    }

    @SubscribeEvent
    public static void onCrafted(ItemCraftedEvent event) {
        if (!event.getEntity().level().isClientSide) {
            grade(event.getCrafting(), event.getEntity().getRandom());
        }
    }

    private NaturalGrades() {
    }

    public static class ChestLoot extends LootModifier {
        static final Supplier<Codec<NaturalGrades.ChestLoot>> CODEC = Suppliers.memoize(
            () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, NaturalGrades.ChestLoot::new))
        );

        public ChestLoot(LootItemCondition[] conditions) {
            super(conditions);
        }

        @NotNull
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            ResourceLocation table = context.getQueriedLootTableId();
            if (table != null && table.getPath().contains("chest")) {
                ObjectListIterator var4 = loot.iterator();

                while (var4.hasNext()) {
                    ItemStack stack = (ItemStack)var4.next();
                    NaturalGrades.grade(stack, context.getRandom());
                }
            }

            return loot;
        }

        public Codec<? extends IGlobalLootModifier> codec() {
            return CODEC.get();
        }
    }
}
