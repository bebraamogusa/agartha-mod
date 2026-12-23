package com.agartha.ecosystem;

import com.agartha.teleport.AgarthaTeleport;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.FrontierBlocks;
import com.agartha.worldgen.FrontierRegion;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Separate bounded, local frontier habitats. The original 15 city habitats stay untouched. */
public final class FrontierWildlife {
    private FrontierWildlife() {}
    public static void register(){NeoForge.EVENT_BUS.addListener(FrontierWildlife::nearby);}

    private enum Kind { FOX, DEER, WHALE }
    private record Site(int bit,Kind kind,int x,int z) {}
    private static final Site[] SITES={
        new Site(0,Kind.FOX,812,24),
        new Site(1,Kind.DEER,24,832),
        new Site(2,Kind.DEER,-24,832),
        new Site(3,Kind.WHALE,68,1288)
    };
    public static final int FOREST_CACHE_X=808,FOREST_CACHE_Z=24;

    private static final class Ledger extends SavedData {
        private int mask;
        private final long[] retryAfter=new long[SITES.length];
        private Ledger(){this(0);}
        private Ledger(int mask){this.mask=mask;}
        private static final Codec<Ledger> CODEC=RecordCodecBuilder.create(i ->
            i.group(Codec.INT.optionalFieldOf("settled",0).forGetter(l->l.mask)).apply(i,Ledger::new));
        private static final SavedDataType<Ledger> TYPE=new SavedDataType<>(
            Identifier.fromNamespaceAndPath("agartha","frontier_habitats"),Ledger::new,CODEC);
        boolean has(int bit){return (mask & 1<<bit)!=0;}
        boolean allSettled(){int all=(1<<SITES.length)-1;return (mask&all)==all;}
        boolean retryReady(int bit,long now){return now>=retryAfter[bit];}
        void delayRetry(int bit,long now){retryAfter[bit]=now+200;}
        void mark(int bit){if(!has(bit)){mask|=1<<bit;setDirty();}}
    }

