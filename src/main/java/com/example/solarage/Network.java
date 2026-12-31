package com.example.solarage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Everything connected through solar wires (panels standing side by side connect too). */
record Network(List<BlockPos> panels, int converters) {
    static final int PANEL_OUTPUT = 8;

    static boolean conducts(BlockState state) {
        return state.getBlock() == SolarAge.WIRE || state.getBlock() == SolarAge.PANEL;
    }

    static Network scan(Level level, BlockPos start) {
        List<BlockPos> panels = new ArrayList<>();
        Set<BlockPos> converters = new HashSet<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && seen.size() < 1024) {
            BlockPos pos = queue.poll();
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() == SolarAge.PANEL) panels.add(pos);
            // energy does not pass through a converter, the scan may only start at one
            if (state.getBlock() == SolarAge.CONVERTER) {
                converters.add(pos);
                if (!pos.equals(start)) continue;
            }
            for (Direction d : Direction.values()) {
                BlockPos next = pos.relative(d);
                BlockState other = level.getBlockState(next);
                if ((conducts(other) || other.getBlock() == SolarAge.CONVERTER) && seen.add(next)) queue.add(next);
            }
        }
        return new Network(panels, converters.size());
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
                + " SE/т, преобразователей " + converters);
    }
}
