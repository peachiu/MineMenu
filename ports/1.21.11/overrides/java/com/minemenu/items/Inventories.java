package com.minemenu.items;

import com.minemenu.core.WorldData;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Armor Loadouts (5 sets of armor + weapons) and Inventory Snapshots (5 whole inventories), saved per world.
 * Loading a loadout puts what you wore into your inventory first (or drops it if full).
 * Minecraft 1.21.11: items are saved with ItemStack.CODEC (the 1.21.1 NBT helpers are gone); same data layout.
 */
public final class Inventories {
    public static final int SLOTS = 5;
    private static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private Inventories() {
    }

    public static boolean has(ServerPlayerEntity player, String kind, int slot) {
        return WorldData.read(player.getEntityWorld().getServer()).contains(kind + slot);
    }

    public static void saveLoadout(ServerPlayerEntity player, int slot) {
        NbtCompound data = WorldData.read(player.getEntityWorld().getServer());
        NbtCompound gear = new NbtCompound();
        for (EquipmentSlot equipmentSlot : GEAR) {
            ItemStack stack = player.getEquippedStack(equipmentSlot);
            if (!stack.isEmpty()) {
                gear.put(equipmentSlot.getName(), encode(player, stack));
            }
        }
        data.put("loadout" + slot, gear);
        WorldData.write(player.getEntityWorld().getServer(), data);
        player.sendMessage(Text.translatable("minemenu.text.loadout_s_saved", (slot + 1)).formatted(Formatting.GREEN), true);
    }

    public static void equipLoadout(ServerPlayerEntity player, int slot) {
        NbtCompound data = WorldData.read(player.getEntityWorld().getServer());
        if (!data.contains("loadout" + slot)) {
            player.sendMessage(Text.translatable("minemenu.text.loadout_s_is_empty", (slot + 1)).formatted(Formatting.YELLOW), true);
            return;
        }
        NbtCompound gear = data.getCompoundOrEmpty("loadout" + slot);
        for (EquipmentSlot equipmentSlot : GEAR) {
            ItemStack worn = player.getEquippedStack(equipmentSlot);
            ItemStack next = gear.contains(equipmentSlot.getName())
                    ? decode(player, gear.get(equipmentSlot.getName())) : ItemStack.EMPTY;
            if (next.isEmpty()) {
                continue;
            }
            player.equipStack(equipmentSlot, next);
            if (!worn.isEmpty() && !player.getInventory().insertStack(worn)) {
                player.dropItem(worn, false);
            }
        }
        player.sendMessage(Text.translatable("minemenu.text.loadout_s_equipped", (slot + 1)).formatted(Formatting.GREEN), true);
    }

    public static void saveSnapshot(ServerPlayerEntity player, int slot) {
        NbtCompound data = WorldData.read(player.getEntityWorld().getServer());
        NbtList list = new NbtList();
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                NbtCompound entry = new NbtCompound();
                entry.putInt("Slot", i);
                entry.put("item", encode(player, stack));
                list.add(entry);
            }
        }
        data.put("snapshot" + slot, list);
        WorldData.write(player.getEntityWorld().getServer(), data);
        player.sendMessage(Text.translatable("minemenu.text.inventory_snapshot_s_saved", (slot + 1)).formatted(Formatting.GREEN), true);
    }

    public static void restoreSnapshot(ServerPlayerEntity player, int slot) {
        NbtCompound data = WorldData.read(player.getEntityWorld().getServer());
        if (!data.contains("snapshot" + slot)) {
            player.sendMessage(Text.translatable("minemenu.text.snapshot_s_is_empty", (slot + 1)).formatted(Formatting.YELLOW), true);
            return;
        }
        player.getInventory().clear();
        for (NbtElement element : data.getListOrEmpty("snapshot" + slot)) {
            if (element instanceof NbtCompound entry) {
                int i = entry.getInt("Slot", -1);
                ItemStack stack = decode(player, entry.get("item"));
                if (i >= 0 && i < player.getInventory().size() && !stack.isEmpty()) {
                    player.getInventory().setStack(i, stack);
                }
            }
        }
        player.playerScreenHandler.sendContentUpdates();
        player.sendMessage(Text.translatable("minemenu.text.inventory_snapshot_s_restored", (slot + 1)).formatted(Formatting.GREEN), true);
    }

    private static NbtElement encode(ServerPlayerEntity player, ItemStack stack) {
        return ItemStack.CODEC.encodeStart(player.getRegistryManager().getOps(NbtOps.INSTANCE), stack).getOrThrow();
    }

    private static ItemStack decode(ServerPlayerEntity player, NbtElement element) {
        if (element == null) {
            return ItemStack.EMPTY;
        }
        return ItemStack.CODEC.parse(player.getRegistryManager().getOps(NbtOps.INSTANCE), element).result().orElse(ItemStack.EMPTY);
    }
}
