package com.agartha.worldgen;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

public record CityTerrain(DensityFunction input) implements DensityFunction {
    public static final KeyDispatchDataCodec<CityTerrain> CODEC = KeyDispatchDataCodec.of(
        DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").xmap(CityTerrain::new, CityTerrain::input)
    );

    private static double smooth(double t) {
        t = Math.clamp(t, 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    @Override
    public double compute(FunctionContext context) {
        double x = context.blockX();
        double z = context.blockZ();
        double radius = Math.max(Math.abs(x), Math.abs(z));

        // fold on |natural - 88| (knee 16/4): outer land can never sit below the flat city floor, so the blend cuts no trench
        double dev = input.compute(context) - 88.0;
        dev = Math.sqrt(dev * dev + 16.0) - 4.0;

        double blend = smooth((radius - 215.0) / 140.0);

        // mountain ring: leaves the plateau edge at 215, crests at 400, gone by 620
        double ridge = smooth((radius - 215.0) / 185.0) * (1.0 - smooth((radius - 400.0) / 220.0));

        // even 8+4 lobes, phase-shifted: mirrored across every axis (no seam), min 0.44 so lobes never collapse
        double ridgeHeight = 0.0;
        if (ridge != 0.0) {
            double theta = Math.atan2(z, x);
            double peaks = 0.72 + 0.18 * Math.cos(8.0 * theta + 0.5) + 0.10 * Math.cos(4.0 * theta - 0.9);
            ridgeHeight = 85.0 * ridge * peaks;
        }

        // Ease the square plateau into foothills outside the structure footprint.
        double clearance = Math.max(Math.abs(x)-124, Math.max(-156-z,z-240));
        double foothillWeight = smooth(clearance/36) * (1-smooth((radius-210)/100));
        double foothills = foothillWeight == 0.0 ? 0.0 : foothillWeight
            * (10+5*Math.sin(x*.061+z*.035)+4*Math.cos(z*.077-x*.019));
        return 88.0 + dev * blend + ridgeHeight + foothills;
    }

    @Override
    public void fillArray(double[] output, ContextProvider provider) {
        provider.fillAllDirectly(output, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new CityTerrain(input.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return 88.0;
    }

    @Override
    public double maxValue() {
        double swing = Math.max(Math.abs(input.maxValue() - 88.0), Math.abs(input.minValue() - 88.0));
        return 88.0 + swing + 85.0 + 19.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
