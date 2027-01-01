package com.example.solarage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Shift + right click takes a block of this mod apart; a plain click shows the network. */
public class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        Block block = level.getBlockState(pos).getBlock();
        boolean part = block == SolarAge.PANEL || block == SolarAge.WIRE || block == SolarAge.RF_WIRE
                || block == SolarAge.CRUSHER || block == SolarAge.SOLAR_FURNACE;
        boolean machine = block == SolarAge.CONVERTER || block == SolarAge.ACCUMULATOR;
        if (player == null || !player.mayBuild() || !(part || machine)) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;

        if (!player.isShiftKeyDown()) {
            if (part && block != SolarAge.RF_WIRE) server.sendOverlayMessage(Network.scan(level, pos).describe(level));
            return InteractionResult.SUCCESS;
        }
        ItemStack drop = new ItemStack(block);
        long energy = 0;
        if (level.getBlockEntity(pos) instanceof AccumulatorEntity a) energy = a.storage.amount;
        if (energy > 0) {
            long stored = energy;
            CustomData.update(DataComponents.CUSTOM_DATA, drop, tag -> tag.putLong("energy", stored));
        }
        level.removeBlock(pos, false);
        Block.popResource(level, pos, drop);
        return InteractionResult.SUCCESS;
    }
}
