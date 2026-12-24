package com.agartha.worldgen;

import com.agartha.registry.DecorBlocks;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.FrontierBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/** Chunk-interior silver conifers, real plants and one actual cache on the east route. */
final class FrontierForest {
    static final int CACHE_X=808,CACHE_Z=24;
    private FrontierForest(){}
    private static boolean cacheReserve(int x,int z){
        return Math.abs(x-CACHE_X)<=6&&Math.abs(z-CACHE_Z)<=6;
    }
    static boolean place(FrontierSlice s,RandomSource random){
        // Leave all established near-city paths/cache groves and their RNG sequence exact.
        if(Math.max(Math.abs((long)s.minX+8),Math.abs((long)s.minZ+8))>=1200
            && !WildDiscoveries.reserved(s.minX+8,s.minZ+8))return wild(s,random);
        boolean changed=false;
        if(s.horizontal(CACHE_X,CACHE_Z))changed|=cache(s);
        int start=random.nextInt(4);
        int trees=0,desired=2+random.nextInt(2);
        for(int i=0;i<4;i++){
            int n=(start+i)%4,x=s.minX+(n%2==0?4:11),z=s.minZ+(n/2==0?4:11);
            if(cacheReserve(x,z)||FrontierSlice.nearTrail(x,z,4))continue;
            if(tree(s,x,z,7+random.nextInt(3)))trees++;
            if(trees>=desired)break;
        }
        changed|=trees>0;
        for(int i=0;i<18;i++){
            int x=s.minX+1+random.nextInt(14),z=s.minZ+1+random.nextInt(14);
            if(cacheReserve(x,z)||FrontierSlice.nearTrail(x,z,3))continue;
            BlockPos p=s.surface(x,z);
            if(p==null)continue;
            if(i%4==0)changed|=s.flower(p,FrontierBlocks.DAWN_FLOWER.get().defaultBlockState());
            else {
                BlockState moss=FrontierBlocks.POLAR_MOSS.get().defaultBlockState();
                if(moss.canSurvive(s.level,p))changed|=s.set(p,moss);
            }
        }
        return changed;
    }

    /** Wild groves are clustered and height-diverse; no four-cell plantation pattern. */
    private static boolean wild(FrontierSlice s,RandomSource random){
        long seed=s.level.getSeed();
        int cx=s.minX>>4,cz=s.minZ>>4;
        // Smooth a seeded field over a 6-chunk spacing to vary grove density coherently.
        double x=cx/6.0,z=cz/6.0;
        int ix=(int)Math.floor(x),iz=(int)Math.floor(z);
        double tx=FrontierRegion.smooth(x-ix),tz=FrontierRegion.smooth(z-iz);
        double a=unit(seed,ix,iz)*(1-tx)+unit(seed,ix+1,iz)*tx;
        double b=unit(seed,ix,iz+1)*(1-tx)+unit(seed,ix+1,iz+1)*tx;
        double density=a*(1-tz)+b*tz;
        int desired=density<.24?0:density<.45?1:density<.72?2:3;
        // Survey caches intentionally reserve their own chunk before tree/plant placement.
        // That leaves a small natural clearing, not a flattened or carved pad.
        if(WildDiscoveries.surveyCandidate(seed,cx,cz))return false;
        boolean changed=false;
        int trees=0;
        for(int i=0;i<10&&trees<desired;i++){
            int bx=s.minX+3+random.nextInt(10),bz=s.minZ+3+random.nextInt(10);
            if(WildDiscoveries.reserved(bx,bz)||FrontierSlice.nearTrail(bx,bz,4))continue;
            if(tree(s,bx,bz,5+random.nextInt(8))){trees++;changed=true;}
        }
        for(int patch=0;patch<(density>.45?2:1);patch++){
            int px=s.minX+4+random.nextInt(8),pz=s.minZ+4+random.nextInt(8);
            for(int i=0;i<8;i++){
                int bx=px+random.nextInt(7)-3,bz=pz+random.nextInt(7)-3;
                if(WildDiscoveries.reserved(bx,bz)||FrontierSlice.nearTrail(bx,bz,3))continue;
                BlockPos foot=s.surface(bx,bz);if(foot==null)continue;
                if(i==0||i==4)changed|=s.flower(foot,FrontierBlocks.DAWN_FLOWER.get().defaultBlockState());
                else {
                    BlockState moss=FrontierBlocks.POLAR_MOSS.get().defaultBlockState();
                    if(moss.canSurvive(s.level,foot))changed|=s.set(foot,moss);
                }
            }
        }
        return changed;
    }
    private static double unit(long seed,int x,int z){
        return (WildDiscoveries.key(seed,x,z,0x68ca51e1a3fb37c5L)>>>11)*0x1.0p-53;
    }

