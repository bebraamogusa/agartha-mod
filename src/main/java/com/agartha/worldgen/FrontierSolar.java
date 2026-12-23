package com.agartha.worldgen;

import com.agartha.registry.FrontierBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

final class FrontierSolar {
    private FrontierSolar(){}
    static boolean place(FrontierSlice s,RandomSource random){
        boolean changed=false;
        // Real field bloom landmarks beside both future deer habitats, not on the road.
        for(int cx:new int[]{-24,24})if(s.horizontal(cx,836)){
            for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
                int x=cx+dx,z=836+dz;
                BlockPos p=s.surface(x,z);
                if(p!=null){
                    if((dx+dz)%3==0)changed|=sand(s,p);
                    else changed|=s.flower(p,FrontierBlocks.DAWN_FLOWER.get().defaultBlockState());
                }
            }
        }
        for(int i=0;i<18;i++){
            int x=s.minX+1+random.nextInt(14),z=s.minZ+1+random.nextInt(14);
            if(FrontierSlice.nearTrail(x,z,4))continue;
            BlockPos p=s.surface(x,z);if(p==null)continue;
            if(i%4==0)changed|=sand(s,p);
            else changed|=s.flower(p,FrontierBlocks.DAWN_FLOWER.get().defaultBlockState());
        }
        return changed;
    }
    private static boolean sand(FrontierSlice s,BlockPos p){
        // This is a true falling sand block: never place it onto a floating ledge or unsupported snow.
        if(!s.fullNatural(p.below())||!s.fullNatural(p.below(2)))return false;
        BlockState old=s.state(p.below());
        if(!FrontierSlice.natural(old))return false;
        return s.set(p.below(),FrontierBlocks.STAR_SAND.get().defaultBlockState());
    }
}

