package com.minemenu.compat;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.collection.DefaultedList;

import java.util.AbstractList;

/** 1.21.5+: the off hand isn't a list in PlayerInventory any more; this one-item list reads and writes slot 40. */
public final class InvCompat {
    private InvCompat() {
    }

    public static DefaultedList<ItemStack> offHand(PlayerInventory inventory) {
        return new OffHand(inventory);
    }

    private static final class OffHand extends DefaultedList<ItemStack> {
        OffHand(PlayerInventory inventory) {
            super(new AbstractList<>() {
                @Override
                public ItemStack get(int index) {
                    return inventory.getStack(PlayerInventory.OFF_HAND_SLOT);
                }

                @Override
                public ItemStack set(int index, ItemStack stack) {
                    ItemStack old = inventory.getStack(PlayerInventory.OFF_HAND_SLOT);
                    inventory.setStack(PlayerInventory.OFF_HAND_SLOT, stack);
                    return old;
                }

                @Override
                public int size() {
                    return 1;
                }
            }, ItemStack.EMPTY);
        }
    }
}
