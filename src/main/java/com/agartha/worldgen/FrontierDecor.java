package com.agartha.worldgen;

import com.agartha.Agartha;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.DecorBlocks;
import com.agartha.registry.FrontierBlocks;
import com.agartha.teleport.AgarthaTeleport;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Sparse scenic outcrops and ruined way-shrines. Stage 10: additive, newly generated chunks
 * only, no excavation, no chunk tickets, no gates or quest structures. */
public final class FrontierDecor extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<NoiseGeneratorSettings> FRONTIER=ResourceKey.create(Registries.NOISE_SETTINGS,
        Identifier.fromNamespaceAndPath(Agartha.MODID,"frontier"));
    // One representative scenic opportunity in four fixed grid cells, not a second feature.
    private static final int[][] SCENIC_CHUNKS={{58,5},{-59,3},{3,-61},{3,58}};
    private static final int[][] RESERVE={{-856,0},{-752,0},{808,24},{832,0},{24,-824},{0,-832},
        {0,-752},{0,832},{24,836},{-24,836},{55,-824},{-55,-824},{24,850},{-24,850},{832,20}};
    private static final int[][] TRY={{8,8},{6,8},{10,8},{8,6},{8,10}};
    public FrontierDecor(){super(NoneFeatureConfiguration.CODEC);}

    private static long mix(long n){
        n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;
        n=(n^(n>>>27))*0x94d049bb133111ebL;
        return n^(n>>>31);
    }
    private static long key(long seed,int x,int z){return mix(seed^((long)x*0x9e3779b97f4a7c15L)^((long)z*0xc2b2ae3d27d4eb4fL));}
    private static long abs(int n){return Math.abs((long)n);}
    private static boolean near(int x,int z,int cx,int cz,int r){return Math.abs((long)x-cx)<=r&&Math.abs((long)z-cz)<=r;}
    private static boolean reserved(int x,int z){
        if(Math.max(abs(x),abs(z))<900||Math.min(abs(x),abs(z))<18)return true;
        if(near(x,z,0,-832,90)||near(x,z,8,1288,80)||near(x,z,68,1288,50))return true;
        for(int[] at:RESERVE)if(near(x,z,at[0],at[1],32))return true;
        return FrontierSlice.nearTrail(x,z,5);
    }
    /** Public pure selection for reproducible QA. A selected chunk can still safely have no fit. */
    public static boolean selected(long seed,int chunkX,int chunkZ){
        int x=chunkX*16+8,z=chunkZ*16+8;
        FrontierRegion region=FrontierRegion.at(x,z);
        if(region==FrontierRegion.CITY||reserved(x,z))return false;
        if(FrontierWilderness.influence(x,z)==0&&region==FrontierRegion.FLOATING_ISLANDS){
            // Preserve the verified remote beacon; the only other fixed island
            // (the tether) is reserved. New wilderness islands have no lattice.
            return chunkX==8&&chunkZ==89;
        }
        int gx=Math.floorDiv(chunkX,4),gz=Math.floorDiv(chunkZ,4);
        for(int[] at:SCENIC_CHUNKS){
            if(Math.floorDiv(at[0],4)==gx&&Math.floorDiv(at[1],4)==gz)return chunkX==at[0]&&chunkZ==at[1];
        }
        return Math.floorMod(key(seed,gx,gz),16)==Math.floorMod(chunkX,4)+4*Math.floorMod(chunkZ,4);
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
        if(!context.level().getLevel().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            ||!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator noise)||!noise.stable(FRONTIER))return false;
        int cx=context.origin().getX()>>4,cz=context.origin().getZ()>>4;
        long seed=context.level().getSeed();
        if(!selected(seed,cx,cz)||WildDiscoveries.surveyCandidate(seed,cx,cz))return false;
        FrontierSlice slice=new FrontierSlice(context.level(),context.origin());
        FrontierRegion region=actualRegion(slice,slice.minX+8,slice.minZ+8);
        if(region==FrontierRegion.CITY)return false;
        long h=key(seed,cx,cz);
        // Bounded 5 candidates favor the open center between the existing grove's four trees.
        for(int i=0;i<TRY.length;i++){
            int[] d=TRY[i==0?0:1+Math.floorMod((int)(h>>>32)+i-1,4)];
            BlockPos floor=slice.surface(slice.minX+d[0],slice.minZ+d[1]);
            if(floor==null||floor.getY()<73||floor.getY()>232||reserved(floor.getX(),floor.getZ()))continue;
            if(region==FrontierRegion.FLOATING_ISLANDS&&floor.getY()<166)continue;
            var expected=Identifier.fromNamespaceAndPath(Agartha.MODID,region.name().toLowerCase(java.util.Locale.ROOT));
            if(!context.level().getBiome(floor).unwrapKey().map(k->k.identifier().equals(expected)).orElse(false))continue;
            Plan plan=new Plan(slice,region);
            boolean fit=switch(region){
                case SILVER_FOREST -> forest(plan,floor);
                case CRYSTAL_CAVES -> crystal(plan,floor,h);
                case FROZEN_LAKE -> ice(plan,floor,(h&1)==0);
                case SOLAR_FIELDS -> solar(plan,floor);
                case FLOATING_ISLANDS -> island(plan,floor);
                default -> false;
            };
            if(fit&&plan.commit())return true;
        }
        return false;
    }

    private static FrontierRegion actualRegion(FrontierSlice slice,int x,int z){
        if(FrontierWilderness.influence(x,z)==0)return FrontierRegion.at(x,z);
        return FrontierRegion.fromBiome(slice.level.getBiome(new BlockPos(x,96,z)));
    }

    private static final class Plan {
        final FrontierSlice slice;final FrontierRegion region;
        final Map<BlockPos,BlockState> cells=new LinkedHashMap<>();
        Plan(FrontierSlice slice,FrontierRegion region){this.slice=slice;this.region=region;}
        boolean put(BlockPos p,BlockState b){
            int x=p.getX(),z=p.getZ();
            if(!slice.inside(p)||actualRegion(slice,x,z)!=region||reserved(x,z)
                ||!FrontierSlice.clear(slice.state(p))||cells.size()>=144)return false;
            cells.put(p,b);return true;
        }
        boolean tower(BlockPos floor,BlockState... blocks){
            if(floor==null||(region==FrontierRegion.FLOATING_ISLANDS&&floor.getY()<166)||!slice.fullNatural(floor.below()))return false;
            for(int y=0;y<blocks.length;y++)if(!put(floor.above(y),blocks[y]))return false;
            return true;
        }
        // Optional elements have their own complete preflight, then are merged atomically.
        void optionalTower(BlockPos floor,BlockState... blocks){
            Plan extra=new Plan(slice,region);
            if(extra.tower(floor,blocks)&&cells.size()+extra.cells.size()<=144
                &&extra.cells.keySet().stream().noneMatch(cells::containsKey))cells.putAll(extra.cells);
        }
        BlockPos at(BlockPos p,int dx,int dz){return slice.surface(p.getX()+dx,p.getZ()+dz);}
        boolean commit(){return !cells.isEmpty()&&slice.apply(cells);}
    }
    private static BlockState marble(){return AgarthaBlocks.POLISHED_MARBLE.get().defaultBlockState();}
    private static BlockState carved(){return DecorBlocks.CARVED_FRIEZE.get().defaultBlockState();}
    private static BlockState gilded(){return AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState();}
    private static BlockState eternal(){return FrontierBlocks.ETERNAL_ICE.get().defaultBlockState();}
    private static BlockState amethyst(){return Blocks.AMETHYST_BLOCK.defaultBlockState();}
    private static BlockState crystal(){return FrontierBlocks.CRYSTAL_CLUSTER.get().defaultBlockState();}

    private static boolean forest(Plan p,BlockPos f){
        // Silver-glowing remnant of a roadside shrine, weathered marble and broken flanking columns.
        if(!p.tower(f,marble(),DecorBlocks.AURORA_MOSAIC.get().defaultBlockState(),carved(),
            DecorBlocks.AURORA_CAGE_LANTERN.get().defaultBlockState()))return false;
        p.optionalTower(p.at(f,-2,0),marble(),carved());
        p.optionalTower(p.at(f,2,0),marble(),AgarthaBlocks.SOLAR_COLUMN.get().defaultBlockState(),gilded());
        p.optionalTower(p.at(f,0,-2),marble());
        return true;
    }
    private static boolean crystal(Plan p,BlockPos f,long h){
        // Faceted purple-blue outcrop, a limited single luminous aurorite core, no ore vein or loot.
        if(!p.tower(f,Blocks.CALCITE.defaultBlockState(),amethyst(),AgarthaBlocks.AURORITE.get().defaultBlockState(),
            amethyst(),amethyst(),crystal()))return false;
        int dir=(h&1)==0?1:-1;
        p.optionalTower(p.at(f,2,dir),Blocks.CALCITE.defaultBlockState(),amethyst(),amethyst(),crystal());
        p.optionalTower(p.at(f,-2,-dir),Blocks.CALCITE.defaultBlockState(),amethyst(),crystal());
        p.optionalTower(p.at(f,0,2*dir),amethyst(),crystal());
        return true;
    }
    private static BlockPos rib(BlockPos f,int across,int y,boolean alongX){
        return f.offset(alongX?across:0,y-f.getY(),alongX?0:across);
    }
    private static boolean arc(Plan p,BlockPos f,boolean alongX){
        BlockPos a=p.at(f,alongX?-4:0,alongX?0:-4),b=p.at(f,alongX?4:0,alongX?0:4);
        if(a==null||b==null||Math.abs(a.getY()-b.getY())>2||Math.abs(a.getY()-f.getY())>2||Math.abs(b.getY()-f.getY())>2)return false;
        int spring=Math.max(f.getY(),Math.max(a.getY(),b.getY()))+3;
        for(BlockPos foot:new BlockPos[]{a,b})for(int y=foot.getY();y<=spring;y++)
            if(!p.put(foot.above(y-foot.getY()),y==foot.getY()?DecorBlocks.FROSTED_MARBLE.full().get().defaultBlockState():eternal()))return false;
        for(int sign:new int[]{-1,1})for(int distance=3;distance>=1;distance--){
            int y=spring+3-distance;
            if(!p.put(rib(f,sign*distance,y,alongX),AgarthaBlocks.POLAR_GLASS.get().defaultBlockState())
                ||!p.put(rib(f,sign*distance,y+1,alongX),eternal()))return false;
        }
        return p.put(rib(f,0,spring+3,alongX),DecorBlocks.MOON_MOSAIC.get().defaultBlockState())
            &&p.put(rib(f,0,spring+4,alongX),eternal());
    }
    private static boolean ice(Plan p,BlockPos f,boolean alongX){
        // A connected nine-block frozen arch with a real open span, set around an ancient moon marker.
        if(arc(p,f,alongX))return true;
        p.cells.clear();
        // On rough slopes choose a small rooted ice-spire group rather than levelling/carving terrain.
        if(!p.tower(f,DecorBlocks.FROSTED_MARBLE.full().get().defaultBlockState(),eternal(),AgarthaBlocks.POLAR_GLASS.get().defaultBlockState(),
            DecorBlocks.MOON_MOSAIC.get().defaultBlockState(),eternal()))return false;
        p.optionalTower(p.at(f,-2,-1),DecorBlocks.FROSTED_MARBLE.full().get().defaultBlockState(),eternal(),AgarthaBlocks.POLAR_GLASS.get().defaultBlockState());
        p.optionalTower(p.at(f,2,1),DecorBlocks.FROSTED_MARBLE.full().get().defaultBlockState(),eternal());
        return true;
    }
    private static boolean solar(Plan p,BlockPos f){
        // Golden sundial ruin, with asymmetrical low rays and a supported small beacon.
        if(!p.tower(f,marble(),DecorBlocks.SUN_MOSAIC.get().defaultBlockState(),gilded(),
            DecorBlocks.SUN_CAGE_LANTERN.get().defaultBlockState()))return false;
        p.optionalTower(p.at(f,-2,0),carved(),gilded());
        p.optionalTower(p.at(f,2,0),carved());
        p.optionalTower(p.at(f,0,-2),marble());
        p.optionalTower(p.at(f,0,2),carved());
        return true;
    }
    private static boolean island(Plan p,BlockPos f){
        // Only on a remote real island's natural top, never the main ladder/observatory or air gap.
        if(!p.tower(f,FrontierBlocks.CLOUD_STONE.get().defaultBlockState(),DecorBlocks.MOON_MOSAIC.get().defaultBlockState(),
            DecorBlocks.BRONZE_PILLAR.get().defaultBlockState(),DecorBlocks.AURORA_CAGE_LANTERN.get().defaultBlockState()))return false;
        p.optionalTower(p.at(f,-2,0),FrontierBlocks.CLOUD_STONE.get().defaultBlockState(),carved());
        p.optionalTower(p.at(f,2,0),FrontierBlocks.CLOUD_STONE.get().defaultBlockState(),carved());
        return true;
    }
}
