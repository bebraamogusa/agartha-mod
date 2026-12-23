package com.agartha.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Real registry-backed biome source; nothing is injected into the Overworld. */
public final class FrontierBiomes extends BiomeSource {
    public static final MapCodec<FrontierBiomes> CODEC=RecordCodecBuilder.mapCodec(i -> i.group(
        Biome.CODEC.fieldOf("city").forGetter(s->s.city),
        Biome.CODEC.fieldOf("silver_forest").forGetter(s->s.silverForest),
        Biome.CODEC.fieldOf("crystal_caves").forGetter(s->s.crystalCaves),
        Biome.CODEC.fieldOf("frozen_lake").forGetter(s->s.frozenLake),
        Biome.CODEC.fieldOf("solar_fields").forGetter(s->s.solarFields),
        Biome.CODEC.fieldOf("floating_islands").forGetter(s->s.floatingIslands)
    ).apply(i,FrontierBiomes::new));

    private final Holder<Biome> city,silverForest,crystalCaves,frozenLake,solarFields,floatingIslands;

    private FrontierBiomes(Holder<Biome> city,Holder<Biome> silverForest,Holder<Biome> crystalCaves,
            Holder<Biome> frozenLake,Holder<Biome> solarFields,Holder<Biome> floatingIslands) {
        this.city=city;
        this.silverForest=silverForest;
        this.crystalCaves=crystalCaves;
        this.frozenLake=frozenLake;
        this.solarFields=solarFields;
        this.floatingIslands=floatingIslands;
    }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }

    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(city,silverForest,crystalCaves,frozenLake,solarFields,floatingIslands);
    }

    @Override public Holder<Biome> getNoiseBiome(int quartX,int quartY,int quartZ,Climate.Sampler sampler) {
        return switch(FrontierRegion.at(QuartPos.toBlock(quartX),QuartPos.toBlock(quartZ))) {
            case CITY -> city;
            case SILVER_FOREST -> silverForest;
            case CRYSTAL_CAVES -> crystalCaves;
            case FROZEN_LAKE -> frozenLake;
            case SOLAR_FIELDS -> solarFields;
            case FLOATING_ISLANDS -> floatingIslands;
        };
    }
}
