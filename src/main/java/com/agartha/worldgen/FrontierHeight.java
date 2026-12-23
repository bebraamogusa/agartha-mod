package com.agartha.worldgen;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Additive frontier profile; the existing CityTerrain and ring remain exact inside r=620. */
public record FrontierHeight(DensityFunction input) implements DensityFunction {
    public static final KeyDispatchDataCodec<FrontierHeight> CODEC=KeyDispatchDataCodec.of(
        DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").xmap(FrontierHeight::new,FrontierHeight::input)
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
        return terrain+(roadY-terrain)*trail;
    }

    @Override public void fillArray(double[] output,ContextProvider provider) { provider.fillAllDirectly(output,this); }
    @Override public DensityFunction mapAll(Visitor visitor) { return visitor.apply(new FrontierHeight(input.mapAll(visitor))); }
    @Override public double minValue() { return Math.min(input.minValue(),48); }
    @Override public double maxValue() { return Math.max(input.maxValue()+60,180); }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
