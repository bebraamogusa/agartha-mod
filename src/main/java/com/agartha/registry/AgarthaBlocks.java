package com.agartha.registry;

import com.agartha.Agartha;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Architectural materials for the citadel and its surrounding districts. */
public final class AgarthaBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Agartha.MODID);

    public static final DeferredBlock<Block> MARBLE = BLOCKS.registerSimpleBlock(
        "agarthan_marble", AgarthaBlocks::marbleProperties
    );
    public static final DeferredBlock<StairBlock> MARBLE_STAIRS = BLOCKS.registerBlock(
        "agarthan_marble_stairs",
        properties -> new StairBlock(MARBLE.get().defaultBlockState(), properties),
        AgarthaBlocks::marbleProperties
    );
    public static final DeferredBlock<SlabBlock> MARBLE_SLAB = BLOCKS.registerBlock(
        "agarthan_marble_slab", SlabBlock::new, AgarthaBlocks::marbleProperties
    );
    public static final DeferredBlock<WallBlock> MARBLE_WALL = BLOCKS.registerBlock(
        "agarthan_marble_wall", WallBlock::new, () -> marbleProperties().forceSolidOn()
    );

    public static final DeferredBlock<Block> POLISHED_MARBLE = BLOCKS.registerSimpleBlock("polished_agarthan_marble", AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<StairBlock> POLISHED_MARBLE_STAIRS = BLOCKS.registerBlock("polished_agarthan_marble_stairs", p -> new StairBlock(POLISHED_MARBLE.get().defaultBlockState(), p), AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<SlabBlock> POLISHED_MARBLE_SLAB = BLOCKS.registerBlock("polished_agarthan_marble_slab", SlabBlock::new, AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<WallBlock> POLISHED_MARBLE_WALL = BLOCKS.registerBlock("polished_agarthan_marble_wall", WallBlock::new, () -> marbleProperties().forceSolidOn());

    public static final DeferredBlock<Block> BRICKS = BLOCKS.registerSimpleBlock("agarthan_bricks", AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<StairBlock> BRICKS_STAIRS = BLOCKS.registerBlock("agarthan_brick_stairs", p -> new StairBlock(BRICKS.get().defaultBlockState(), p), AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<SlabBlock> BRICKS_SLAB = BLOCKS.registerBlock("agarthan_brick_slab", SlabBlock::new, AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<WallBlock> BRICKS_WALL = BLOCKS.registerBlock("agarthan_brick_wall", WallBlock::new, () -> marbleProperties().forceSolidOn());

    public static final DeferredBlock<Block> GILDED_MARBLE = BLOCKS.registerSimpleBlock("gilded_agarthan_marble", AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<StairBlock> GILDED_MARBLE_STAIRS = BLOCKS.registerBlock("gilded_agarthan_marble_stairs", p -> new StairBlock(GILDED_MARBLE.get().defaultBlockState(), p), AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<SlabBlock> GILDED_MARBLE_SLAB = BLOCKS.registerBlock("gilded_agarthan_marble_slab", SlabBlock::new, AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<WallBlock> GILDED_MARBLE_WALL = BLOCKS.registerBlock("gilded_agarthan_marble_wall", WallBlock::new, () -> marbleProperties().forceSolidOn());

    public static final DeferredBlock<Block> ROOF_TILES = BLOCKS.registerSimpleBlock("celestial_roof_tiles", AgarthaBlocks::roofProperties);

    public static final DeferredBlock<StairBlock> ROOF_TILES_STAIRS = BLOCKS.registerBlock("celestial_roof_stairs", p -> new StairBlock(ROOF_TILES.get().defaultBlockState(), p), AgarthaBlocks::roofProperties);

    public static final DeferredBlock<SlabBlock> ROOF_TILES_SLAB = BLOCKS.registerBlock("celestial_roof_slab", SlabBlock::new, AgarthaBlocks::roofProperties);

    public static final DeferredBlock<Block> CHISELED_MARBLE = stoneBlock("chiseled_agarthan_marble");

    public static final DeferredBlock<RotatedPillarBlock> SOLAR_COLUMN = BLOCKS.registerBlock("solar_column", RotatedPillarBlock::new, AgarthaBlocks::marbleProperties);

    public static final DeferredBlock<Block> SOLAR_COLUMN_BASE = stoneBlock("solar_column_base");

    public static final DeferredBlock<Block> SOLAR_COLUMN_CAPITAL = stoneBlock("solar_column_capital");

    public static final DeferredBlock<PressurePlateBlock> RUNIC_TILE = BLOCKS.registerBlock("runic_tile", p -> new PressurePlateBlock(BlockSetType.STONE, p), () ->
        BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).forceSolidOn()
            .instrument(NoteBlockInstrument.BASEDRUM).noCollision().strength(0.5F)
            .pushReaction(PushReaction.DESTROY)
            .lightLevel(s -> s.getValue(PressurePlateBlock.POWERED) ? 7 : 0));

    public static final DeferredBlock<TransparentBlock> POLAR_GLASS = BLOCKS.registerBlock("polar_glass", TransparentBlock::new, AgarthaBlocks::glassProperties);

    public static final DeferredBlock<IronBarsBlock> POLAR_GLASS_PANE = BLOCKS.registerBlock("polar_glass_pane", IronBarsBlock::new, AgarthaBlocks::glassProperties);

    public static final DeferredBlock<Block> STAR_MOSAIC = stoneBlock("star_mosaic");

    public static final DeferredBlock<Block> ANCIENT_BRONZE = BLOCKS.registerSimpleBlock("ancient_bronze", () ->
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.TRUMPET)
            .strength(3.0F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());

    public static final DeferredBlock<LanternBlock> LANTERN = BLOCKS.registerBlock("agarthan_lantern", LanternBlock::new, () ->
        BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn().strength(3.5F)
            .sound(SoundType.LANTERN).lightLevel(s -> 14).noOcclusion()
            .pushReaction(PushReaction.DESTROY).requiresCorrectToolForDrops());

    public static final DeferredBlock<TransparentBlock> AURORITE = BLOCKS.registerBlock("aurorite", TransparentBlock::new, () ->
        glassProperties().strength(1.5F, 3.0F).requiresCorrectToolForDrops().lightLevel(s -> 8));

    private AgarthaBlocks() {
    }

    private static DeferredBlock<Block> stoneBlock(String name) {
        return BLOCKS.registerSimpleBlock(name, AgarthaBlocks::marbleProperties);
    }

    private static BlockBehaviour.Properties roofProperties() {
        return marbleProperties().mapColor(MapColor.COLOR_BLUE);
    }

    private static BlockBehaviour.Properties glassProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_LIGHT_BLUE).instrument(NoteBlockInstrument.HAT)
            .strength(0.3F).sound(SoundType.GLASS).noOcclusion()
            .isValidSpawn((state, level, pos, type) -> false)
            .isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false);
    }

    private static BlockBehaviour.Properties marbleProperties() {
        // Fresh properties retain this block's own loot and translation IDs.
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.QUARTZ)
            .instrument(NoteBlockInstrument.BASEDRUM)
            .strength(2.0F, 6.0F)
            .sound(SoundType.STONE)
            .requiresCorrectToolForDrops();
    }
}
