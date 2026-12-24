package com.agartha.worldgen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;

/** Actual empty cave volumes and disconnected floating terrain, not decorative stand-ins. */
public record FrontierDensity(DensityFunction height, boolean columnInvariant, int columnProof,
        boolean wilderness, DensityFunction climateA,DensityFunction climateB,DensityFunction islandMass,
        DensityFunction islandAltitude,DensityFunction caveField) implements DensityFunction {
    private static final int UNCHECKED=0, VERIFIED=1, UNPROVEN=2;
    public FrontierDensity(DensityFunction height) { this(height,false); }
    public FrontierDensity(DensityFunction height,boolean columnInvariant) { this(height,columnInvariant,UNCHECKED); }
    public FrontierDensity(DensityFunction height,boolean columnInvariant,int columnProof) {
        this(height,columnInvariant,columnProof,false,DensityFunctions.constant(0),DensityFunctions.constant(0),
            DensityFunctions.constant(0),DensityFunctions.constant(0),DensityFunctions.constant(0));
    }
    private FrontierDensity(DensityFunction height,boolean columnInvariant,boolean wilderness,DensityFunction climateA,
        DensityFunction climateB,DensityFunction islandMass,DensityFunction islandAltitude,DensityFunction caveField){
        this(height,columnInvariant,UNCHECKED,wilderness,climateA,climateB,islandMass,islandAltitude,caveField);
    }
    public static final KeyDispatchDataCodec<FrontierDensity> CODEC=KeyDispatchDataCodec.of(
        RecordCodecBuilder.mapCodec(i->i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("height").forGetter(FrontierDensity::height),
            Codec.BOOL.optionalFieldOf("column_invariant",false).forGetter(FrontierDensity::columnInvariant),
            Codec.BOOL.optionalFieldOf("wilderness",false).forGetter(FrontierDensity::wilderness),
            DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("climate_a",DensityFunctions.constant(0)).forGetter(FrontierDensity::climateA),
            DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("climate_b",DensityFunctions.constant(0)).forGetter(FrontierDensity::climateB),
            DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("island_mass",DensityFunctions.constant(0)).forGetter(FrontierDensity::islandMass),
            DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("island_altitude",DensityFunctions.constant(0)).forGetter(FrontierDensity::islandAltitude),
            DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("cave_field",DensityFunctions.constant(0)).forGetter(FrontierDensity::caveField)
        ).apply(i,FrontierDensity::new))
    );
    public boolean verifiedColumns() { return columnInvariant && columnProof==VERIFIED; }

    @Override public double compute(FunctionContext c) {
        double surface=height.compute(c);
        if(!wilderness) return atHeight(c,surface,false);
        double w=FrontierWilderness.influence(c.blockX(),c.blockZ());
        if(w==0)return atHeight(c,surface,true);
        double a=climateA.compute(c),b=climateB.compute(c);
        FrontierRegion region=FrontierWilderness.regionAt(c.blockX(),c.blockZ(),a,b,w);
        double mass=(region==FrontierRegion.FLOATING_ISLANDS)?islandMass.compute(c):0;
        double altitude=(region==FrontierRegion.FLOATING_ISLANDS)?islandAltitude.compute(c):0;
        return atWildHeight(c,surface,w,a,b,mass,altitude,region);
    }

    private static double atHeight(FunctionContext c,double surface,boolean wilderness) {
        int x=c.blockX(),y=c.blockY(),z=c.blockZ();
        double result=(surface-y)*.12;
        // These exact bounds imply the western cave region. Avoid biome work for
        // every density sample outside the cave and island volumes.
        if (y>=77 && y<=105 && x>=-880 && x<=-741 && z>=-18 && z<=18) {
            double west=-(double)x;
            // Open mouth near (-752,94,0); the gently descending tube joins a dry chamber.
            if (west>=741 && west<=863 && Math.abs(z)<=6) {
                double center=98-12*FrontierRegion.smooth((west-746)/90);
                double longitudinal=Math.max(Math.max((746-west)/5,(west-858)/5),0);
                double wall=Math.max(Math.abs(z)/4.5,Math.abs(y-center)/4.2);
                result=Math.min(result,(Math.max(longitudinal,wall)-1)*3);
            }
            if (west>=832 && west<=880 && y<=95) {
                double dx=(x+856)/22.0,dz=z/16.0,dy=(y-86)/6.5;
                result=Math.min(result,(dx*dx+dz*dz+dy*dy-1)*3);
            }
        } else if (y>=150 && y<=210 && z>=1152 && z>Math.abs((long)x)) {
            // Completely separated islands: the guaranteed first center is (8,180,1288).
            int ix=Math.floorDiv(x-8+64,128),iz=Math.floorDiv(z-1288+72,144);
            int cx=8+ix*128,cz=1288+iz*144;
            if (cz-30>=1152 && cz-30>Math.abs((long)cx)+36 && (!wilderness || FrontierWilderness.fixedIsland(ix,iz))) {
                int cy=180+(ix==0 && iz==0 ? 0 : Math.floorMod(ix*31+iz*17,13)-6);
                double dx=(x-cx)/36.0,dz=(z-cz)/30.0,dy=(y-cy)/10.0;
                result=Math.max(result,(1-dx*dx-dz*dz-dy*dy)*5);
            }
        }
        return result;
    }

    private double atWildHeight(FunctionContext c,double surface,double w,double a,double b,double mass,
            double altitude,FrontierRegion region) {
        double result=atHeight(c,surface,true);
        int x=c.blockX(),y=c.blockY(),z=c.blockZ();
        if(region==FrontierRegion.FLOATING_ISLANDS && y>=154 && y<=231) {
            result=Math.max(result,FrontierWilderness.islandDensity(x,y,z,a,b,mass,altitude,w));
        } else if(region==FrontierRegion.CRYSTAL_CAVES && y>=18 && y<surface-3) {
            // 3-D seeded chambers in remote uplands; taper beneath the surface
            // and above the bedrock. Never replace the protected story tunnel.
            double depth=surface-y;
            double envelope=FrontierRegion.smooth((y-18)/13)*FrontierRegion.smooth((depth-3)/12)*w;
            if(envelope>.08) {
                double field=caveField.compute(c);
                double cutoff=.48+(1-envelope)*.30;
                if(field>cutoff)result=Math.min(result,(cutoff-field)*6);
            }
        }
        return result;
    }

    @Override public void fillArray(double[] output,ContextProvider provider) {
        if (!verifiedColumns() || !(provider instanceof NoiseChunk) || output.length==0) {
            provider.fillAllDirectly(output,this);
            return;
        }
        // NoiseChunk.forIndex orders each complete XZ plane top-down by Y.
        // Reuse the first output plane as scratch until its final densities are
        // written last. No side cache, interpolation, shared state or allocations.
        int top=provider.forIndex(0).blockY(),plane=1;
        while (plane<output.length && provider.forIndex(plane).blockY()==top) plane++;
        if (plane==output.length || output.length%plane!=0 || provider.forIndex(output.length-1).blockY()<0) {
            provider.fillAllDirectly(output,this);
            return;
        }
        if(!wilderness) {
            for (int i=0;i<plane;i++) output[i]=height.compute(provider.forIndex(i));
            for (int i=output.length-1;i>=0;i--) output[i]=atHeight(provider.forIndex(i),output[i%plane],false);
        } else {
            // Walk each XZ column through all its Y samples. All of these 2D
            // child functions were proven before this path; the intentionally
            // 3D cave field is sampled only for its relevant Y coordinates.
            // No per-cell allocation nor cross-column/world cache.
            for(int i=0;i<plane;i++) {
                FunctionContext first=provider.forIndex(i);
                double surface=height.compute(first);
                double w=FrontierWilderness.influence(first.blockX(),first.blockZ());
                if(w==0) {
                    for(int j=i;j<output.length;j+=plane) output[j]=atHeight(provider.forIndex(j),surface,true);
                } else {
                    double a=climateA.compute(first),b=climateB.compute(first);
                    var region=FrontierWilderness.regionAt(first.blockX(),first.blockZ(),a,b,w);
                    if(region==FrontierRegion.FLOATING_ISLANDS) {
                        // The verified graph guarantees the island field is column-invariant.
                        // Reuse horizontal climate, mass and altitude equations for every Y.
                        double mass=islandMass.compute(first),altitude=islandAltitude.compute(first);
                        double field=FrontierWilderness.islandField(first.blockX(),first.blockZ(),a,b,mass,w);
                        double center=FrontierWilderness.islandCenter(altitude),half=FrontierWilderness.islandHalfThickness(mass,field,center);
                        for(int j=i;j<output.length;j+=plane) {
                            FunctionContext point=provider.forIndex(j);
                            double result=atHeight(point,surface,true);
                            if(point.blockY()>=154 && point.blockY()<=231)
                                result=Math.max(result,FrontierWilderness.islandDensityAt(point.blockY(),field,center,half));
                            output[j]=result;
                        }
                    } else {
                        for(int j=i;j<output.length;j+=plane)
                            output[j]=atWildHeight(provider.forIndex(j),surface,w,a,b,0,0,region);
                    }
                }
            }
        }
        provider.forIndex(output.length-1);
    }

    // Opt-in alone is insufficient: a higher-priority datapack may replace any
    // holder under this graph. JsonOps (no RegistryOps) serializes bound holder
    // values inline. Whitelist only the recognized 2D functions, exact +0 y_scale
    // and pure arithmetic; an unknown/custom/unbound node keeps the old slow path.
    private static boolean proveColumns(DensityFunction height) {
        try {
            return DensityFunction.HOLDER_HELPER_CODEC.encodeStart(JsonOps.INSTANCE,height)
                .result().map(FrontierDensity::columnTree).orElse(false);
        } catch (RuntimeException e) {
            return false;
        }
    }
    private static boolean columnTree(JsonElement e) {
        if(e==null || e.isJsonNull())return false;
        if(e.isJsonPrimitive())return e.getAsJsonPrimitive().isNumber();
        if(!e.isJsonObject())return false;
        JsonObject o=e.getAsJsonObject();
        JsonElement id=o.get("type");
        if(id==null || !id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString())return false;
        return switch(id.getAsString()) {
            case "agartha:city_terrain" -> columnTree(o.get("input"));
            case "agartha:frontier_height" -> columnTree(o.get("input")) &&
                optionalColumn(o,"climate_a") && optionalColumn(o,"climate_b") &&
                optionalColumn(o,"relief") && optionalColumn(o,"micro");
            case "minecraft:cache_2d" -> columnTree(o.get("argument"));
            case "minecraft:add", "minecraft:mul" -> columnTree(o.get("argument1")) && columnTree(o.get("argument2"));
            case "minecraft:noise" -> {
                JsonElement y=o.get("y_scale");
                yield y!=null && y.isJsonPrimitive() && y.getAsJsonPrimitive().isNumber()
                    && Double.doubleToRawLongBits(y.getAsDouble())==0L;
            }
            default -> false;
        };
    }
    private static boolean optionalColumn(JsonObject object,String field) {
        return !object.has(field)||columnTree(object.get(field));
    }
    // Arbitrary custom 3D/interpolated density functions might depend on the
    // provider's original plane traversal. Only proven direct functions may
    // be used in the reordered XZ loop. The shipped cave field is one noise.
    private static boolean directCave(JsonElement e) {
        if(e==null||e.isJsonNull())return false;
        if(e.isJsonPrimitive())return e.getAsJsonPrimitive().isNumber();
        if(!e.isJsonObject())return false;
        JsonObject o=e.getAsJsonObject();
        JsonElement id=o.get("type");
        if(id==null||!id.isJsonPrimitive()||!id.getAsJsonPrimitive().isString())return false;
        return switch(id.getAsString()){
            case "minecraft:noise" -> true;
            case "minecraft:add","minecraft:mul" -> directCave(o.get("argument1"))&&directCave(o.get("argument2"));
            default -> false;
        };
    }
    private static boolean proveDirectCave(DensityFunction f){
        try {
            return DensityFunction.HOLDER_HELPER_CODEC.encodeStart(JsonOps.INSTANCE,f)
                .result().map(FrontierDensity::directCave).orElse(false);
        } catch(RuntimeException e){return false;}
    }


    // Immutable proof is resolved on the bound RandomState graph once and carried
    // through subsequent per-NoiseChunk visitors. It is not persisted in the codec.
    @Override public DensityFunction mapAll(Visitor visitor) {
        int proof=columnProof==UNCHECKED ? (columnInvariant&&proveColumns(height) &&
            (!wilderness || proveColumns(climateA)&&proveColumns(climateB)&&proveColumns(islandMass)&&proveColumns(islandAltitude)&&proveDirectCave(caveField))
            ?VERIFIED:UNPROVEN) : columnProof;
        return visitor.apply(new FrontierDensity(height.mapAll(visitor),columnInvariant,proof,wilderness,
            climateA.mapAll(visitor),climateB.mapAll(visitor),islandMass.mapAll(visitor),islandAltitude.mapAll(visitor),caveField.mapAll(visitor)));
    }
    @Override public double minValue() { return Math.min(-10,(height.minValue()-4096)*.12); }
    @Override public double maxValue() { return Math.max(10,(height.maxValue()+4096)*.12); }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
