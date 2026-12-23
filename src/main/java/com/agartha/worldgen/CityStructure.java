package com.agartha.worldgen;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

public final class CityStructure extends Structure {
    public static final MapCodec<CityStructure> CODEC = simpleCodec(CityStructure::new);
    public static final int FLOOR_Y = 88;
    public static final BlockPos ARRIVAL = new BlockPos(0, Causeway.deck(152) + 1, 152);

    public CityStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return Optional.of(new GenerationStub(CityPiece.CENTER, builder -> builder.addPiece(new CityPiece(CityPiece.BOX))));
    }

    @Override
    public StructureType<?> type() {
        return AgarthaWorldgen.CITY.get();
    }
}
