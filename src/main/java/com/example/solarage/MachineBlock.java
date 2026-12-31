package com.example.solarage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Converter or accumulator. */
public class MachineBlock extends Block implements EntityBlock {
    private final boolean converter;

    public MachineBlock(boolean converter, Properties properties) {
        super(properties);
        this.converter = converter;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return converter ? new ConverterEntity(pos, state) : new AccumulatorEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (world, pos, blockState, be) -> {
            if (be instanceof ConverterEntity c) c.tick();
            else if (be instanceof AccumulatorEntity a) a.tick();
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            if (level.getBlockEntity(pos) instanceof ConverterEntity c) server.sendOverlayMessage(c.describe());
            if (level.getBlockEntity(pos) instanceof AccumulatorEntity a) server.sendOverlayMessage(a.describe());
        }
        return InteractionResult.SUCCESS;
    }

    /** A block removed with the wrench keeps its charge. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        long energy = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLongOr("energy", 0);
        if (level.getBlockEntity(pos) instanceof AccumulatorEntity a) a.storage.amount = energy;
        if (level.getBlockEntity(pos) instanceof ConverterEntity c) c.storage.amount = energy;
    }
}
