package com.agartha.energy;

import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.FrontierRegion;
import com.agartha.worldgen.FrontierWilderness;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Chunk-local additive ore pockets; only natural substrate in previously ungenerated frontier chunks. */
public final class AuroraOres extends Feature<NoneFeatureConfiguration> {
    public AuroraOres(){super(NoneFeatureConfiguration.CODEC);}

    /** Public pure gate used by QA and documentation; no city, no unrelated dimension. */
    public static boolean permits(FrontierRegion region,int x,int z){
        return FrontierRegion.at(x,z)==region &&
            (region==FrontierRegion.SOLAR_FIELDS || region==FrontierRegion.CRYSTAL_CAVES) &&
            Math.max(Math.abs((long)x),Math.abs((long)z))>=704L;
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
        WorldGenLevel level=context.level();
        if(!level.getLevel().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL))return false;
        int minX=context.origin().getX() & ~15,minZ=context.origin().getZ() & ~15;
        FrontierRegion region=actualRegion(level,minX+8,minZ+8);
        if(!permitsActual(level,region,minX+8,minZ+8))return false;
        boolean solar=region==FrontierRegion.SOLAR_FIELDS;
        BlockState ore=(solar?AgarthaMachines.SOLARITE_ORE.get():AgarthaMachines.AURORITE_ORE.get()).defaultBlockState();
        RandomSource r=context.random();
        boolean changed=false;
        for(int vein=0;vein<3;vein++){
            int x=minX+2+r.nextInt(12),z=minZ+2+r.nextInt(12);
            int y=(solar?46:32)+r.nextInt(solar?32:42);
            for(int i=0;i<7;i++){
                int dx=i==0?0:r.nextInt(5)-2, dz=i==0?0:r.nextInt(5)-2,dy=i==0?0:r.nextInt(3)-1;
                changed|=replace(level,minX,minZ,region,new BlockPos(x+dx,y+dy,z+dz),ore);
            }
        }
        // Expose an occasionally mineable crystal seam beside the existing genuine cave corridor.
        // Never carve the tunnel or change its walkable floor; only replace a natural solid sidewall.
        if(!solar && minX+8<=-752 && minX+8>=-856 && (minZ==0 || minZ==-16)){
            int x=minX+8,z=minZ==0?5:-5;
            int y=(int)Math.round(98-12*FrontierRegion.smooth((-x-746)/90.0));
            for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)
                changed|=replace(level,minX,minZ,region,new BlockPos(x+dx,y+dy,z),ore);
        }
        return changed;
    }

    private static FrontierRegion actualRegion(WorldGenLevel level,int x,int z){
        if(FrontierWilderness.influence(x,z)==0)return FrontierRegion.at(x,z);
        return FrontierRegion.fromBiome(level.getBiome(new BlockPos(x,96,z)));
    }

    private static boolean permitsActual(WorldGenLevel level,FrontierRegion region,int x,int z){
        if(FrontierWilderness.influence(x,z)==0)return permits(region,x,z);
        return (region==FrontierRegion.SOLAR_FIELDS||region==FrontierRegion.CRYSTAL_CAVES) &&
            actualRegion(level,x,z)==region;
    }

    private static boolean replace(WorldGenLevel level,int minX,int minZ,FrontierRegion region,BlockPos p,BlockState ore){
        int x=p.getX(),y=p.getY(),z=p.getZ();
        if(x<minX || x>minX+15 || z<minZ || z>minZ+15 || y<level.getMinY() || y>level.getMaxY())return false;
        if(!permitsActual(level,region,x,z) || !level.ensureCanWrite(p))return false;
        BlockState old=level.getBlockState(p);
        if(!(old.is(Blocks.STONE)||old.is(Blocks.DEEPSLATE)||old.is(Blocks.CALCITE)||
             old.is(Blocks.ANDESITE)||old.is(Blocks.DIORITE)||old.is(Blocks.GRANITE)))return false;
        return level.setBlock(p,ore,Block.UPDATE_CLIENTS);
    }
}