    private static boolean tree(FrontierSlice s,int x,int z,int h){
        BlockPos p=s.surface(x,z);
        if(p==null)return false;
        Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
        plan.put(p.below(),Blocks.PODZOL.defaultBlockState());
        for(int dy=0;dy<h;dy++){
            BlockPos t=p.above(dy);
            if(!s.inside(t)||!FrontierSlice.clear(s.state(t)))return false;
            if(Math.max(Math.abs((long)x),Math.abs((long)z))>=1200&&!WildDiscoveries.reserved(x,z)
                &&FrontierRegion.fromBiome(s.level.getBiome(t))!=FrontierRegion.SILVER_FOREST)return false;
            plan.put(t,FrontierBlocks.SILVER_SPRUCE_LOG.get().defaultBlockState());
        }
        for(int dy=2;dy<=h+1;dy++){
            int fromTop=h+1-dy;
            int radius=fromTop==0?0:fromTop<=2?1:Math.min(3,1+fromTop/2);
            if(fromTop>=4&&fromTop%2==1)radius=Math.max(1,radius-1);
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
                if(Math.abs(dx)+Math.abs(dz)>radius+1 || dx==0&&dz==0&&dy<h)continue;
                BlockPos leaf=p.offset(dx,dy,dz);
                if(!s.inside(leaf)||!FrontierSlice.clear(s.state(leaf))||cacheReserve(leaf.getX(),leaf.getZ())
                    ||FrontierSlice.nearTrail(leaf.getX(),leaf.getZ(),0))return false;
                if(Math.max(Math.abs((long)x),Math.abs((long)z))>=1200&&!WildDiscoveries.reserved(x,z)
                    &&(WildDiscoveries.reserved(leaf.getX(),leaf.getZ())||
                    FrontierRegion.fromBiome(s.level.getBiome(leaf))!=FrontierRegion.SILVER_FOREST))return false;
                int distance=Math.max(1,Math.min(6,Math.abs(dx)+Math.abs(dz)+Math.max(0,dy-h+1)));
                plan.put(leaf,FrontierBlocks.SILVER_SPRUCE_LEAVES.get().defaultBlockState()
                    .setValue(LeavesBlock.DISTANCE,distance).setValue(LeavesBlock.PERSISTENT,false));
            }
        }
        return s.apply(plan);
    }

    private static boolean cache(FrontierSlice s){
        BlockPos p=s.surface(CACHE_X,CACHE_Z);
        if(p==null)return false;
        Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
        // One 3x3 open floor and a graded east approach for the fox. Reserve the whole grove around them.
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)
            if(!flatTile(s,plan,p.offset(dx,0,dz)))return false;
        int feet=p.getY();
        for(int x=CACHE_X+2;x<=CACHE_X+5;x++){
            BlockPos natural=s.surface(x,CACHE_Z);
            if(natural==null)return false;
            feet=Math.clamp(natural.getY(),feet-1,feet+1);
            if(!flatTile(s,plan,new BlockPos(x,feet,CACHE_Z)))return false;
        }
        plan.put(p,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,Direction.EAST));
        if(!s.apply(plan))return false;
        if(s.level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity chest){
            chest.setLootTable(BuiltInLootTables.IGLOO_CHEST);
            chest.setLootTableSeed(p.asLong()^s.level.getSeed()^0x41676172746861L);
        }
        return true;
    }
    private static boolean flatTile(FrontierSlice s,Map<BlockPos,BlockState> plan,BlockPos p){
        BlockPos natural=s.surface(p.getX(),p.getZ());
        if(natural==null||Math.abs(natural.getY()-p.getY())>3)return false;
        for(int h=0;h<=1;h++){
            BlockPos at=p.above(h);BlockState old=s.state(at);
            if(!s.inside(at)||!FrontierSlice.clear(old)&&!FrontierSlice.natural(old))return false;
            plan.put(at,Blocks.AIR.defaultBlockState());
        }
        BlockPos floor=p.below();
        if(!s.inside(floor)||!FrontierSlice.clear(s.state(floor))&&!FrontierSlice.natural(s.state(floor)))return false;
        plan.put(floor,AgarthaBlocks.MARBLE.get().defaultBlockState());
        for(int depth=2;depth<=4;depth++){
            BlockPos at=p.below(depth);
            if(s.fullNatural(at))return true;
            if(!s.inside(at)||!FrontierSlice.clear(s.state(at)))return false;
            plan.put(at,DecorBlocks.DEEP_BRICKS.full().get().defaultBlockState());
        }
        return false;
    }
}

