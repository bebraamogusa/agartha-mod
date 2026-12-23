package com.agartha.registry;

import com.agartha.Agartha;
import java.util.function.Supplier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Building materials. Each entry has a matching block item with the same path. */
public final class DecorBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Agartha.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Agartha.MODID);

    public record Family(DeferredBlock<Block> full, DeferredBlock<StairBlock> stairs,
                         DeferredBlock<SlabBlock> slab, DeferredBlock<WallBlock> wall) {}

    public static final Family FROSTED_MARBLE = family("frosted_marble_tile",
        () -> AgarthaBlocks.marbleProperties().mapColor(MapColor.COLOR_LIGHT_BLUE));
    public static final Family SOLAR_MARBLE = family("solar_marble_tile", AgarthaBlocks::marbleProperties);
    public static final Family DEEP_BRICKS = family("deep_agarthan_brick",
        () -> AgarthaBlocks.marbleProperties().mapColor(MapColor.COLOR_BLUE).strength(3F, 6F));
    public static final Family BRONZE_TILES = family("ancient_bronze_tile", DecorBlocks::bronze);

    public static final DeferredBlock<Block> CARVED_FRIEZE =
        BLOCKS.registerSimpleBlock("carved_frieze", AgarthaBlocks::marbleProperties);
    public static final DeferredBlock<SlabBlock> CARVED_FRIEZE_SLAB =
        BLOCKS.registerBlock("carved_frieze_slab", SlabBlock::new, AgarthaBlocks::marbleProperties);
    public static final DeferredBlock<RotatedPillarBlock> BRONZE_PILLAR =
        BLOCKS.registerBlock("bronze_pillar", RotatedPillarBlock::new, DecorBlocks::bronze);
    public static final DeferredBlock<IronBarsBlock> BRONZE_GRILLE =
        BLOCKS.registerBlock("bronze_grille", IronBarsBlock::new, () -> bronze().noOcclusion());
    public static final DeferredBlock<TransparentBlock> AURORITE_GLASS =
        BLOCKS.registerBlock("aurorite_glass", TransparentBlock::new, AgarthaBlocks::glassProperties);
    public static final DeferredBlock<IronBarsBlock> AURORITE_GLASS_PANE =
        BLOCKS.registerBlock("aurorite_glass_pane", IronBarsBlock::new, AgarthaBlocks::glassProperties);
    public static final DeferredBlock<Block> SUN_MOSAIC =
        BLOCKS.registerSimpleBlock("sun_mosaic", AgarthaBlocks::marbleProperties);
    public static final DeferredBlock<Block> MOON_MOSAIC =
        BLOCKS.registerSimpleBlock("moon_mosaic", AgarthaBlocks::marbleProperties);
    public static final DeferredBlock<Block> AURORA_MOSAIC =
        BLOCKS.registerSimpleBlock("aurora_mosaic", AgarthaBlocks::marbleProperties);
    public static final DeferredBlock<LanternBlock> SUN_CAGE_LANTERN = lantern("sun_cage_lantern", 15);
    public static final DeferredBlock<LanternBlock> AURORA_CAGE_LANTERN = lantern("aurora_cage_lantern", 13);

    private DecorBlocks() {}

    private static Family family(String stem, Supplier<BlockBehaviour.Properties> properties) {
        var full = BLOCKS.registerSimpleBlock(stem + "s", properties);
        return new Family(full,
            BLOCKS.registerBlock(stem + "_stairs", p -> new StairBlock(full.get().defaultBlockState(), p), properties),
            BLOCKS.registerBlock(stem + "_slab", SlabBlock::new, properties),
            BLOCKS.registerBlock(stem + "_wall", WallBlock::new, () -> properties.get().forceSolidOn()));
    }

    private static BlockBehaviour.Properties bronze() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.TRUMPET)
            .sound(SoundType.COPPER).strength(3F, 6F).requiresCorrectToolForDrops();
    }

    private static DeferredBlock<LanternBlock> lantern(String name, int light) {
        return BLOCKS.registerBlock(name, LanternBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).forceSolidOn().strength(3.5F).sound(SoundType.LANTERN)
            .lightLevel(s -> light).noOcclusion().pushReaction(PushReaction.DESTROY).requiresCorrectToolForDrops());
    }

    public static void register(IEventBus bus) {
        for (var block : BLOCKS.getEntries()) {
            ITEMS.registerSimpleBlockItem(block.unwrapKey().orElseThrow().identifier().getPath(), block);
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(DecorBlocks::creativeTab);
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        }
    }
}
