package com.agartha.worldgen;

import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.FrontierBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Decorates only the actual cavern/tube carved by the frontier density. */
final class FrontierCave {
    private FrontierCave(){}
    static boolean place(FrontierSlice s,RandomSource random){
        boolean changed=false;
        // Two independent columns at the true western mouth, never a fake entrance into legacy solid ground.
        for(int z:new int[]{-5,5}) if(s.horizontal(-744,z)){
            int witnessZ=z<0?-1:0;
            if(s.horizontal(-746,witnessZ)&&s.state(-746,96,witnessZ).isAir()){
                BlockPos p=s.surface(-744,z);
                if(p!=null&&p.getY()>=89&&p.getY()<=104)changed|=spire(s,p,3);
            }
        }
        // The enclosed shallow lake replaces natural floor within the real chamber only.
        if(s.horizontal(-856,8))changed|=lake(s);

        // A sparse luminous trail along either tube wall, away from the unobstructed center.
        int tx=s.minX+8;
        if(tx<=-752&&tx>=-856){
            for(int z:new int[]{-3,3})if(s.horizontal(tx,z)){
                BlockPos floor=s.caveFloor(tx,z,78,98);
                if(floor!=null)changed|=spire(s,floor,2);
            }
        }
        // Varied druses in the chamber; the lake and the central path remain clear.
        if(s.minX+15>=-876&&s.minX<=-836&&s.minZ+15>=-16&&s.minZ<=16){
            for(int i=0;i<9;i++){
                int x=s.minX+2+random.nextInt(12),z=s.minZ+2+random.nextInt(12);
                if(Math.abs(x+856)>20||Math.abs(z)<5||Math.abs(z)>14)continue;
                if(Math.abs(x+856)<=4&&z>=4&&z<=12)continue;
                BlockPos floor=s.caveFloor(x,z,78,89);
                if(floor!=null)changed|=spire(s,floor,2+random.nextInt(3));
            }
        }
        return changed;
    }

    private static boolean spire(FrontierSlice s,BlockPos base,int h){
        if(!s.fullNatural(base.below()))return false;
        Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
        for(int dy=0;dy<h;dy++){
            BlockPos p=base.above(dy);if(!s.inside(p)||!FrontierSlice.clear(s.state(p)))return false;
            plan.put(p,AgarthaBlocks.AURORITE.get().defaultBlockState());
        }
        // An upright directional cluster must have sturdy support above the solid luminous core.
        plan.put(base.above(h-2),Blocks.AMETHYST_BLOCK.defaultBlockState());
        plan.put(base.above(h-1),FrontierBlocks.CRYSTAL_CLUSTER.get().defaultBlockState());
        return s.apply(plan);
    }

    private static boolean lake(FrontierSlice s){
        if(!s.state(-856,84,8).isAir()||!s.state(-856,86,8).isAir())return false;
        return basin(s,81)||basin(s,82);
    }
    private static boolean basin(FrontierSlice s,int y){
        Map<BlockPos,BlockState> plan=new LinkedHashMap<>(),liquid=new LinkedHashMap<>();
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++){
            int x=-856+dx,z=8+dz;
            BlockPos floor=new BlockPos(x,y-1,z),water=new BlockPos(x,y,z),head=new BlockPos(x,y+1,z);
            if(!s.inside(head.above()))return false;
            for(BlockPos p:new BlockPos[]{floor,water}){
                if(!s.state(p).isAir()&&!FrontierSlice.natural(s.state(p)))return false;
            }
            boolean rim=Math.abs(dx)==3||Math.abs(dz)==3;
            plan.put(floor,FrontierBlocks.ETERNAL_ICE.get().defaultBlockState());
            if(rim)plan.put(water,FrontierBlocks.ETERNAL_ICE.get().defaultBlockState());
            else liquid.put(water,Blocks.WATER.defaultBlockState());
            if(!rim){
                // Only open within the chamber. No roof or surface excavation.
                if(!s.state(head).isAir()&&!FrontierSlice.natural(s.state(head)))return false;
                if(!s.state(head.above()).isAir())return false;
                plan.put(head,Blocks.AIR.defaultBlockState());
            }
        }
        plan.putAll(liquid);
        return s.apply(plan);
    }
}

