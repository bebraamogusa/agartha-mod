package com.agartha.worldgen;

import com.agartha.Agartha;
import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AgarthaWorldgen {
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Agartha.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Agartha.MODID);
    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, Agartha.MODID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, Agartha.MODID);
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITIES = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, Agartha.MODID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Agartha.MODID);

    public static final Supplier<StructureType<CityStructure>> CITY = STRUCTURES.register("city", () -> () -> CityStructure.CODEC);
    public static final Supplier<StructurePieceType> CITY_PIECE = PIECES.register("city", () -> (context, tag) -> new CityPiece(tag));
    public static final Supplier<StructurePlacementType<OriginPlacement>> ORIGIN = PLACEMENTS.register("origin", () -> () -> OriginPlacement.CODEC);
    public static final Supplier<Feature<NoneFeatureConfiguration>> RUINS = FEATURES.register("ruins",
        () -> new AgarthaRuinsFeature(NoneFeatureConfiguration.CODEC));

    static {
        DENSITIES.register("city_terrain", () -> CityTerrain.CODEC.codec());
        DENSITIES.register("frontier_height", () -> FrontierHeight.CODEC.codec());
        DENSITIES.register("frontier_density", () -> FrontierDensity.CODEC.codec());
        BIOME_SOURCES.register("frontier", () -> FrontierBiomes.CODEC);
    }

    private AgarthaWorldgen() {
    }

    public static void register(IEventBus bus) {
        STRUCTURES.register(bus);
        PIECES.register(bus);
        PLACEMENTS.register(bus);
        DENSITIES.register(bus);
        BIOME_SOURCES.register(bus);
        FEATURES.register(bus);
    }
}
