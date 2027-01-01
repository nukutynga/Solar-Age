package com.example.solarage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Panels and consumers joined by solar wire. Consumers never take energy straight from a panel. */
record Network(List<BlockPos> panels, int consumers) {
    static final int PANEL_OUTPUT = 8;

    static boolean isConsumer(BlockState state) {
        Block block = state.getBlock();
        return block == SolarAge.CONVERTER || block == SolarAge.CRUSHER || block == SolarAge.SOLAR_FURNACE;
    }

    /** May energy flow between these two neighbours? One of them must be a wire, or both panels. */
    static boolean linked(BlockState from, BlockState to) {
        if (from.getBlock() == SolarAge.WIRE) {
            return to.getBlock() == SolarAge.WIRE || to.getBlock() == SolarAge.PANEL || isConsumer(to);
        }
        if (from.getBlock() == SolarAge.PANEL) {
            return to.getBlock() == SolarAge.WIRE || to.getBlock() == SolarAge.PANEL;
        }
        return isConsumer(from) && to.getBlock() == SolarAge.WIRE;
    }

    static Network scan(Level level, BlockPos start) {
        List<BlockPos> panels = new ArrayList<>();
        Set<BlockPos> consumers = new HashSet<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && seen.size() < 1024) {
            BlockPos pos = queue.poll();
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() == SolarAge.PANEL) panels.add(pos);
            if (isConsumer(state)) {
                consumers.add(pos);
                // energy does not pass through a consumer, the scan may only start at one
                if (!pos.equals(start)) continue;
            }
            for (Direction d : Direction.values()) {
                BlockPos next = pos.relative(d);
                if (linked(state, level.getBlockState(next)) && seen.add(next)) queue.add(next);
            }
        }
        return new Network(panels, consumers.size());
    }

    /** The share of one consumer. */
    int share(Level level) {
        return production(level) / Math.max(1, consumers);
    }

    /** Solar energy per tick: full under open sky by day, a quarter in rain, nothing at night. */
    int production(Level level) {
        if (!level.isBrightOutside()) return 0;
        int lit = 0;
        for (BlockPos pos : panels) {
            if (level.getBlockState(pos).getBlock() == SolarAge.PANEL && level.canSeeSky(pos.above())) lit++;
        }
        int total = lit * PANEL_OUTPUT;
        return level.isRaining() ? total / 4 : total;
    }

    Component describe(Level level) {
        return Component.literal("Сеть: панелей " + panels.size() + ", выработка " + production(level)
                + " SE/т, потребителей " + consumers);
    }
}
