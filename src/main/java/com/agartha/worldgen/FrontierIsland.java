package com.agartha.worldgen;

import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.FrontierBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A single open observing platform on the first actual floating island, with a thin climbable tether. */
final class FrontierIsland {
    private FrontierIsland(){}
    static boolean place(FrontierSlice s){
        final int cx=8,cz=1288;
        if(!s.horizontal(cx,cz)||!s.state(cx,150,cz).isAir()||!s.fullNatural(new BlockPos(cx,180,cz)))return false;
        Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
        int max=0,min=256;
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++){
            BlockPos p=s.surface(cx+dx,cz+dz);
            if(p==null||p.getY()<170||p.getY()>226)return false;
            max=Math.max(max,p.getY());min=Math.min(min,p.getY());
        }
        if(max-min>4)return false;
        int y=max-1;
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++){
            int x=cx+dx,z=cz+dz;BlockPos p=s.surface(x,z);
            for(int h=p.getY()-1;h<=y;h++){
                BlockPos at=new BlockPos(x,h,z);BlockState old=s.state(at);
                if(!s.inside(at)||!FrontierSlice.natural(old)&&!FrontierSlice.clear(old))return false;
                plan.put(at,h<y?FrontierBlocks.CLOUD_STONE.get().defaultBlockState():
                    dx==0&&dz==0?AgarthaBlocks.STAR_MOSAIC.get().defaultBlockState():AgarthaBlocks.MARBLE.get().defaultBlockState());
            }
            BlockPos top=new BlockPos(x,y+1,z);
            if(!FrontierSlice.clear(s.state(top)))return false;
            plan.put(top,Blocks.AIR.defaultBlockState());
        }
        for(int dx:new int[]{-3,3})for(int dz:new int[]{-3,3}){
            for(int dy=1;dy<=4;dy++){
                BlockPos p=new BlockPos(cx+dx,y+dy,cz+dz);
                if(!FrontierSlice.clear(s.state(p)))return false;
                plan.put(p,dy==4?AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState():
                    AgarthaBlocks.SOLAR_COLUMN.get().defaultBlockState());
            }
            BlockPos cap=new BlockPos(cx+dx,y+5,cz+dz);
            if(!FrontierSlice.clear(s.state(cap)))return false;
            plan.put(cap,AgarthaBlocks.LANTERN.get().defaultBlockState());
        }
        for(int d=-2;d<=2;d++){
            for(BlockPos p:new BlockPos[]{new BlockPos(cx+d,y+4,cz-3),new BlockPos(cx+d,y+4,cz+3),
                new BlockPos(cx-3,y+4,cz+d),new BlockPos(cx+3,y+4,cz+d)}){
                if(!FrontierSlice.clear(s.state(p)))return false;
                plan.put(p,AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState());
            }
        }
        // The tether is optional only if the entire natural column passes preflight. It has no cross-chunk writes.
        Map<BlockPos,BlockState> ladder=new LinkedHashMap<>();
        if(tether(s,ladder,y)){
            for(BlockPos p:ladder.keySet())plan.remove(p);
            plan.putAll(ladder);
        }
        return s.apply(plan);
    }
    private static boolean tether(FrontierSlice s,Map<BlockPos,BlockState> plan,int top){
        int lx=11,sx=12,z=1288,ground=-1;
        // Find the real mainland floor below the floating island's air gap.
        for(int y=149;y>=62;y--){
            BlockPos p=new BlockPos(lx,y,z);
            if(s.fullNatural(p)&&s.state(p.above()).isAir()&&s.state(p.above(2)).isAir()){ground=y;break;}
        }
        if(ground<0||top-ground>136||top-ground<28)return false;
        BlockPos footing=new BlockPos(sx,ground,z);
        if(!s.fullNatural(footing)){
            if(!FrontierSlice.clear(s.state(footing))||!s.fullNatural(footing.below()))return false;
            plan.put(footing,FrontierBlocks.CLOUD_STONE.get().defaultBlockState());
        }
        for(int y=ground+1;y<=top+1;y++){
            BlockPos support=new BlockPos(sx,y,z),ladder=new BlockPos(lx,y,z);
            for(BlockPos p:new BlockPos[]{support,ladder}){
                if(!s.inside(p)||!FrontierSlice.clear(s.state(p))&&!FrontierSlice.natural(s.state(p)))return false;
            }
            plan.put(support,(y-ground)%16==0?AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState():
                FrontierBlocks.CLOUD_STONE.get().defaultBlockState());
            plan.put(ladder,Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.WEST));
        }
        // The upper mouth opens beside the mosaic. The support rises one final block as a visible landmark.
        BlockPos cap=new BlockPos(sx,top+2,z);
        if(!FrontierSlice.clear(s.state(cap)))return false;
        plan.put(cap,AgarthaBlocks.LANTERN.get().defaultBlockState());
        return true;
    }
}

