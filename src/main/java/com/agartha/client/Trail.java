package com.agartha.client;

import java.util.*;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

final class Trail {
    private record Step(BlockPos pos, Step from, int cost, int estimate) {}
    private static final int[] HEIGHTS={0,1,-1};
    private Trail() {}

    // Use loaded collision data only. A cache is scoped to one synchronous path() call,
    // never to another tick/plan, so changed doors/blocks are still observed on every replan.
    private static final class Collision {
        private final ClientLevel level;
        private final Long2ByteOpenHashMap clearCache=new Long2ByteOpenHashMap();
        private final Long2ByteOpenHashMap standableCache=new Long2ByteOpenHashMap();
        Collision(ClientLevel level){this.level=level;}
        boolean clear(BlockPos p){
            long key=p.asLong();byte known=clearCache.get(key);
            if(known!=0)return known==1;
            var state=level.getBlockState(p);
            boolean ok=false;
            if(state.getFluidState().isEmpty() && !state.is(Blocks.FIRE) && !state.is(Blocks.SOUL_CAMPFIRE)){
                var shape=state.getCollisionShape(level,p);
                ok=shape.isEmpty() || shape.max(Direction.Axis.Y)<=.25;
            }
            clearCache.put(key,ok?(byte)1:(byte)-1);
            return ok;
        }
        boolean standable(BlockPos feet){
            long key=feet.asLong();byte known=standableCache.get(key);
            if(known!=0)return known==1;
            var below=feet.below();
            var ground=level.getBlockState(below);
            boolean ok=false;
            if(ground.getFluidState().isEmpty() && !ground.is(Blocks.SOUL_CAMPFIRE)){
                var floor=ground.getCollisionShape(level,below);
                if(!floor.isEmpty()){
                    double top=floor.max(Direction.Axis.Y);
                    ok=!(top<.5 || top>1) && clear(feet) && clear(feet.above());
                }
            }
            standableCache.put(key,ok?(byte)1:(byte)-1);
            return ok;
        }
        BlockPos walk(BlockPos from,Direction dir){
            var p=from.relative(dir);
            if(!level.hasChunk(p.getX()>>4,p.getZ()>>4))return null;
            for(int dy:HEIGHTS){
                var feet=p.above(dy);
                if(standable(feet) && (dy!=1 || clear(from.above(2))) &&
                    (dy!=-1 || clear(p.above())))return feet;
            }
            return null;
        }
    }
    static List<BlockPos> path(ClientLevel level,BlockPos start,BlockPos goal) {
        var collision=new Collision(level);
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
                var next=collision.walk(pos,dir);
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
