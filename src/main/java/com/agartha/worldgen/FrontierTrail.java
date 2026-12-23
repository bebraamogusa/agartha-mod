package com.agartha.worldgen;

import com.agartha.registry.AgarthaBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Repeated paired posts just off the open walking lane. The original city is untouched. */
final class FrontierTrail {
    private FrontierTrail(){}
    static boolean place(FrontierSlice s){
        int radius=Math.max(Math.abs(s.minX+8),Math.abs(s.minZ+8));
        if(radius<248||radius>1544)return false;
        boolean changed=false;
        for(int x=s.minX;x<s.minX+16;x++)for(int z=s.minZ;z<s.minZ+16;z++){
            if(marker(x,z))changed|=post(s,x,z);
        }
        for(int[] junction:new int[][]{{0,640},{0,-640},{640,0},{-640,0},{640,640},{-640,640},{640,-640},{-640,-640}}){
            int x=junction[0],z=junction[1];
            if(!s.horizontal(x,z))continue;
            BlockPos p=s.surface(x,z);
            if(p!=null&&s.fullNatural(p.below())) changed|=s.set(p.below(),AgarthaBlocks.STAR_MOSAIC.get().defaultBlockState());
        }
        return changed;
    }
    private static boolean marker(int x,int z){
        int ax=Math.abs(x),az=Math.abs(z);
        if(ax==5 && az%32==0 && FrontierRegion.isTrailLane(0,z))return true;
        if(az==5 && ax%32==0 && FrontierRegion.isTrailLane(x,0))return true;
        if(Math.abs(ax-640)==5 && az<=640 && az%64==0 &&
            FrontierRegion.isTrailLane(Integer.signum(x)*640,z))return true;
        return Math.abs(az-640)==5 && ax<=640 && ax%64==0 &&
            FrontierRegion.isTrailLane(x,Integer.signum(z)*640);
    }
    private static boolean post(FrontierSlice s,int x,int z){
        BlockPos feet=s.surface(x,z);if(feet==null)return false;
        Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
        BlockState[] stack={AgarthaBlocks.MARBLE.get().defaultBlockState(),
            AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState(),AgarthaBlocks.LANTERN.get().defaultBlockState()};
        for(int i=0;i<stack.length;i++){
            BlockPos p=feet.above(i);
            if(!s.inside(p)||!FrontierSlice.clear(s.state(p)))return false;
            plan.put(p,stack[i]);
        }
        return s.apply(plan);
    }
}

