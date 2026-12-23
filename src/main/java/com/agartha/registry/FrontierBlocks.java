package com.agartha.registry;

import com.agartha.Agartha;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SandBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Natural building and exploration materials. Existing city registries are separate. */
public final class FrontierBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Agartha.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Agartha.MODID);

    public static final ResourceKey<ConfiguredFeature<?, ?>> SILVER_TREE =
        ResourceKey.create(Registries.CONFIGURED_FEATURE, Identifier.fromNamespaceAndPath(Agartha.MODID, "silver_spruce_tree"));
    private static final TreeGrower SILVER_GROWER =
        new TreeGrower("agartha:silver_spruce", Optional.empty(), Optional.of(SILVER_TREE), Optional.empty());

    public static final DeferredBlock<RotatedPillarBlock> SILVER_SPRUCE_LOG = BLOCKS.registerBlock(
        "silver_spruce_log", RotatedPillarBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.SNOW).instrument(NoteBlockInstrument.BASS)
            .strength(2.0F).sound(SoundType.WOOD).ignitedByLava());

    public static final DeferredBlock<UntintedParticleLeavesBlock> SILVER_SPRUCE_LEAVES = BLOCKS.registerBlock(
        "silver_spruce_leaves", p -> new UntintedParticleLeavesBlock(0.003F, ParticleTypes.SNOWFLAKE, p),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.2F)
            .randomTicks().sound(SoundType.GRASS).noOcclusion().ignitedByLava()
            .pushReaction(PushReaction.DESTROY)
            .isViewBlocking((s,l,pos) -> false).isSuffocating((s,l,pos) -> false)
            .isRedstoneConductor((s,l,pos) -> false).isValidSpawn((s,l,pos,t) -> false));

    public static final DeferredBlock<SaplingBlock> SILVER_SPRUCE_SAPLING = BLOCKS.registerBlock(
        "silver_spruce_sapling", p -> new SaplingBlock(SILVER_GROWER, p),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
            .noCollision().randomTicks().instabreak().sound(SoundType.GRASS)
            .pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<CarpetBlock> POLAR_MOSS = BLOCKS.registerBlock(
        "polar_moss", CarpetBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_CYAN).strength(0.1F).sound(SoundType.MOSS_CARPET)
            .lightLevel(s -> 4).pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<FlowerBlock> DAWN_FLOWER = BLOCKS.registerBlock(
        "dawn_flower", p -> new FlowerBlock(MobEffects.NIGHT_VISION, 5.0F, p),
        () -> flowerProperties(5));

    public static final DeferredBlock<AmethystClusterBlock> CRYSTAL_CLUSTER = BLOCKS.registerBlock(
        "crystal_cluster", p -> new AmethystClusterBlock(7.0F, 10.0F, p), () ->
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).forceSolidOn()
            .noOcclusion().sound(SoundType.AMETHYST_CLUSTER).strength(1.5F)
            .requiresCorrectToolForDrops().lightLevel(s -> 7).pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<Block> ETERNAL_ICE = BLOCKS.registerSimpleBlock(
        "eternal_ice", () -> BlockBehaviour.Properties.of().mapColor(MapColor.ICE)
            .instrument(NoteBlockInstrument.CHIME).friction(0.98F).strength(0.5F).sound(SoundType.GLASS));

    public static final DeferredBlock<SandBlock> STAR_SAND = BLOCKS.registerBlock("star_sand",
        p -> new SandBlock(new ColorRGBA(0xE2C580), p),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
            .instrument(NoteBlockInstrument.SNARE).strength(0.5F).sound(SoundType.SAND));

    public static final DeferredBlock<IceLotusBlock> ICE_LOTUS = BLOCKS.registerBlock(
        "ice_lotus", IceLotusBlock::new, () -> flowerProperties(3));

    public static final DeferredBlock<CloudStoneBlock> CLOUD_STONE = BLOCKS.registerBlock(
        "cloud_stone", CloudStoneBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASEDRUM)
            .strength(1.25F, 4.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());

    public static final DeferredItem<BlockItem> SILVER_SPRUCE_LOG_ITEM = ITEMS.registerSimpleBlockItem("silver_spruce_log", SILVER_SPRUCE_LOG);
    public static final DeferredItem<BlockItem> SILVER_SPRUCE_LEAVES_ITEM = ITEMS.registerSimpleBlockItem("silver_spruce_leaves", SILVER_SPRUCE_LEAVES);
    public static final DeferredItem<BlockItem> SILVER_SPRUCE_SAPLING_ITEM = ITEMS.registerSimpleBlockItem("silver_spruce_sapling", SILVER_SPRUCE_SAPLING);
    public static final DeferredItem<BlockItem> POLAR_MOSS_ITEM = ITEMS.registerSimpleBlockItem("polar_moss", POLAR_MOSS);
    public static final DeferredItem<BlockItem> DAWN_FLOWER_ITEM = ITEMS.registerSimpleBlockItem("dawn_flower", DAWN_FLOWER);
    public static final DeferredItem<BlockItem> CRYSTAL_CLUSTER_ITEM = ITEMS.registerSimpleBlockItem("crystal_cluster", CRYSTAL_CLUSTER);
    public static final DeferredItem<BlockItem> ETERNAL_ICE_ITEM = ITEMS.registerSimpleBlockItem("eternal_ice", ETERNAL_ICE);
    public static final DeferredItem<BlockItem> STAR_SAND_ITEM = ITEMS.registerSimpleBlockItem("star_sand", STAR_SAND);
    public static final DeferredItem<BlockItem> ICE_LOTUS_ITEM = ITEMS.registerSimpleBlockItem("ice_lotus", ICE_LOTUS);
    public static final DeferredItem<BlockItem> CLOUD_STONE_ITEM = ITEMS.registerSimpleBlockItem("cloud_stone", CLOUD_STONE);

    private FrontierBlocks() {}

    private static BlockBehaviour.Properties flowerProperties(int light) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().instabreak()
            .sound(SoundType.GRASS).lightLevel(s -> light).pushReaction(PushReaction.DESTROY);
    }

    /** A cold-weather flower: the actual survival predicate accepts stable ice as substrate. */
    public static final class IceLotusBlock extends FlowerBlock {
        public static final MapCodec<IceLotusBlock> CODEC = simpleCodec(IceLotusBlock::new);
        public IceLotusBlock(BlockBehaviour.Properties properties) {
            super(MobEffects.SLOW_FALLING, 5.0F, properties);
        }
        @Override public MapCodec<? extends FlowerBlock> codec() { return CODEC; }
        @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return super.mayPlaceOn(state, level, pos) || state.is(ETERNAL_ICE.get())
                || state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE);
        }
    }

    /** Cosmetic ambient particles run only from the client's bounded block animation sampling. */
    public static final class CloudStoneBlock extends Block {
        public static final MapCodec<CloudStoneBlock> CODEC = simpleCodec(CloudStoneBlock::new);
        public CloudStoneBlock(BlockBehaviour.Properties properties) { super(properties); }
        @Override protected MapCodec<? extends Block> codec() { return CODEC; }
        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(16) == 0 && level.isEmptyBlock(pos.above())) {
                level.addParticle(ParticleTypes.CLOUD, pos.getX()+random.nextDouble(), pos.getY()+1.02,
                    pos.getZ()+random.nextDouble(), 0.0, 0.012, 0.0);
            }
        }
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(FrontierBlocks::creativeTab);
    }

    public static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.NATURAL_BLOCKS) return;
        event.accept(SILVER_SPRUCE_LOG_ITEM.get());
        event.accept(SILVER_SPRUCE_LEAVES_ITEM.get());
        event.accept(SILVER_SPRUCE_SAPLING_ITEM.get());
        event.accept(POLAR_MOSS_ITEM.get());
        event.accept(DAWN_FLOWER_ITEM.get());
        event.accept(CRYSTAL_CLUSTER_ITEM.get());
        event.accept(ETERNAL_ICE_ITEM.get());
        event.accept(STAR_SAND_ITEM.get());
        event.accept(ICE_LOTUS_ITEM.get());
        event.accept(CLOUD_STONE_ITEM.get());
    }
}
