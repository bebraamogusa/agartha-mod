package com.agartha.worldgen;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Actual empty cave volumes and disconnected floating terrain, not decorative stand-ins. */
public record FrontierDensity(DensityFunction height) implements DensityFunction {
    public static final KeyDispatchDataCodec<FrontierDensity> CODEC=KeyDispatchDataCodec.of(
        DensityFunction.HOLDER_HELPER_CODEC.fieldOf("height").xmap(FrontierDensity::new,FrontierDensity::height)
    );

    @Override public double compute(FunctionContext c) {
        int x=c.blockX(),y=c.blockY(),z=c.blockZ();
        double result=(height.compute(c)-y)*.12;
        FrontierRegion region=FrontierRegion.at(x,z);
        if (region==FrontierRegion.CRYSTAL_CAVES) {
            double west=-(double)x;
            // Open mouth near (-752,94,0); the gently descending tube joins a dry chamber.
            if (west>=741 && west<=863 && Math.abs(z)<=6 && y>=77 && y<=105) {
                double center=98-12*FrontierRegion.smooth((west-746)/90);
                double longitudinal=Math.max(Math.max((746-west)/5,(west-858)/5),0);
                double wall=Math.max(Math.abs(z)/4.5,Math.abs(y-center)/4.2);
                result=Math.min(result,(Math.max(longitudinal,wall)-1)*3);
            }
            if (west>=832 && west<=880 && Math.abs(z)<=18 && y>=77 && y<=95) {
                double dx=(x+856)/22.0,dz=z/16.0,dy=(y-86)/6.5;
                result=Math.min(result,(dx*dx+dz*dz+dy*dy-1)*3);
            }
        } else if (region==FrontierRegion.FLOATING_ISLANDS && y>=150 && y<=210) {
            // Completely separated islands: the guaranteed first center is (8,180,1288).
            int ix=Math.floorDiv(x-8+64,128),iz=Math.floorDiv(z-1288+72,144);
            int cx=8+ix*128,cz=1288+iz*144;
            if (cz-30>=1152 && cz-30>Math.abs((long)cx)+36) {
                int cy=180+(ix==0 && iz==0 ? 0 : Math.floorMod(ix*31+iz*17,13)-6);
                double dx=(x-cx)/36.0,dz=(z-cz)/30.0,dy=(y-cy)/10.0;
                result=Math.max(result,(1-dx*dx-dz*dz-dy*dy)*5);
            }
        }
        return result;
    }

    @Override public void fillArray(double[] output,ContextProvider provider) { provider.fillAllDirectly(output,this); }
    @Override public DensityFunction mapAll(Visitor visitor) { return visitor.apply(new FrontierDensity(height.mapAll(visitor))); }
    @Override public double minValue() { return Math.min(-10,(height.minValue()-4096)*.12); }
    @Override public double maxValue() { return Math.max(10,(height.maxValue()+4096)*.12); }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
