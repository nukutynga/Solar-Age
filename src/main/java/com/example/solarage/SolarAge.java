package com.example.solarage;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class SolarAge implements ModInitializer {
    private static final List<Item> ITEMS = new ArrayList<>();

    public static final Block ORE = block("nikitungium_ore", OreBlock::new,
            BlockBehaviour.Properties.of().strength(4.5f, 3f).requiresCorrectToolForDrops().lightLevel(s -> 4));
    public static final Block QUARTZ = block("deepslate_quartz_ore", Block::new,
            BlockBehaviour.Properties.of().strength(3f).requiresCorrectToolForDrops());
    public static final Block PANEL = block("solar_panel", PanelBlock::new,
            BlockBehaviour.Properties.of().strength(1.5f).noOcclusion());
    public static final Block WIRE = block("solar_wire", WireBlock::new,
            BlockBehaviour.Properties.of().strength(0.8f).noOcclusion());
    public static final Block CONVERTER = block("converter", p -> new MachineBlock(true, p),
            BlockBehaviour.Properties.of().strength(2.5f));
    public static final Block ACCUMULATOR = block("accumulator", p -> new MachineBlock(false, p),
            BlockBehaviour.Properties.of().strength(2.5f));

    public static BlockEntityType<ConverterEntity> CONVERTER_ENTITY;
    public static BlockEntityType<AccumulatorEntity> ACCUMULATOR_ENTITY;

    @Override
    public void onInitialize() {
        item("raw_nikitungium", Item::new);
        item("nikitungium_ingot", Item::new);
        item("silicon", Item::new);
        item("wrench", p -> new WrenchItem(p.stacksTo(1)));

        CONVERTER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("converter"),
                FabricBlockEntityTypeBuilder.create(ConverterEntity::new, CONVERTER).build());
        ACCUMULATOR_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("accumulator"),
                FabricBlockEntityTypeBuilder.create(AccumulatorEntity::new, ACCUMULATOR).build());
        EnergyStorage.SIDED.registerForBlockEntity((be, side) -> be.storage, CONVERTER_ENTITY);
        EnergyStorage.SIDED.registerForBlockEntity((be, side) -> be.storage, ACCUMULATOR_ENTITY);

        for (String vein : new String[]{"nikitungium", "quartz"}) {
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
                    ResourceKey.create(Registries.PLACED_FEATURE, id(vein)));
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(output -> ITEMS.forEach(output::accept));
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("solarage", path);
    }

    private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory,
                               BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
        item(name, p -> new BlockItem(block, p.useBlockDescriptionPrefix()));
        return block;
    }

    private static void item(String name, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        ITEMS.add(Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key))));
    }
}
