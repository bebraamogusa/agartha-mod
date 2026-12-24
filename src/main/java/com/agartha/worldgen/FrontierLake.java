package com.agartha.worldgen;

import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.FrontierBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Freeze only real water in the lowered northern basin; old sea-level-zero terrain is not fabricated. */
final class FrontierLake {
    private FrontierLake(){}
    static boolean place(FrontierSlice s,RandomSource random){
        boolean changed=false;
        long seed=s.level.getSeed();
        for(int x=s.minX;x<s.minX+16;x++)for(int z=s.minZ;z<s.minZ+16;z++){
            if((long)x*x+(long)(z+832)*(z+832)>66L*66)continue;
            BlockPos p=new BlockPos(x,71,z);
            if(s.state(p).is(Blocks.WATER)&&s.state(p.above()).isAir()){
                BlockState ice=eternalSurface(seed,x,z)?FrontierBlocks.ETERNAL_ICE.get().defaultBlockState():
                    Blocks.PACKED_ICE.defaultBlockState();
                changed|=s.set(p,ice);
            }
        }
        // A single visible broken ruin with posts anchored in the actual submerged natural floor.
        if(s.horizontal(24,-824))changed|=ruin(s);
        for(int i=0;i<10;i++){
            int x=s.minX+1+random.nextInt(14),z=s.minZ+1+random.nextInt(14);
            double distance=Math.hypot(x,z+832);
            if(distance<51||distance>66||FrontierSlice.nearTrail(x,z,2))continue;
            if(ice(s.state(x,71,z))){
                BlockPos p=new BlockPos(x,72,z);
                BlockState lotus=FrontierBlocks.ICE_LOTUS.get().defaultBlockState();
                if(s.state(p).isAir()&&lotus.canSurvive(s.level,p))changed|=s.set(p,lotus);
            }
        }
        return changed;
    }
    /** Coherent, seed-specific ice sheets rather than a block-periodic stripe.
     * Two rotated, smoothly interpolated octaves; pure global coordinates, no RNG consumption. */
    static boolean eternalSurface(long seed,int x,int z){
        double north=(double)z+832.0;
        double u=x*.8+north*.6,v=-x*.6+north*.8;
        double ice=.72*sheet(seed,u/12,v/12)+.28*sheet(seed^0xd6e8feb86659fd93L,(u+4.5)/5,(v-8.25)/5);
        return ice<.448;
    }
    private static double sheet(long seed,double x,double z){
        int ix=(int)Math.floor(x),iz=(int)Math.floor(z);
        double u=x-ix,v=z-iz;
        u=u*u*(3-2*u);v=v*v*(3-2*v);
        double a=sample(seed,ix,iz),b=sample(seed,ix+1,iz);
        double c=sample(seed,ix,iz+1),d=sample(seed,ix+1,iz+1);
        double lo=a+(b-a)*u,hi=c+(d-c)*u;
        return lo+(hi-lo)*v;
    }
    private static double sample(long seed,int x,int z){
        long n=seed^((long)x*0x9e3779b97f4a7c15L)^((long)z*0xc2b2ae3d27d4eb4fL);
        n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;
        n=(n^(n>>>27))*0x94d049bb133111ebL;
        return ((n^(n>>>31))>>>11)*0x1.0p-53;
    }
    private static boolean ice(BlockState b){
        return b.is(FrontierBlocks.ETERNAL_ICE.get())||b.is(Blocks.PACKED_ICE)||b.is(Blocks.BLUE_ICE)||b.is(Blocks.ICE);
    }
    private static boolean ruin(FrontierSlice s){
        final int cx=24,cz=-824;Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
        if(!ice(s.state(cx,71,cz))||!s.state(cx,70,cz).is(Blocks.WATER))return false;
        for(int dx:new int[]{-3,3})for(int dz:new int[]{-3,3}){
            int x=cx+dx,z=cz+dz;
            if(!ice(s.state(x,71,z)))return false;
            int ground=70;
            while(ground>=60&&s.state(x,ground,z).is(Blocks.WATER))ground--;
            if(ground<60||!s.fullNatural(new BlockPos(x,ground,z)))return false;
            for(int y=ground+1;y<=74;y++){
                BlockPos p=new BlockPos(x,y,z);BlockState old=s.state(p);
                if(!s.inside(p)||!old.is(Blocks.WATER)&&!ice(old)&&!FrontierSlice.clear(old))return false;
                BlockState block=y==74?AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState():
                    y==ground+1?AgarthaBlocks.MARBLE.get().defaultBlockState():AgarthaBlocks.SOLAR_COLUMN.get().defaultBlockState();
                plan.put(p,block);
            }
        }
        for(int dx=-2;dx<=2;dx++)if(Math.abs(dx)>=2){
            BlockPos p=new BlockPos(cx+dx,74,cz+3);
            if(!FrontierSlice.clear(s.state(p)))return false;
            plan.put(p,AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState());
        }
        return s.apply(plan);
    }
}

