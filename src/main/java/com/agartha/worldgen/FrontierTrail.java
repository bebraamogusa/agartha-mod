package com.agartha.worldgen;

import com.agartha.registry.AgarthaBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.block.state.BlockState;

/** Repeated paired posts just off the open walking lane. The original city is untouched. */
final class FrontierTrail {
    private FrontierTrail(){}
    static boolean place(FrontierSlice s,boolean frontier){
        int radius=Math.max(Math.abs(s.minX+8),Math.abs(s.minZ+8));
        if(radius<248||radius>1544)return false;
        boolean changed=frontier && radius<=696 && (s.minX==0 || s.minZ==0) && grade(s);
        for(int x=s.minX;x<s.minX+16;x++)for(int z=s.minZ;z<s.minZ+16;z++){
            if(!FrontierRegion.isTrailLane(x,z) && marker(x,z))changed|=post(s,x,z);
        }
        for(int[] junction:new int[][]{{0,640},{0,-640},{640,0},{-640,0},{640,640},{-640,640},{640,-640},{-640,-640}}){
            int x=junction[0],z=junction[1];
            if(!s.horizontal(x,z))continue;
            BlockPos p=s.surface(x,z);
            if(p!=null&&s.fullNatural(p.below())) changed|=s.set(p.below(),AgarthaBlocks.STAR_MOSAIC.get().defaultBlockState());
        }
        // Two small wayside shrines. All five supports and their headroom
        // must be natural, clear and within one block of the center height.
        for(int x:new int[]{-648,648}) if(s.horizontal(x,24)) changed|=shrine(s,x,24);
        return changed;
    }
    // The undisturbed height field is 2-D. Grade the centre of each approach
    // using noise samples, never reading adjacent chunks. A one-block incline
    // projected down from each higher neighbour only fills short steep steps.
    static int[] profile(DensityFunction height,int first,boolean eastWest){
        int margin=32;
        int[] heights=new int[16+2*margin];
        for(int i=0;i<heights.length;i++){
            int t=first+i-margin;
            double y=height.compute(new DensityFunction.SinglePointContext(eastWest?t:0,0,eastWest?0:t));
            heights[i]=(int)Math.ceil(y);
        }
        for(int i=1;i<heights.length;i++)heights[i]=Math.max(heights[i],heights[i-1]-1);
        for(int i=heights.length-2;i>=0;i--)heights[i]=Math.max(heights[i],heights[i+1]-1);
        return java.util.Arrays.copyOfRange(heights,margin,margin+16);
    }

    private static boolean grade(FrontierSlice s){
        boolean eastWest=s.minZ==0;
        int first=eastWest?s.minX:s.minZ;
        var height=s.level.getLevel().getChunkSource().randomState().router().preliminarySurfaceLevel();
        int[] route=profile(height,first,eastWest);
        boolean changed=false;
        for(int i=0;i<16;i++){
            int t=first+i;
            if(Math.abs(t)<256 || Math.abs(t)>703)continue;
            BlockPos foot=s.surface(eastWest?t:0,eastWest?0:t);
            if(foot==null)continue;
            int rise=route[i]-foot.getY();
            if(rise<1 || rise>12)continue;
            // Do not touch built surfaces or tunnel through an obstruction.
            Map<BlockPos,BlockState> fill=new LinkedHashMap<>();
            for(int dy=0;dy<rise;dy++){
                var pos=foot.above(dy);
                if(!FrontierSlice.clear(s.state(pos)))break;
                fill.put(pos,AgarthaBlocks.MARBLE.get().defaultBlockState());
            }
            if(fill.size()==rise && FrontierSlice.clear(s.state(foot.above(rise)))
                    && FrontierSlice.clear(s.state(foot.above(rise+1))))changed|=s.apply(fill);
        }
        return changed;
    }

    private static boolean shrine(FrontierSlice s,int x,int z){
        BlockPos center=s.surface(x,z);
        if(center==null)return false;
        Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
        for(int i=-2;i<=2;i++){
            BlockPos foot=s.surface(x,z+i);
            if(foot==null||Math.abs(foot.getY()-center.getY())>1||FrontierSlice.nearTrail(x,z+i,2))return false;
            plan.put(foot.below(),(i==0?AgarthaBlocks.STAR_MOSAIC:AgarthaBlocks.GILDED_MARBLE).get().defaultBlockState());
            if(Math.abs(i)==2){
                plan.put(foot,AgarthaBlocks.MARBLE.get().defaultBlockState());
                plan.put(foot.above(),AgarthaBlocks.LANTERN.get().defaultBlockState());
            }
        }
        return s.apply(plan);
    }
    private static boolean marker(int x,int z){
        int ax=Math.abs(x),az=Math.abs(z);
        // Move crossing posts onto the four corners, outside both lanes.
        if((ax==5 && Math.abs(az-640)==5)||(az==5 && Math.abs(ax-640)==5))return true;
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

