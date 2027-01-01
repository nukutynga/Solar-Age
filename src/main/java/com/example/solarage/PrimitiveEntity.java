package com.example.solarage;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
public class PrimitiveEntity extends BlockEntity {
    private static final int MAX_INTAKE = 8; // one panel is enough, more do not speed it up

    private final boolean crusher;
    private ItemStack input = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private int progress;
    private Network network;
    private int age;

    public PrimitiveEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, boolean crusher) {
        super(type, pos, state);
        this.crusher = crusher;
    }

    /** Solar energy needed per item: 30 s for crushing, 20 s for smelting. */
    private int cost() {
        return crusher ? 4800 : 3200;
    }

    private Item result(Item item) {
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

    boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && result(stack.getItem()) != null
                && (input.isEmpty() || ItemStack.isSameItemSameComponents(input, stack))
                && input.getCount() < input.getMaxStackSize();
    }

    void load(ItemStack stack) {
        int moved = Math.min(stack.getCount(), stack.getMaxStackSize() - input.getCount());
        if (input.isEmpty()) input = stack.copyWithCount(moved);
        else input.grow(moved);
        stack.shrink(moved);
        setChanged();
    }

    /** Gives the finished items; if there are none, gives the unprocessed ones back. */
    void collect(ServerPlayer player) {
        ItemStack taken = !output.isEmpty() ? output : input;
        if (taken.isEmpty()) return;
        if (taken == output) output = ItemStack.EMPTY;
        else {
            input = ItemStack.EMPTY;
            progress = 0;
        }
        if (!player.getInventory().add(taken)) Block.popResource(level, player.blockPosition(), taken);
        setChanged();
    }

    void tick() {
        if (level == null || input.isEmpty()) {
            progress = 0;
            return;
        }
        Item made = result(input.getItem());
        // room for two, because crushing can give a bonus
        if (made == null || (!output.isEmpty()
                && (output.getItem() != made || output.getCount() > output.getMaxStackSize() - 2))) return;
        if (network == null || age++ % 20 == 0) network = Network.scan(level, worldPosition);
        progress += Math.min(MAX_INTAKE, network.share(level));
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

    Component describe() {
        String name = crusher ? "Дробилка" : "Солнечная печь";
        return Component.literal(name + ": загружено " + input.getCount() + ", готово " + output.getCount()
                + ", прогресс " + progress * 100 / cost() + "%");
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
