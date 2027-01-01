package com.example.solarage;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One menu for all four blocks: the two machines have an input and an output slot. */
public class SolarMenu extends AbstractContainerMenu {
    public enum Kind { CRUSHER, FURNACE, CONVERTER, ACCUMULATOR }

    static final int DATA = 4;

    final Kind kind;
    private final Container items;
    private final ContainerData data;

    /** Client side: the values arrive from the server. */
    SolarMenu(MenuType<SolarMenu> type, Kind kind, int id, Inventory inventory) {
        this(type, kind, id, inventory, new SimpleContainer(2), new SimpleContainerData(DATA));
    }

    SolarMenu(MenuType<SolarMenu> type, Kind kind, int id, Inventory inventory, Container items, ContainerData data) {
        super(type, id);
        this.kind = kind;
        this.items = items;
        this.data = data;
        if (hasSlots()) {
            addSlot(new Slot(items, 0, 44, 35, Slot.Section.INPUT) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return PrimitiveEntity.result(kind == Kind.CRUSHER, stack.getItem()) != null;
                }
            });
            addSlot(new Slot(items, 1, 116, 35, Slot.Section.RESULT) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addStandardInventorySlots(inventory, 8, 84);
        addDataSlots(data);
    }

    boolean hasSlots() {
        return kind == Kind.CRUSHER || kind == Kind.FURNACE;
    }

    int value(int index) {
        return data.get(index);
    }

    @Override
    public boolean stillValid(Player player) {
        return items.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int own = hasSlots() ? 2 : 0;
        if (index < own) {
            if (!moveItemStackTo(stack, own, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!hasSlots() || !slots.get(0).mayPlace(stack) || !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }
}
