package com.agartha.sun;

import com.agartha.lower.LowerAgartha;
import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.CityStructure;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/** Same-world passage with at most a radius-one transient ticket, released on every outcome. */
final class SunTravel {
    static final String ORIGIN="sun_passage_origin";
    private static final Map<UUID,Journey> PENDING=new HashMap<>();
    private static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    static boolean pending(ServerPlayer p){return PENDING.containsKey(p.getUUID());}
    static void cancel(ServerPlayer p){Journey j=PENDING.get(p.getUUID());if(j!=null)finish(j,null,false);}
    private SunTravel(){}
    private static final class Journey{
        final UUID id;final ResourceKey<Level> from;final Vec3 start;final CompoundTag origin;
        ServerLevel to;BlockPos pos;CompletableFuture<?> ready;boolean enter,ticketHeld;int age;
        Journey(ServerPlayer p,boolean enter,CompoundTag origin){
            id=p.getUUID();from=p.level().dimension();start=p.position();this.origin=origin;this.enter=enter;
        }
        void prepare(ServerLevel t,BlockPos q){
            to=t;pos=q;ticketHeld=true;ready=t.getChunkSource().addTicketAndLoadWithRadius(SunRegistries.PASSAGE_TICKET.get(),ChunkPos.containing(q),1);
        }
    }
    private static boolean eligible(ServerPlayer p){
        return p.isAlive()&&!p.isSpectator()&&!p.isRemoved()&&!p.isPassenger()&&!p.isVehicle()&&!p.isChangingDimension()
            &&!p.isSleeping()&&!p.isUsingItem()&&p.connection!=null&&p.connection.isAcceptingMessages()&&p.connection.hasClientLoaded()&&!LowerAgartha.pending(p)&&!com.agartha.transition.AgarthaTransition.pending(p);
    }
    static boolean enter(ServerPlayer p,SunBoss.Kind k){
        ServerLevel target=p.level().getServer().getLevel(SunArena.LEVEL);
        if(target==null||!eligible(p)||PENDING.containsKey(p.getUUID())||p.level().dimension().equals(SunArena.LEVEL))return false;
        CompoundTag tag=new CompoundTag();tag.putString("dimension",p.level().dimension().identifier().toString());
        tag.putDouble("x",p.getX());tag.putDouble("y",p.getY());tag.putDouble("z",p.getZ());
        tag.putFloat("yaw",p.getYRot());tag.putFloat("pitch",p.getXRot());
        return begin(p,target,SunArena.landing(k),true,tag);
    }
    static boolean exit(ServerPlayer p){
        if(!p.level().dimension().equals(SunArena.LEVEL)||!eligible(p)||PENDING.containsKey(p.getUUID()))return false;
        var tag=p.getPersistentData().getCompound(ORIGIN).orElse(null);
        var server=p.level().getServer();ServerLevel target=null;BlockPos q=null;
        if(tag!=null){
            Identifier name=Identifier.tryParse(tag.getStringOr("dimension",""));
            if(name!=null){
                ResourceKey<Level> k=ResourceKey.create(Registries.DIMENSION,name);
                if(k.equals(AgarthaTeleport.AGARTHA_LEVEL)||k.equals(LowerAgartha.LOWER_LEVEL)){
                    double x=tag.getDoubleOr("x",Double.NaN),y=tag.getDoubleOr("y",Double.NaN),z=tag.getDoubleOr("z",Double.NaN);
                    if(Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z)){
                        target=server.getLevel(k);q=BlockPos.containing(x,y,z);
                        if(target!=null&&(!target.getWorldBorder().isWithinBounds(q)||!target.isInWorldBounds(q))){target=null;q=null;}
                    }
                }
            }
        }
        if(target==null){target=server.getLevel(AgarthaTeleport.AGARTHA_LEVEL);q=CityStructure.ARRIVAL;tag=null;}
        return target!=null&&begin(p,target,q,false,tag);
    }
    private static boolean begin(ServerPlayer p,ServerLevel l,BlockPos pos,boolean enter,CompoundTag tag){
        Journey j=new Journey(p,enter,tag);PENDING.put(p.getUUID(),j);
        try{
            j.prepare(l,pos);p.sendSystemMessage(Component.translatable("sun.agartha.passage"),true);return true;
        }catch(RuntimeException e){finish(j,p,false);return false;}
    }
    private static void release(Journey j){
        if(j.to==null||!j.ticketHeld)return;
        var l=j.to;var c=ChunkPos.containing(j.pos);j.ticketHeld=false;j.to=null;
        for(var other:PENDING.values())if(other!=j&&other.ticketHeld&&other.to==l&&ChunkPos.containing(other.pos).equals(c))return;
        try{l.getChunkSource().removeTicketWithRadius(SunRegistries.PASSAGE_TICKET.get(),c,1);}
        catch(RuntimeException e){LOG.warn("Cannot release solar passage ticket "+c,e);}
    }
    private static void finish(Journey j,ServerPlayer p,boolean success){
        PENDING.remove(j.id);release(j);
        if(p!=null)p.sendSystemMessage(Component.translatable(success?"sun.agartha.arrived":"sun.agartha.passage_failed"),true);
    }
    static void tick(ServerTickEvent.Post event){
        if(PENDING.isEmpty())return;
        for(Journey j:PENDING.values().toArray(Journey[]::new)){
            ServerPlayer p=event.getServer().getPlayerList().getPlayer(j.id);
            if(p==null||!eligible(p)||!p.level().dimension().equals(j.from)||p.position().distanceToSqr(j.start)>64
                ||++j.age>400||j.ready.isCompletedExceptionally()){finish(j,p,false);continue;}
            if(j.age<8||!j.ready.isDone())continue;
            try{
            if(j.ready.getNow(null) instanceof ChunkResult<?> result&&!result.isSuccess()){finish(j,p,false);continue;}
            Vec3 at=null;
            if(j.enter){
                if(SunArena.loaded(j.to,j.pos)&&j.to.getBlockState(j.pos.below()).is(com.agartha.registry.AgarthaBlocks.STAR_MOSAIC.get())
                    &&clear(j.to,p,j.pos))at=Vec3.atBottomCenterOf(j.pos);
            }else{
                for(BlockPos b:BlockPos.withinManhattan(j.pos,5,4,5))if(clear(j.to,p,b)){at=Vec3.atBottomCenterOf(b);break;}
                if(at==null&&!j.pos.equals(CityStructure.ARRIVAL)){
                    ServerLevel fallback=event.getServer().getLevel(AgarthaTeleport.AGARTHA_LEVEL);
                    if(fallback!=null){release(j);try{j.prepare(fallback,CityStructure.ARRIVAL);}catch(RuntimeException ex){finish(j,p,false);}continue;}
                }
            }
            if(at==null){finish(j,p,false);continue;}
            float yaw=j.origin==null?0:j.origin.getFloatOr("yaw",0),pitch=j.origin==null?0:j.origin.getFloatOr("pitch",0);
            if(!Float.isFinite(yaw))yaw=0;if(!Float.isFinite(pitch))pitch=0;pitch=Math.clamp(pitch,-90F,90F);
            boolean ok=p.teleportTo(j.to,at.x,at.y,at.z,Set.of(),j.enter?180:yaw,j.enter?0:pitch,true);
            if(ok){
                p.setDeltaMovement(Vec3.ZERO);p.resetFallDistance();
                if(j.enter)p.getPersistentData().put(ORIGIN,j.origin);
                else {p.getPersistentData().remove(ORIGIN);SunBoss.clearBar(p);}
            }
            finish(j,p,ok);
            }catch(RuntimeException ex){LOG.warn("Solar passage failed",ex);finish(j,p,false);}
        }
    }
    private static boolean clear(ServerLevel l,ServerPlayer p,BlockPos b){
        if(!SunArena.solidFloor(l,b))return false;
        double w=Math.max(.31,p.getBbWidth()/2.0);
        AABB box=new AABB(b.getX()+.5-w,b.getY(),b.getZ()+.5-w,b.getX()+.5+w,b.getY()+Math.max(1.8,p.getBbHeight()),b.getZ()+.5+w);
        return SunArena.loadedBox(l,box)&&l.noCollision(p,box)&&!l.containsAnyLiquid(box);
    }
    static void stopping(ServerStoppingEvent e){for(Journey j:PENDING.values().toArray(Journey[]::new))finish(j,null,false);SunBoss.clearBarsOnStop();}
}
