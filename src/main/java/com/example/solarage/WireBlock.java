package com.example.solarage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WireBlock extends Block {
    public WireBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (Direction d : Direction.values()) state = state.setValue(property(d), false);
        registerDefaultState(state);
    }

    private static BooleanProperty property(Direction d) {
        return switch (d) {
            case NORTH -> BlockStateProperties.NORTH;
            case SOUTH -> BlockStateProperties.SOUTH;
            case EAST -> BlockStateProperties.EAST;
            case WEST -> BlockStateProperties.WEST;
            case UP -> BlockStateProperties.UP;
            case DOWN -> BlockStateProperties.DOWN;
        };
    }

    private static boolean connects(BlockState other) {
        return other.getBlock() == SolarAge.WIRE || other.getBlock() == SolarAge.PANEL || Network.isConsumer(other);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction d : Direction.values()) builder.add(property(d));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction d : Direction.values()) {
            BlockState other = context.getLevel().getBlockState(context.getClickedPos().relative(d));
            state = state.setValue(property(d), connects(other));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return state.setValue(property(direction), connects(neighbor));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = Block.box(6, 6, 6, 10, 10, 10);
        for (Direction d : Direction.values()) {
            if (!state.getValue(property(d))) continue;
            double x = d.getStepX(), y = d.getStepY(), z = d.getStepZ();
            shape = Shapes.or(shape, Block.box(
                    x < 0 ? 0 : x > 0 ? 10 : 6, y < 0 ? 0 : y > 0 ? 10 : 6, z < 0 ? 0 : z > 0 ? 10 : 6,
                    x < 0 ? 6 : x > 0 ? 16 : 10, y < 0 ? 6 : y > 0 ? 16 : 10, z < 0 ? 6 : z > 0 ? 16 : 10));
        }
        return shape;
    }
}