    /** The actual generated cache; never searches an unloaded chunk or fabricates a coordinate. */
    public static BlockPos forestCache(ServerLevel l){
        if(!AgarthaFauna.loaded(l,FOREST_CACHE_X,FOREST_CACHE_Z))return null;
        int top=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,FOREST_CACHE_X,FOREST_CACHE_Z);
        for(int y=top+1;y>=top-6;y--){
            BlockPos p=new BlockPos(FOREST_CACHE_X,y,FOREST_CACHE_Z);
            if(l.isInWorldBounds(p)&&l.getBlockState(p).is(Blocks.CHEST))return p;
        }
        return null;
    }

    private static boolean genuineSolar(ServerLevel l,int x,int z){
        // The landmark feature plants the flower/sand patch near z+4; don't settle on old vacant terrain.
        BlockPos.MutableBlockPos probe=new BlockPos.MutableBlockPos();
        for(int dx=-3;dx<=3;dx++)for(int dz=1;dz<=7;dz++){
            int bx=x+dx,bz=z+dz;
            var chunk=l.getChunkSource().getChunkNow(bx>>4,bz>>4);
            if(chunk==null)continue;
            // ChunkAccess height is last occupied, while Level height is first available.
            int y=chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,bx,bz)+1;
            for(int dy=-2;dy<=1;dy++){
                var state=chunk.getBlockState(probe.set(bx,y+dy,bz));
                if(state.is(FrontierBlocks.DAWN_FLOWER.get())||state.is(FrontierBlocks.STAR_SAND.get()))return true;
            }
        }
        return false;
    }

    private static boolean genuineIsland(ServerLevel l){
        if(!AgarthaFauna.loaded(l,8,1288))return false;
        int y=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,8,1288);
        if(y<170)return false;
        for(int dy=-1;dy>=-8;dy--) if(l.getBlockState(new BlockPos(8,y+dy,1288)).is(AgarthaBlocks.STAR_MOSAIC.get()))return true;
        return false;
    }

    private static boolean landmark(ServerLevel l,Site s){
        FrontierRegion region=FrontierRegion.at(s.x,s.z);
        return switch(s.kind){
            case FOX -> region==FrontierRegion.SILVER_FOREST&&forestCache(l)!=null;
            case DEER -> region==FrontierRegion.SOLAR_FIELDS&&genuineSolar(l,s.x,s.z);
            case WHALE -> region==FrontierRegion.FLOATING_ISLANDS&&genuineIsland(l);
        };
    }

    private static void nearby(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator()
            ||!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            ||Math.floorMod(p.tickCount+p.getId(),100)!=0)return;
        ServerLevel l=p.level();Ledger ledger=null;long now=l.getGameTime();
        for(Site s:SITES){
            double dx=p.getX()-s.x,dz=p.getZ()-s.z;
            if(dx*dx+dz*dz>96*96||(ledger!=null&&ledger.has(s.bit))||!AgarthaFauna.loaded(l,s.x,s.z))continue;
            if(ledger==null)ledger=l.getDataStorage().computeIfAbsent(Ledger.TYPE);
            if(ledger.allSettled())return;
            if(ledger.has(s.bit)||!ledger.retryReady(s.bit,now))continue;
            if(!landmark(l,s)){
                if(failedProbeComplete(l,s))ledger.delayRetry(s.bit,now);
                continue;
            }
            int slot=100+s.bit;
            AABB around=new AABB(s.x-64,45,s.z-64,s.x+64,245,s.z+64);
            if(!l.getEntitiesOfClass(FaunaMob.class,around,m->m.habitatSlot()==slot).isEmpty()){
                ledger.mark(s.bit);continue;
            }
            if(spawn(l,s,slot))ledger.mark(s.bit);
            else if(failedProbeComplete(l,s))ledger.delayRetry(s.bit,now);
        }
    }

    private static boolean failedProbeComplete(ServerLevel l,Site s){
        if(!AgarthaFauna.candidateChunksReady(l,s.x,s.z,8))return false;
        // The whale's actual island landmark is in a separate chunk from the spawn point.
        return s.kind!=Kind.WHALE||AgarthaFauna.loaded(l,8,1288);
    }

    private static boolean spawn(ServerLevel l,Site s,int slot){
        FaunaMob m=switch(s.kind){
            case FOX -> AgarthaFauna.POLAR_FOX.get().create(l,EntitySpawnReason.STRUCTURE);
            case DEER -> AgarthaFauna.AURORA_DEER.get().create(l,EntitySpawnReason.STRUCTURE);
            case WHALE -> AgarthaFauna.CLOUD_WHALE.get().create(l,EntitySpawnReason.STRUCTURE);
        };
        if(m==null)return false;
        m.assignHabitatSlot(slot);
        if(s.kind==Kind.WHALE){
            // CloudWhale initializes its unchanged local ellipse on the first high-altitude tick.
            m.setPos(s.x,218,s.z);
            return safeBox(l,m)&&l.isInWorldBounds(m.blockPosition().above(5))&&l.addFreshEntity(m);
        }
        for(int r=0;r<=4;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
            int x=s.x+dx,z=s.z+dz;
            if(!AgarthaFauna.loaded(l,x,z))continue;
            int top=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            for(int d=0;d<=3;d++){
                int y=top-d;
                if(d==3){
                    BlockPos t=new BlockPos(x,top,z),back=t.below();
                    if(!l.getBlockState(t).is(Blocks.SNOW))continue;
                    var state=l.getBlockState(back);
                    if(!state.getFluidState().isEmpty()||!Block.isFaceFull(state.getCollisionShape(l,back),Direction.UP))continue;
                    y=top+1;
                }
                BlockPos at=new BlockPos(x,y,z);
                if(!AgarthaFauna.safeFloor(l,at))continue;
                m.snapTo(at,0,0);
                if(!safeBox(l,m))continue;
                m.setHomeTo(at,s.kind==Kind.FOX?18:12);
                return l.addFreshEntity(m);
            }
        }
        return false;
    }

    private static boolean safeBox(ServerLevel l,FaunaMob m){
        return AgarthaFauna.loadedBox(l,m.getBoundingBox())&&l.isPositionEntityTicking(m.blockPosition())
            &&l.getWorldBorder().isWithinBounds(m.getBoundingBox())&&l.noCollision(m,m.getBoundingBox())
            &&!l.containsAnyLiquid(m.getBoundingBox());
    }
}
