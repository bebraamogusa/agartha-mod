package com.agartha.worldgen;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

public final class OriginPlacement extends StructurePlacement {
    public static final MapCodec<OriginPlacement> CODEC = MapCodec.unit(OriginPlacement::new);
    private static final int GRID = 16; // spacing must be 2 * ChunkGenerator.createReferences range (8) so every chunk gets a reference

    public OriginPlacement() {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, 0, Optional.empty());
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        // The entire footprint spans chunks X -8..7 and Z -10..15.
        return x == 0 && (z == -GRID || z == 0 || z == GRID);
    }

    @Override
    public StructurePlacementType<?> type() {
        return AgarthaWorldgen.ORIGIN.get();
    }
}
