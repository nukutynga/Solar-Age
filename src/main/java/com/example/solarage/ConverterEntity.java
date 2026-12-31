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

/** Solar energy in, RF out. A tiny buffer: if RF has nowhere to go, it heats up. */
public class ConverterEntity extends BlockEntity {
    private static final int MAX_INPUT = 64;
    private static final int EFFICIENCY = 80;
    private static final int MAX_HEAT = 600; // 30 seconds of overflow

    final SimpleEnergyStorage storage = new SimpleEnergyStorage(1000, 0, 1000) {
        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    private int heat;
    private boolean shutDown;
    private int output;
    private Network network;
    private int age;

    public ConverterEntity(BlockPos pos, BlockState state) {
        super(SolarAge.CONVERTER_ENTITY, pos, state);
    }

    void tick() {
        if (level == null) return;
        if (network == null || age++ % 20 == 0) network = Network.scan(level, worldPosition);
        push();

        // converters on one network share the energy
        int input = shutDown ? 0 : Math.min(MAX_INPUT, network.production(level) / Math.max(1, network.converters()));
        int made = input * EFFICIENCY / 100;
        if (heat > MAX_HEAT / 2) made = made * (MAX_HEAT * 3 / 2 - heat) / MAX_HEAT;
        int accepted = (int) Math.min(made, storage.capacity - storage.amount);
        storage.amount += accepted;
        output = accepted;
        push();

        if (made > accepted) heat = Math.min(MAX_HEAT, heat + 1);
        else heat = Math.max(0, heat - 2);
        if (heat >= MAX_HEAT) shutDown = true;
        else if (heat <= MAX_HEAT * 3 / 10) shutDown = false;
        setChanged();
    }

    private void push() {
        for (Direction d : Direction.values()) {
            if (storage.amount <= 0) return;
            BlockPos next = worldPosition.relative(d);
            if (level.getBlockState(next).getBlock() == SolarAge.CONVERTER) continue;
            EnergyStorage target = EnergyStorage.SIDED.find(level, next, d.getOpposite());
            if (target == null) continue;
            try (Transaction transaction = Transaction.openOuter()) {
                EnergyStorageUtil.move(storage, target, 1000, transaction);
                transaction.commit();
            }
        }
    }

    Component describe() {
        return Component.literal("Преобразователь: " + output + " RF/т, буфер " + storage.amount + "/1000, нагрев "
                + heat * 100 / MAX_HEAT + "%" + (shutDown ? " — ОСТАНОВЛЕН, остывает" : ""));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("energy", storage.amount);
        output.putInt("heat", heat);
        output.putBoolean("shutdown", shutDown);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        storage.amount = input.getLongOr("energy", 0);
        heat = input.getIntOr("heat", 0);
        shutDown = input.getBooleanOr("shutdown", false);
    }
}
