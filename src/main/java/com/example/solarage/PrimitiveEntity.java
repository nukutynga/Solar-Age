package com.example.solarage;

import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Container;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A slow machine that runs directly on solar energy. */
public class PrimitiveEntity extends BlockEntity implements Container, MenuProvider {
    private static final int MAX_INTAKE = 8; // one panel is enough, more do not speed it up

    private final boolean crusher;
    private ItemStack input = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private int progress;
    private Network network;
    private int age;
    private int power;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> cost();
                case 2 -> input.isEmpty() ? idlePower() : power;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return SolarMenu.DATA;
        }
    };

    /** What the network offers while the machine is empty, so the window can show it. */
    private int idlePower() {
        if (level == null) return 0;
        if (network == null || age++ % 20 == 0) network = Network.scan(level, worldPosition);
        return Math.min(MAX_INTAKE, network.share(level));
    }

    public PrimitiveEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, boolean crusher) {
        super(type, pos, state);
        this.crusher = crusher;
    }

    /** Solar energy needed per item: 30 s for crushing, 20 s for smelting. */
    private int cost() {
        return crusher ? 4800 : 3200;
    }

    static Item result(boolean crusher, Item item) {
        if (crusher) {
            if (item == Items.RAW_IRON) return SolarAge.IRON_DUST;
            if (item == Items.RAW_GOLD) return SolarAge.GOLD_DUST;
            if (item == Items.RAW_COPPER) return SolarAge.COPPER_DUST;
            if (item == SolarAge.RAW_NIKITUNGIUM) return SolarAge.NIKITUNGIUM_DUST;
            if (item == Items.COBBLESTONE) return Items.GRAVEL;
            if (item == Items.GRAVEL) return Items.SAND;
        } else {
            if (item == Items.RAW_IRON || item == SolarAge.IRON_DUST) return Items.IRON_INGOT;
            if (item == Items.RAW_GOLD || item == SolarAge.GOLD_DUST) return Items.GOLD_INGOT;
            if (item == Items.RAW_COPPER || item == SolarAge.COPPER_DUST) return Items.COPPER_INGOT;
            if (item == SolarAge.RAW_NIKITUNGIUM || item == SolarAge.NIKITUNGIUM_DUST) return SolarAge.NIKITUNGIUM_INGOT;
            if (item == Items.SAND) return Items.GLASS;
            if (item == Items.COBBLESTONE) return Items.STONE;
        }
        return null;
    }

    @Override
    public int getContainerSize() {
        return 2;
    }

    @Override
    public boolean isEmpty() {
        return input.isEmpty() && output.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? input : output;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = getItem(slot).split(amount);
        setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack taken = getItem(slot);
        setSlot(slot, ItemStack.EMPTY);
        return taken;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        setSlot(slot, stack);
        setChanged();
    }

    private void setSlot(int slot, ItemStack stack) {
        if (slot == 0) input = stack;
        else output = stack;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && result(crusher, stack.getItem()) != null;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        input = output = ItemStack.EMPTY;
    }

    @Override
    public Component getDisplayName() {
        return Component.literal(crusher ? "Солнечная дробилка" : "Солнечная печь");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SolarMenu(crusher ? SolarAge.CRUSHER_MENU : SolarAge.FURNACE_MENU,
                crusher ? SolarMenu.Kind.CRUSHER : SolarMenu.Kind.FURNACE, id, inventory, this, data);
    }

    void tick() {
        if (level == null || input.isEmpty()) {
            progress = 0;
            return;
        }
        Item made = result(crusher, input.getItem());
        power = 0;
        // room for two, because crushing can give a bonus
        if (made == null || (!output.isEmpty()
                && (output.getItem() != made || output.getCount() > output.getMaxStackSize() - 2))) return;
        if (network == null || age++ % 20 == 0) network = Network.scan(level, worldPosition);
        power = Math.min(MAX_INTAKE, network.share(level));
        progress += power;
        if (progress < cost()) return;

        progress = 0;
        // crushing ore has a 35% chance of a second dust
        boolean ore = made == SolarAge.IRON_DUST || made == SolarAge.GOLD_DUST
                || made == SolarAge.COPPER_DUST || made == SolarAge.NIKITUNGIUM_DUST;
        int count = ore && level.getRandom().nextFloat() < 0.35f ? 2 : 1;
        if (output.isEmpty()) output = new ItemStack(made, count);
        else output.grow(count);
        input.shrink(1);
        setChanged();
    }

    /** The contents fall out when the block is removed. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level == null) return;
        if (!input.isEmpty()) Block.popResource(level, pos, input);
        if (!output.isEmpty()) Block.popResource(level, pos, output);
        input = output = ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("input", ItemStack.OPTIONAL_CODEC, input);
        out.store("output", ItemStack.OPTIONAL_CODEC, output);
        out.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        input = in.read("input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        output = in.read("output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        progress = in.getIntOr("progress", 0);
    }
}
