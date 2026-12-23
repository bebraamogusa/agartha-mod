package com.agartha.energy;

import com.agartha.Agartha;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AgarthaMachines {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(Agartha.MODID);
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(Agartha.MODID);
    private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,Agartha.MODID);

    public static final DeferredBlock<DropExperienceBlock> SOLARITE_ORE=BLOCKS.registerBlock("solarite_ore",
        p -> new DropExperienceBlock(UniformInt.of(1,3),p), () -> ore(MapColor.TERRACOTTA_WHITE));
    public static final DeferredBlock<DropExperienceBlock> AURORITE_ORE=BLOCKS.registerBlock("aurorite_ore",
        p -> new DropExperienceBlock(UniformInt.of(2,5),p), () -> ore(MapColor.COLOR_CYAN).lightLevel(s -> 3));
    public static final DeferredBlock<SunForgeBlock> SUN_FORGE=BLOCKS.registerBlock("sun_forge",SunForgeBlock::new, () -> machine().lightLevel(s -> 3));
    public static final DeferredBlock<AuroraAltarBlock> ALTAR_OF_AURORA=BLOCKS.registerBlock("altar_of_aurora",AuroraAltarBlock::new, () -> machine().lightLevel(s -> 5));
    public static final DeferredBlock<ResonatorBlock> RESONATOR=BLOCKS.registerBlock("resonator",ResonatorBlock::new,
        () -> machine().lightLevel(s -> s.getValue(ResonatorBlock.CHARGE)*3));
    public static final DeferredItem<BlockItem> SOLARITE_ORE_ITEM=ITEMS.registerSimpleBlockItem("solarite_ore",SOLARITE_ORE);
    public static final DeferredItem<BlockItem> AURORITE_ORE_ITEM=ITEMS.registerSimpleBlockItem("aurorite_ore",AURORITE_ORE);
    public static final DeferredItem<BlockItem> SUN_FORGE_ITEM=ITEMS.registerSimpleBlockItem("sun_forge",SUN_FORGE);
    public static final DeferredItem<BlockItem> ALTAR_OF_AURORA_ITEM=ITEMS.registerSimpleBlockItem("altar_of_aurora",ALTAR_OF_AURORA);
    public static final DeferredItem<BlockItem> RESONATOR_ITEM=ITEMS.registerSimpleBlockItem("resonator",RESONATOR);

    public static final DeferredItem<Item> RAW_SOLARITE=ITEMS.registerSimpleItem("raw_solarite");
    public static final DeferredItem<Item> SOLARITE_INGOT=ITEMS.registerSimpleItem("solarite_ingot");
    public static final DeferredItem<Item> AURORITE_SHARD=ITEMS.registerSimpleItem("aurorite_shard");
    public static final DeferredItem<Item> STAR_DUST=ITEMS.registerSimpleItem("star_dust");
    public static final DeferredItem<Item> CRYSTAL_HEART=ITEMS.registerSimpleItem("crystal_heart");
    public static final DeferredItem<Item> AURORA_ESSENCE=ITEMS.registerSimpleItem("aurora_essence");
    public static final DeferredItem<Item> SOLAR_ALLOY=ITEMS.registerSimpleItem("solar_alloy");
    public static final Supplier<Feature<NoneFeatureConfiguration>> AURORA_ORES=FEATURES.register("aurora_ores",AuroraOres::new);

    private AgarthaMachines(){}
    private static BlockBehaviour.Properties ore(MapColor color){
        return BlockBehaviour.Properties.of().mapColor(color).strength(3.0F,3.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }
    private static BlockBehaviour.Properties machine(){
        // Moving or breaking a resonator must never produce an item carrying stored charge.
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F,6.0F).sound(SoundType.COPPER)
            .requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK);
    }
    public static void register(IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);FEATURES.register(bus);
        bus.addListener(AgarthaMachines::addToCreativeTab);
    }
    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey()==CreativeModeTabs.NATURAL_BLOCKS){
            e.accept(SOLARITE_ORE_ITEM.get()); e.accept(AURORITE_ORE_ITEM.get());
        }
        if(e.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS){
            e.accept(SUN_FORGE_ITEM.get()); e.accept(ALTAR_OF_AURORA_ITEM.get());e.accept(RESONATOR_ITEM.get());
        }
        if(e.getTabKey()==CreativeModeTabs.INGREDIENTS){
            e.accept(RAW_SOLARITE.get());e.accept(SOLARITE_INGOT.get());e.accept(AURORITE_SHARD.get());
            e.accept(STAR_DUST.get());e.accept(CRYSTAL_HEART.get());e.accept(AURORA_ESSENCE.get());e.accept(SOLAR_ALLOY.get());
        }
    }
}
