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
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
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
    public static final Block RF_WIRE = block("rf_wire", RfWireBlock::new,
            BlockBehaviour.Properties.of().strength(0.8f).noOcclusion());
    public static final Block CONVERTER = block("converter", p -> new MachineBlock(true, p),
            BlockBehaviour.Properties.of().strength(2.5f));
    public static final Block ACCUMULATOR = block("accumulator", p -> new MachineBlock(false, p),
            BlockBehaviour.Properties.of().strength(2.5f));

    public static final Block CRUSHER = block("crusher", p -> new PrimitiveBlock(true, p),
            BlockBehaviour.Properties.of().strength(2.5f));
    public static final Block SOLAR_FURNACE = block("solar_furnace", p -> new PrimitiveBlock(false, p),
            BlockBehaviour.Properties.of().strength(2.5f));

    public static final MenuType<SolarMenu> CRUSHER_MENU = menu("crusher", SolarMenu.Kind.CRUSHER);
    public static final MenuType<SolarMenu> FURNACE_MENU = menu("solar_furnace", SolarMenu.Kind.FURNACE);
    public static final MenuType<SolarMenu> CONVERTER_MENU = menu("converter", SolarMenu.Kind.CONVERTER);
    public static final MenuType<SolarMenu> ACCUMULATOR_MENU = menu("accumulator", SolarMenu.Kind.ACCUMULATOR);

    public static Item RAW_NIKITUNGIUM;
    public static Item NIKITUNGIUM_INGOT;
    public static Item IRON_DUST;
    public static Item GOLD_DUST;
    public static Item COPPER_DUST;
    public static Item NIKITUNGIUM_DUST;
    public static BlockEntityType<PrimitiveEntity> CRUSHER_ENTITY;
    public static BlockEntityType<PrimitiveEntity> FURNACE_ENTITY;
    public static BlockEntityType<ConverterEntity> CONVERTER_ENTITY;
    public static BlockEntityType<AccumulatorEntity> ACCUMULATOR_ENTITY;

    @Override
    public void onInitialize() {
        RAW_NIKITUNGIUM = item("raw_nikitungium", Item::new);
        NIKITUNGIUM_INGOT = item("nikitungium_ingot", Item::new);
        IRON_DUST = item("iron_dust", Item::new);
        GOLD_DUST = item("gold_dust", Item::new);
        COPPER_DUST = item("copper_dust", Item::new);
        NIKITUNGIUM_DUST = item("nikitungium_dust", Item::new);
        item("silicon", Item::new);
        item("wrench", p -> new WrenchItem(p.stacksTo(1)));

        CONVERTER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("converter"),
                FabricBlockEntityTypeBuilder.create(ConverterEntity::new, CONVERTER).build());
        ACCUMULATOR_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("accumulator"),
                FabricBlockEntityTypeBuilder.create(AccumulatorEntity::new, ACCUMULATOR).build());
        CRUSHER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("crusher"),
                FabricBlockEntityTypeBuilder.<PrimitiveEntity>create(
                        (pos, state) -> new PrimitiveEntity(CRUSHER_ENTITY, pos, state, true), CRUSHER).build());
        FURNACE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("solar_furnace"),
                FabricBlockEntityTypeBuilder.<PrimitiveEntity>create(
                        (pos, state) -> new PrimitiveEntity(FURNACE_ENTITY, pos, state, false), SOLAR_FURNACE).build());
        EnergyStorage.SIDED.registerForBlockEntity((be, side) -> be.storage, ACCUMULATOR_ENTITY);

        for (String vein : new String[]{"nikitungium", "quartz"}) {
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
                    ResourceKey.create(Registries.PLACED_FEATURE, id(vein)));
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(output -> ITEMS.forEach(output::accept));
    }

    private static MenuType<SolarMenu> menu(String name, SolarMenu.Kind kind) {
        @SuppressWarnings("unchecked")
        MenuType<SolarMenu>[] type = new MenuType[1];
        type[0] = new MenuType<>((containerId, inventory) -> new SolarMenu(type[0], kind, containerId, inventory),
                FeatureFlagSet.of());
        return Registry.register(BuiltInRegistries.MENU, id(name), type[0]);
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

    private static Item item(String name, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
        ITEMS.add(item);
        return item;
    }
}
