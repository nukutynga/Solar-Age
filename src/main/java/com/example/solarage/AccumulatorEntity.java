package com.example.solarage;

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
