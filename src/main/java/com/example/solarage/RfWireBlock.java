package com.example.solarage;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

/** Carries RF from accumulators. Looks like the solar wire, but connects to RF blocks. */
public class RfWireBlock extends WireBlock {
    public RfWireBlock(Properties properties) {
        super(properties);
    }

    @Override
    boolean connects(BlockState other) {
        if (other.getBlock() == SolarAge.RF_WIRE || other.getBlock() == SolarAge.ACCUMULATOR) return true;
        // machines of other mods
        return other.hasBlockEntity()
                && !BuiltInRegistries.BLOCK.getKey(other.getBlock()).getNamespace().equals("solarage");
    }
}
