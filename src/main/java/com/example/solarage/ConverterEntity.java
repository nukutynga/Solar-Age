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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import team.reborn.energy.api.EnergyStorage;

/**
 * Turns solar energy into RF and passes it on at once. It stores nothing:
 * RF that no neighbour accepts becomes heat, and at 100% the block explodes.
 */
public class ConverterEntity extends BlockEntity implements MenuProvider {
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> heat;
                case 1 -> output;
                case 2 -> network == null || level == null ? 0 : Math.min(MAX_INPUT, network.share(level));
                case 3 -> network == null ? 0 : network.panels().size();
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

    private static final int MAX_INPUT = 64;
    private static final int EFFICIENCY = 80;
    private static final int MAX_HEAT = 600; // 30 seconds of overflow

    private int heat;
    private int output;
    private Network network;
    private int age;

    public ConverterEntity(BlockPos pos, BlockState state) {
        super(SolarAge.CONVERTER_ENTITY, pos, state);
    }

    void tick() {
        if (!(level instanceof ServerLevel world)) return;
        if (network == null || age++ % 20 == 0) network = Network.scan(level, worldPosition);

        int input = Math.min(MAX_INPUT, network.share(level));
        int made = input * EFFICIENCY / 100;
        // efficiency drops above half heat, down to 50%
        if (heat > MAX_HEAT / 2) made = made * (MAX_HEAT * 3 / 2 - heat) / MAX_HEAT;
        output = send(made);

        if (made > output) heat++;
        else heat = Math.max(0, heat - 2);

        if (heat >= MAX_HEAT) {
            explode(world);
            return;
        }
        if (heat > MAX_HEAT * 7 / 10 && age % 10 == 0) {
            world.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1,
                    worldPosition.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.01);
            world.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 1.6f);
        }
        setChanged();
    }

    /** Offers the RF to the neighbours and returns how much they took. */
    private int send(int amount) {
        int left = amount;
        for (Direction d : Direction.values()) {
            if (left <= 0) break;
            BlockPos next = worldPosition.relative(d);
            EnergyStorage target = EnergyStorage.SIDED.find(level, next, d.getOpposite());
            if (target == null || !target.supportsInsertion()) continue;
            try (Transaction transaction = Transaction.openOuter()) {
                left -= (int) target.insert(left, transaction);
                transaction.commit();
            }
        }
        return amount - left;
    }

    /** Hurts whoever is near (6 hearts without armor) but leaves the other blocks alone. */
    private void explode(ServerLevel world) {
        double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 0.5, z = worldPosition.getZ() + 0.5;
        world.removeBlock(worldPosition, false);
        world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0, 0, 0, 0);
        world.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4f, 1f);
        // the game scales explosion damage to players with difficulty, so it is compensated here
        Difficulty difficulty = world.getDifficulty();
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(3))) {
            float damage = 12;
            if (victim instanceof ServerPlayer) {
                if (difficulty == Difficulty.EASY) damage = 22;
                else if (difficulty == Difficulty.HARD) damage = 8;
            }
            victim.hurtServer(world, world.damageSources().explosion(null, null), damage);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.literal("Преобразователь");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        // no item slots: the container is only used to check the player is still close
        SimpleContainer reach = new SimpleContainer(0) {
            @Override
            public boolean stillValid(Player user) {
                return Container.stillValidBlockEntity(ConverterEntity.this, user);
            }
        };
        return new SolarMenu(SolarAge.CONVERTER_MENU, SolarMenu.Kind.CONVERTER, id, inventory, reach, data);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("heat", heat);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        heat = input.getIntOr("heat", 0);
    }
}
