package com.agartha.worldgen;

import com.agartha.registry.FrontierBlocks;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

final class FrontierSlice {
    final WorldGenLevel level;
    final int minX,minZ;
    FrontierSlice(WorldGenLevel level,BlockPos origin){
        this.level=level;minX=Math.floorDiv(origin.getX(),16)*16;minZ=Math.floorDiv(origin.getZ(),16)*16;
    }
    boolean horizontal(int x,int z){return x>=minX && x<minX+16 && z>=minZ && z<minZ+16;}
    boolean inside(BlockPos p){
        return horizontal(p.getX(),p.getZ()) && p.getY()>=level.getMinY() && p.getY()<level.getMinY()+level.getHeight()
            && Math.max(Math.abs((long)p.getX()),Math.abs((long)p.getZ()))>=256;
    }
    BlockState state(BlockPos p){return inside(p)?level.getBlockState(p):Blocks.BEDROCK.defaultBlockState();}
    BlockState state(int x,int y,int z){return state(new BlockPos(x,y,z));}
    int top(int x,int z){return horizontal(x,z)?level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x,z):Integer.MIN_VALUE;}
    boolean set(BlockPos p,BlockState state){
        return inside(p) && level.ensureCanWrite(p) && level.setBlock(p,state,2);
    }
    boolean apply(Map<BlockPos,BlockState> plan){
        if(plan.isEmpty())return false;
        for(BlockPos p:plan.keySet()) if(!inside(p)||!level.ensureCanWrite(p))return false;
        for(var e:plan.entrySet()) level.setBlock(e.getKey(),e.getValue(),2);
        return true;
    }
    static boolean clear(BlockState s){return s.isAir()||s.is(Blocks.SNOW);}
    static boolean natural(BlockState s){
        return s.is(Blocks.STONE)||s.is(Blocks.DEEPSLATE)||s.is(Blocks.CALCITE)||s.is(Blocks.TUFF)
            ||s.is(Blocks.DIRT)||s.is(Blocks.GRASS_BLOCK)||s.is(Blocks.PODZOL)||s.is(Blocks.COARSE_DIRT)
            ||s.is(Blocks.GRAVEL)||s.is(Blocks.SAND)||s.is(Blocks.SANDSTONE)||s.is(Blocks.SNOW_BLOCK)
            ||s.is(Blocks.PACKED_ICE)||s.is(Blocks.BLUE_ICE)||s.is(Blocks.ICE)
            ||s.is(FrontierBlocks.ETERNAL_ICE.get())||s.is(FrontierBlocks.STAR_SAND.get())
            ||s.is(FrontierBlocks.CLOUD_STONE.get());
    }
    boolean fullNatural(BlockPos p){
        BlockState s=state(p);
        return natural(s)&&s.getFluidState().isEmpty()&&Block.isFaceFull(s.getCollisionShape(level,p),Direction.UP);
    }
    /** First clear foot position with natural support; handles a thin snow layer without querying another chunk. */
    BlockPos surface(int x,int z){
        int high=top(x,z);
        if(high==Integer.MIN_VALUE)return null;
        for(int d:new int[]{0,-1,1,-2}){
            BlockPos p=new BlockPos(x,high+d,z);
            if(inside(p.above())&&clear(state(p))&&clear(state(p.above()))&&fullNatural(p.below()))return p;
        }
        return null;
    }
    BlockPos caveFloor(int x,int z,int low,int high){
        for(int y=low;y<=high;y++){
            BlockPos p=new BlockPos(x,y,z);
            if(inside(p.above())&&state(p).isAir()&&state(p.above()).isAir()&&fullNatural(p.below()))return p;
        }
        return null;
    }
    static boolean nearTrail(int x,int z,int radius){
        for(int d=-radius;d<=radius;d++){
            if(FrontierRegion.isTrailLane(x+d,z)||FrontierRegion.isTrailLane(x,z+d))return true;
        }
        return false;
    }
    /** Replace a single natural soil cell only when necessary for the new plant's actual survival. */
    boolean flower(BlockPos p,BlockState flower){
        if(p==null||!inside(p)||!clear(state(p))||!fullNatural(p.below()))return false;
        BlockPos ground=p.below();BlockState prior=state(ground);
        boolean soil=false;
        if(!flower.canSurvive(level,p)){
            if(!natural(prior)||!set(ground,Blocks.DIRT.defaultBlockState()))return false;
            soil=true;
        }
        if(!flower.canSurvive(level,p)){if(soil)set(ground,prior);return false;}
        if(!set(p,flower)){if(soil)set(ground,prior);return false;}
        return true;
    }
}

