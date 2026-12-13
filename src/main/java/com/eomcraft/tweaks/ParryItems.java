package com.eomcraft.tweaks;

import com.eomcraft.tweaks.bossrush.BossRushTicketItem;
import com.eomcraft.tweaks.level.StatResetScrollItem;
import com.eomcraft.tweaks.refine.RefineGrade;
import com.eomcraft.tweaks.refine.RefiningStoneItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ParryItems {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "eomcraft_tweaks");
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eomcraft_tweaks");
   public static final RegistryObject<Item> STAT_RESET_SCROLL = ITEMS.register("stat_reset_scroll", () -> new StatResetScrollItem((new Item.Properties()).stacksTo(16).rarity(Rarity.UNCOMMON)));
   public static final RegistryObject<Item> REFINING_STONE_LOW = ITEMS.register("refining_stone_low", () -> new RefiningStoneItem(new Item.Properties(), RefineGrade.COMMON, RefineGrade.UNCOMMON, ParryConfig.REFINE_LOW_HIGHER_CHANCE::get));
   public static final RegistryObject<Item> REFINING_STONE_MID = ITEMS.register("refining_stone_mid", () -> new RefiningStoneItem((new Item.Properties()).rarity(Rarity.UNCOMMON), RefineGrade.RARE, RefineGrade.EPIC, ParryConfig.REFINE_MID_HIGHER_CHANCE::get));
   public static final RegistryObject<Item> REFINING_STONE_HIGH = ITEMS.register("refining_stone_high", () -> new RefiningStoneItem((new Item.Properties()).rarity(Rarity.RARE), RefineGrade.LEGENDARY, RefineGrade.MYTHIC, ParryConfig.REFINE_HIGH_LOWER_CHANCE::get, ParryConfig.REFINE_HIGH_HIGHER_CHANCE::get));
   public static final RegistryObject<Item> REFINING_STONE_SHADOW = ITEMS.register("refining_stone_shadow", () -> new RefiningStoneItem((new Item.Properties()).rarity(Rarity.EPIC), (RefineGrade)null, RefineGrade.SHADOW, ParryConfig.REFINE_SHADOW_CHANCE::get));
   public static final RegistryObject<Item> BOSS_RUSH_TICKET = ITEMS.register("boss_rush_ticket", () -> new BossRushTicketItem((new Item.Properties()).stacksTo(16).rarity(Rarity.EPIC)));
   public static final Tier EMERALD = new ForgeTier(3, 750, 8.0F, 2.5F, 18, BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(new ItemLike[]{Items.EMERALD}));
   public static final List<RegistryObject<Item>> WEAPONS = new ArrayList();
   public static final RegistryObject<CreativeModeTab> WEAPONS_TAB;

   private static void weapons(String material, Tier tier) {
      for(ParryItems.WeaponType type : ParryItems.WeaponType.values()) {
         WEAPONS.add(ITEMS.register(material + "_" + type.id(), () -> new SimplyWeaponItem(tier, type, new Item.Properties())));
      }

   }

   public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
      if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
         event.accept(STAT_RESET_SCROLL);
         event.accept(BOSS_RUSH_TICKET);
      }

   }

   private ParryItems() {
   }

   static {
      weapons("stone", Tiers.STONE);
      weapons("emerald", EMERALD);
      WEAPONS_TAB = TABS.register("weapons", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.eomcraft_tweaks.weapons")).icon(() -> ((Item)((RegistryObject)WEAPONS.get(ParryItems.WeaponType.values().length + ParryItems.WeaponType.GREATAXE.ordinal())).get()).getDefaultInstance()).withTabsBefore(new ResourceKey[]{CreativeModeTabs.SPAWN_EGGS}).displayItems((params, output) -> {
            WEAPONS.forEach((w) -> output.accept((ItemLike)w.get()));
            output.accept((ItemLike)REFINING_STONE_LOW.get());
            output.accept((ItemLike)REFINING_STONE_MID.get());
            output.accept((ItemLike)REFINING_STONE_HIGH.get());
            output.accept((ItemLike)REFINING_STONE_SHADOW.get());
         }).build());
   }

   public static enum WeaponType {
      LONGSWORD(3, -2.4F),
      TWINBLADE(3, -2.0F),
      RAPIER(2, -1.8F),
      KATANA(3, -2.0F),
      SAI(0, -1.5F),
      SPEAR(3, -2.7F),
      GLAIVE(3, -2.6F),
      WARGLAIVE(3, -2.2F),
      CUTLASS(3, -2.0F),
      CLAYMORE(5, -2.8F),
      GREATAXE(6, -3.1F),
      GREATHAMMER(7, -3.2F),
      CHAKRAM(2, -3.0F),
      SCYTHE(4, -2.7F),
      HALBERD(6, -2.8F);

      public final int damage;
      public final float speed;

      private WeaponType(int damage, float speed) {
         this.damage = damage;
         this.speed = speed;
      }

      public String id() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
