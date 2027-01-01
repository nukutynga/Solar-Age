package com.example.solarage;

import java.util.Set;
import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.ArrayDeque;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Container;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;
import team.reborn.energy.api.base.SimpleEnergyStorage;

public class AccumulatorEntity extends BlockEntity implements MenuProvider {
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> (int) storage.amount;
                case 1 -> (int) storage.capacity;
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

    final SimpleEnergyStorage storage = new SimpleEnergyStorage(10_000, 256, 256) {
        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };

    public AccumulatorEntity(BlockPos pos, BlockState state) {
        super(SolarAge.ACCUMULATOR_ENTITY, pos, state);
    }

    private static final int OUTPUT = 256;
    /** RF lost per tick when a wire leads nowhere. */
    private static final int LEAK = 10;

    private final List<BlockPos> wires = new ArrayList<>();
    private final Map<BlockPos, Direction> consumers = new LinkedHashMap<>();
    private int age;

    /** Finds everything connected to this accumulator by RF wire. */
    private void scanWires() {
        wires.clear();
        consumers.clear();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(worldPosition);
        queue.add(worldPosition);
        while (!queue.isEmpty() && wires.size() < 512) {
            BlockPos pos = queue.poll();
            boolean self = pos.equals(worldPosition);
            for (Direction d : Direction.values()) {
                BlockPos next = pos.relative(d);
                if (level.getBlockState(next).getBlock() == SolarAge.RF_WIRE) {
                    if (seen.add(next)) {
                        wires.add(next);
                        queue.add(next);
                    }
                } else if (!self && !next.equals(worldPosition)) {
                    EnergyStorage target = EnergyStorage.SIDED.find(level, next, d.getOpposite());
                    if (target != null && target.supportsInsertion()) consumers.putIfAbsent(next, d.getOpposite());
                }
            }
        }
    }

    private void feedWires() {
        if (age++ % 10 == 0) scanWires();
        if (wires.isEmpty() || storage.amount <= 0) return;
        if (consumers.isEmpty()) {
            leak();
            return;
        }
        long budget = OUTPUT;
        for (var entry : consumers.entrySet()) {
            if (budget <= 0) break;
            EnergyStorage target = EnergyStorage.SIDED.find(level, entry.getKey(), entry.getValue());
            if (target == null) continue;
            long limit = budget;
            // accumulators only even out their charge, so energy does not bounce between them
            if (level.getBlockState(entry.getKey()).getBlock() == SolarAge.ACCUMULATOR) {
                limit = Math.min(limit, (storage.amount - target.getAmount()) / 2);
            }
            if (limit <= 0) continue;
            try (Transaction transaction = Transaction.openOuter()) {
                budget -= EnergyStorageUtil.move(storage, target, limit, transaction);
                transaction.commit();
            }
        }
    }

    /** The energy drains into the air with a few sparks at the end of the wire. */
    private void leak() {
        storage.amount -= Math.min(LEAK, storage.amount);
        setChanged();
        if (age % 10 == 0 && level instanceof ServerLevel world) {
            BlockPos end = wires.get(wires.size() - 1); // the farthest wire found
            world.sendParticles(ParticleTypes.ELECTRIC_SPARK, end.getX() + 0.5, end.getY() + 0.5,
                    end.getZ() + 0.5, 5, 0.2, 0.2, 0.2, 0.05);
            if (age % 40 == 1) {
                world.playSound(null, end, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.15f, 2f);
            }
        }
    }

    /** Feeds neighbouring consumers (from other mods for now; our machines come next). */
    void tick() {
        if (level == null) return;
        feedWires();
        for (Direction d : Direction.values()) {
            BlockPos next = worldPosition.relative(d);
            var block = level.getBlockState(next).getBlock();
            // never push back, or energy would bounce between our own blocks
            if (block == SolarAge.CONVERTER || block == SolarAge.ACCUMULATOR) continue;
            EnergyStorage target = EnergyStorage.SIDED.find(level, next, d.getOpposite());
            if (target == null) continue;
            try (Transaction transaction = Transaction.openOuter()) {
                EnergyStorageUtil.move(storage, target, 256, transaction);
                transaction.commit();
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.literal("Аккумулятор");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        // no item slots: the container is only used to check the player is still close
        SimpleContainer reach = new SimpleContainer(0) {
            @Override
            public boolean stillValid(Player user) {
                return Container.stillValidBlockEntity(AccumulatorEntity.this, user);
            }
        };
        return new SolarMenu(SolarAge.ACCUMULATOR_MENU, SolarMenu.Kind.ACCUMULATOR, id, inventory, reach, data);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("energy", storage.amount);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        storage.amount = Math.min(storage.capacity, input.getLongOr("energy", 0));
    }
}
