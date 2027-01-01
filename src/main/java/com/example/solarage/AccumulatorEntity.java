package com.example.solarage;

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

public class AccumulatorEntity extends BlockEntity {
    final SimpleEnergyStorage storage = new SimpleEnergyStorage(10_000, 256, 256) {
        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };

    public AccumulatorEntity(BlockPos pos, BlockState state) {
        super(SolarAge.ACCUMULATOR_ENTITY, pos, state);
    }

    /** Feeds neighbouring consumers (from other mods for now; our machines come next). */
    void tick() {
        if (level == null) return;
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

    Component describe() {
        return Component.literal("Аккумулятор: " + storage.amount + " / " + storage.capacity + " RF");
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
