package com.eomcraft.tweaks.refine;

import com.eomcraft.tweaks.ParryMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class RefineMenu extends AbstractContainerMenu {
    public static final int WEAPON = 0;
    public static final int STONE = 1;
    public static final int RESULT = 2;
    public static final int WEAPON_X = 27;
    public static final int STONE_X = 76;
    public static final int RESULT_X = 134;
    public static final int SLOT_Y = 47;
    public static final int INV_Y = 84;
    public static final int HOTBAR_Y = 142;
    private final Container input = new SimpleContainer(3) {
        public void setChanged() {
            super.setChanged();
            RefineMenu.this.slotsChanged(this);
        }
    };
    private final ContainerLevelAccess access;

    public RefineMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public RefineMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super((MenuType)ParryMenus.REFINE.get(), id);
        this.access = access;
        this.addSlot(new Slot(this.input, 0, 27, 47) {
            public boolean mayPlace(ItemStack stack) {
                return Refining.canRefine(stack);
            }

            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSlot(new Slot(this.input, 1, 76, 47) {
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof RefiningStoneItem;
            }
        });
        this.addSlot(new Slot(this.input, 2, 134, 47) {
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
    }

    public ContainerLevelAccess access() {
        return this.access;
    }

    public boolean canRefine() {
        return Refining.canRefine(this.input.getItem(0)) && this.input.getItem(1).getItem() instanceof RefiningStoneItem && this.input.getItem(2).isEmpty();
    }

    public boolean clickMenuButton(Player player, int button) {
        if (button == 0 && this.canRefine()) {
            ItemStack weapon = this.input.getItem(0);
            ItemStack stone = this.input.getItem(1);
            RefineGrade grade = ((RefiningStoneItem)stone.getItem()).roll(player.getRandom());
            if (grade != null) {
                grade.apply(weapon, player.getRandom().nextInt(RefineStats.variants(weapon, grade)));
            }

            stone.shrink(1);
            this.input.setItem(2, weapon);
            this.input.setItem(0, ItemStack.EMPTY);
            this.input.setChanged();
            this.access
                .execute(
                    (level, pos) -> level.playSound(
                        null, pos, grade != null ? SoundEvents.SMITHING_TABLE_USE : SoundEvents.ANVIL_DESTROY, SoundSource.BLOCKS, 1.0F, 1.0F
                    )
                );
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(
                    grade != null
                        ? Component.translatable("message.eomcraft_tweaks.refined", new Object[]{weapon.getHoverName(), grade.displayName()})
                        : Component.translatable("message.eomcraft_tweaks.refine_failed", new Object[]{weapon.getHoverName()}).withStyle(ChatFormatting.RED),
                    true
                );
            }

            this.broadcastChanges();
            return true;
        } else {
            return false;
        }
    }

    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = (Slot)this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int invStart = 3;
        int invEnd = this.slots.size();
        if (index < invStart) {
            if (!this.moveItemStackTo(stack, invStart, invEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof RefiningStoneItem) {
            if (!this.moveItemStackTo(stack, 1, 2, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!Refining.canRefine(stack)) {
                return ItemStack.EMPTY;
            }

            if (!this.moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTake(player, stack);
        return copy;
    }

    public boolean stillValid(Player player) {
        return (Boolean)this.access
            .evaluate(
                (level, pos) -> level.getBlockState(pos).is(BlockTags.ANVIL)
                    && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0,
                true
            );
    }

    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> this.clearContainer(player, this.input));
    }
}
