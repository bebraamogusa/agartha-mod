package com.agartha.worldgen;

import com.agartha.Agartha;
import com.agartha.teleport.AgarthaTeleport;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Each feature writes only the chunk containing its placement origin. No load-time/retro-generation hook. */
public final class FrontierFeatures {
    private FrontierFeatures() {}
    private static final ResourceKey<NoiseGeneratorSettings> FRONTIER_SETTINGS = ResourceKey.create(Registries.NOISE_SETTINGS, Identifier.fromNamespaceAndPath(Agartha.MODID,"frontier"));
    private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,Agartha.MODID);

    private enum Kind {
        FOREST(FrontierRegion.SILVER_FOREST), CAVE(FrontierRegion.CRYSTAL_CAVES),
        LAKE(FrontierRegion.FROZEN_LAKE), FIELD(FrontierRegion.SOLAR_FIELDS),
        ISLAND(FrontierRegion.FLOATING_ISLANDS), TRAIL(null);
        final FrontierRegion region;
        Kind(FrontierRegion region){this.region=region;}
    }
    private static Supplier<Feature<NoneFeatureConfiguration>> add(String id,Kind kind){
        return FEATURES.register(id,()->new SliceFeature(kind));
    }
    public static final Supplier<Feature<NoneFeatureConfiguration>> SILVER_FOREST_GROVE=add("silver_forest_grove",Kind.FOREST);
    public static final Supplier<Feature<NoneFeatureConfiguration>> CRYSTAL_CAVE_ENTRANCE=add("crystal_cave_entrance",Kind.CAVE);
    public static final Supplier<Feature<NoneFeatureConfiguration>> FROZEN_LAKE_RUINS=add("frozen_lake_ruins",Kind.LAKE);
    public static final Supplier<Feature<NoneFeatureConfiguration>> SOLAR_FIELD_BLOOM=add("solar_field_bloom",Kind.FIELD);
    public static final Supplier<Feature<NoneFeatureConfiguration>> ISLAND_OBSERVATORY=add("island_observatory",Kind.ISLAND);
    public static final Supplier<Feature<NoneFeatureConfiguration>> FRONTIER_TRAIL=add("frontier_trail",Kind.TRAIL);
    public static final Supplier<Feature<NoneFeatureConfiguration>> FRONTIER_DECOR=FEATURES.register("frontier_decor",FrontierDecor::new);

    public static final Supplier<Feature<NoneFeatureConfiguration>> WILD_DISCOVERIES=FEATURES.register("wild_discoveries",WildDiscoveries::new);
    public static final Supplier<Feature<NoneFeatureConfiguration>> WILD_FAUNA=FEATURES.register("wild_fauna",com.agartha.ecosystem.WildFauna::new);

    public static void register(IEventBus bus){FEATURES.register(bus);}

    private static final class SliceFeature extends Feature<NoneFeatureConfiguration> {
        private final Kind kind;
        SliceFeature(Kind kind){super(NoneFeatureConfiguration.CODEC);this.kind=kind;}
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
            if(!context.level().getLevel().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) return false;
            // These three landmarks require the new carved/basin/floating geometry, not an old fixed preset.
            if((kind==Kind.CAVE||kind==Kind.LAKE||kind==Kind.ISLAND)
                && (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator noise)||!noise.stable(FRONTIER_SETTINGS))) return false;
            FrontierSlice slice=new FrontierSlice(context.level(),context.origin());
            if(kind.region!=null){
                int x=slice.minX+8,z=slice.minZ+8;
                FrontierRegion actual=Math.max(Math.abs((long)x),Math.abs((long)z))<=1024
                    ? FrontierRegion.at(x,z)
                    : FrontierRegion.fromBiome(context.level().getBiome(new net.minecraft.core.BlockPos(x,96,z)));
                if(actual!=kind.region)return false;
            }
            return switch(kind){
                case FOREST -> FrontierForest.place(slice,context.random());
                case CAVE -> FrontierCave.place(slice,context.random());
                case LAKE -> FrontierLake.place(slice,context.random());
                case FIELD -> FrontierSolar.place(slice,context.random());
                case ISLAND -> FrontierIsland.place(slice);
                case TRAIL -> FrontierTrail.place(slice,context.chunkGenerator() instanceof NoiseBasedChunkGenerator noise
                    && noise.stable(FRONTIER_SETTINGS));
            };
        }
    }
}

