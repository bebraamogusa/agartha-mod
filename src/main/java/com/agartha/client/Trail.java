package com.agartha.client;

import java.util.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

final class Trail {
    private record Step(BlockPos pos, Step from, int cost, int estimate) {}
    private static final int[] HEIGHTS={0,1,-1};
    private Trail() {}

    // Use loaded collision data only. Replan as the visitor moves and doors change.
    private static boolean clear(ClientLevel level,BlockPos p) {
        var state=level.getBlockState(p);
        if (!state.getFluidState().isEmpty() || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_CAMPFIRE)) return false;
        var shape=state.getCollisionShape(level,p);
        return shape.isEmpty() || shape.max(Direction.Axis.Y)<=.25;
    }
    private static BlockPos walk(ClientLevel level,BlockPos from,Direction dir) {
        var p=from.relative(dir);
        if(!level.hasChunk(p.getX()>>4,p.getZ()>>4)) return null;
        for(int dy:HEIGHTS) {
            BlockPos feet=p.above(dy);
            var ground=level.getBlockState(feet.below());
            if(!ground.getFluidState().isEmpty() || ground.is(Blocks.SOUL_CAMPFIRE)) continue;
            var floor=ground.getCollisionShape(level,feet.below());
            if(floor.isEmpty() || floor.max(Direction.Axis.Y)<.5 || floor.max(Direction.Axis.Y)>1) continue;
            if(clear(level,feet) && clear(level,feet.above()) &&
               (dy!=1 || clear(level,from.above(2))) && (dy!=-1 || clear(level,p.above()))) return feet;
        }
        return null;
    }
    static List<BlockPos> path(ClientLevel level,BlockPos start,BlockPos goal) {
        var open=new PriorityQueue<Step>(Comparator.comparingInt(Step::estimate));
        var visited=new HashSet<BlockPos>();
        var cheapest=new HashMap<BlockPos,Integer>();
        Step best=new Step(start,null,0,0);
        open.add(best);
        double distance=start.distSqr(goal);
        while(!open.isEmpty() && visited.size()<1500) {
            var step=open.remove();
            var pos=step.pos();
            if(!visited.add(pos)) continue;
            double remaining=pos.distSqr(goal);
            if(remaining<distance) {best=step;distance=remaining;}
            if(remaining<=2 || step.cost()>110) break;
            for(var dir:Direction.Plane.HORIZONTAL) {
                var next=walk(level,pos,dir);
                if(next==null || visited.contains(next)) continue;
                int cost=step.cost()+1+Math.abs(next.getY()-pos.getY());
                if(cheapest.getOrDefault(next,Integer.MAX_VALUE)<=cost)continue;
                cheapest.put(next,cost);
                open.add(new Step(next,step,cost,cost+next.distManhattan(goal)*2));
            }
        }
        var result=new ArrayList<BlockPos>();
        for(var step=best;step.from()!=null;step=step.from()) result.add(step.pos());
        Collections.reverse(result);
        return result;
    }
}
