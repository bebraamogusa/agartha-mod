package com.agartha.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

/** Additive frontier profile; the existing CityTerrain and ring remain exact inside r=620. */
public record FrontierHeight(DensityFunction input, boolean wilderness, DensityFunction climateA,
        DensityFunction climateB, DensityFunction relief, DensityFunction micro) implements DensityFunction {
    public FrontierHeight(DensityFunction input) {
        this(input,false,DensityFunctions.constant(0),DensityFunctions.constant(0),
            DensityFunctions.constant(0),DensityFunctions.constant(0));
    }
    public static final KeyDispatchDataCodec<FrontierHeight> CODEC=KeyDispatchDataCodec.of(
        RecordCodecBuilder.mapCodec(i->i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(FrontierHeight::input),
            Codec.BOOL.optionalFieldOf("wilderness",false).forGetter(FrontierHeight::wilderness),
            DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("climate_a",DensityFunctions.constant(0)).forGetter(FrontierHeight::climateA),
            DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("climate_b",DensityFunctions.constant(0)).forGetter(FrontierHeight::climateB),
            DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("relief",DensityFunctions.constant(0)).forGetter(FrontierHeight::relief),
            DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("micro",DensityFunctions.constant(0)).forGetter(FrontierHeight::micro)
        ).apply(i,FrontierHeight::new))
    );

    private static double smooth(double v) { return FrontierRegion.smooth(v); }

    @Override public double compute(FunctionContext c) {
        double base=input.compute(c);
        double x=c.blockX(),z=c.blockZ(),ax=Math.abs(x),az=Math.abs(z),r=Math.max(ax,az);
        if (r<=620) return base;

        // Keep diagonal boundaries gradual; the separate biome source supplies labels and surface materials.
        double spread=smooth((r-704)/64)*smooth(Math.abs(ax-az)/48);
        double shape=base;
        // A nonnegative finite base plus a zero-weight shape term is unchanged.
        // Keep the original arithmetic for unusual custom density inputs.
        if (spread != 0.0 || !Double.isFinite(base) || base < 0.0) {
            double rolling=base-88.0;
            switch (FrontierRegion.at(c.blockX(),c.blockZ())) {
                case SILVER_FOREST:
                    shape=99+rolling*.34+4*Math.sin(x*.021)*Math.cos(z*.019);
                    break;
                case CRYSTAL_CAVES:
                    double caveDistance=Math.hypot(x+850,z);
                    shape=100+rolling*.22+36*(1-smooth((caveDistance-48)/68));
                    break;
                case FROZEN_LAKE:
                    double lakeDistance=Math.hypot(x,z+832);
                    double outer=96+rolling*.24;
                    double floor=66+1.6*Math.sin(x*.085)*Math.cos(z*.061);
                    double basin=1-smooth((lakeDistance-58)/48);
                    shape=outer+(floor-outer)*basin;
                    break;
                case SOLAR_FIELDS:
                case FLOATING_ISLANDS:
                    shape=94+rolling*.15+3*Math.sin(x*.018)*Math.cos(z*.025);
                    break;
                default:
                    break;
            }
        }
        double terrain=base+(shape-base)*spread;

        // Cardinal approaches and the connecting loop. Stop the western lane at the cave mouth
        // and northern lane on shore; do not generate a road through the lake.
        double axis=1-smooth((Math.min(ax,az)-8)/20);
        double roadY=94;
        if (ax>=az && x<0) axis*=1-smooth((ax-744)/24);
        if (az>ax && z<0) {
            // A shallow shore approach ends just above the ice/water line.
            // Fade out completely before the center, leaving the basin uninterrupted.
            roadY=94-20*smooth((az-720)/56);
            axis*=1-smooth((az-772)/20);
        }
        double ring=1-smooth((Math.abs(r-640)-8)/20);
        double trail=Math.max(axis,ring)*smooth((r-620)/60);
        double legacy=terrain+(roadY-terrain)*trail;
        if (!wilderness) return legacy;
        double w=FrontierWilderness.influence(c.blockX(),c.blockZ());
        if (w==0) return legacy;
        return FrontierWilderness.terrain(c.blockX(),c.blockZ(),legacy,climateA.compute(c),climateB.compute(c),
            relief.compute(c),micro.compute(c),w);
    }

    @Override public void fillArray(double[] output,ContextProvider provider) { provider.fillAllDirectly(output,this); }
    @Override public DensityFunction mapAll(Visitor visitor) { return visitor.apply(new FrontierHeight(input.mapAll(visitor),wilderness,climateA.mapAll(visitor),climateB.mapAll(visitor),relief.mapAll(visitor),micro.mapAll(visitor))); }
    @Override public double minValue() { return Math.min(input.minValue(),48); }
    @Override public double maxValue() { return Math.max(input.maxValue()+60,180); }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
