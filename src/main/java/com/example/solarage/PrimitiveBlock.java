package com.example.solarage;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Crusher or solar furnace. Used without a window: click with items to load, empty handed to collect. */
public class PrimitiveBlock extends Block implements EntityBlock {
    private final boolean crusher;

    public PrimitiveBlock(boolean crusher, Properties properties) {
        super(properties);
        this.crusher = crusher;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PrimitiveEntity(crusher ? SolarAge.CRUSHER_ENTITY : SolarAge.FURNACE_ENTITY, pos, state, crusher);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (world, pos, blockState, be) -> {
            if (be instanceof PrimitiveEntity machine) machine.tick();
        };
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof PrimitiveEntity machine && machine.accepts(stack)) {
            if (player instanceof ServerPlayer server) {
                machine.load(stack);
                server.sendOverlayMessage(machine.describe());
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof PrimitiveEntity machine) {
            machine.collect(server);
            server.sendOverlayMessage(machine.describe());
        }
        return InteractionResult.SUCCESS;
    }
}
