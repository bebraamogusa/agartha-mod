package com.agartha.lower;

import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.CityStructure;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Cross-layer lift has its own bounded asynchronous chunk ticket and never touches the original return-point NBT. */
public final class LowerAgartha {
    public static final ResourceKey<Level> LOWER_LEVEL=ResourceKey.create(Registries.DIMENSION,Identifier.fromNamespaceAndPath("agartha","lower_agartha"));
    public static final BlockPos UPPER_PANEL=new BlockPos(-5,90,220),UPPER_RETURN=new BlockPos(-5,89,222);
    private static final DeferredRegister<TicketType> TICKETS=DeferredRegister.create(Registries.TICKET_TYPE,"agartha");
    private static final java.util.function.Supplier<TicketType> TICKET=TICKETS.register("lower_lift",
        ()->new TicketType(0,TicketType.FLAG_LOADING|TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    private static final Map<UUID,Lift> PENDING=new HashMap<>();
    private static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    private LowerAgartha(){}
    public static void register(IEventBus modBus){
        LowerDungeon.register(modBus);LowerMobs.register(modBus);TICKETS.register(modBus);
        NeoForge.EVENT_BUS.addListener(LowerQuest::tick);NeoForge.EVENT_BUS.addListener(LowerQuest::interact);
        NeoForge.EVENT_BUS.addListener(LowerEncounters::tick);
        NeoForge.EVENT_BUS.addListener(LowerAgartha::tick);NeoForge.EVENT_BUS.addListener(LowerAgartha::stopping);
    }
    private static boolean eligible(ServerPlayer p){
        return p.isAlive()&&!p.isRemoved()&&!p.isSpectator()&&!p.isSleeping()&&!p.isPassenger()&&!p.isVehicle()
            &&!p.isChangingDimension()&&!p.isUsingItem()&&p.connection!=null&&p.connection.isAcceptingMessages()&&p.connection.hasClientLoaded();
    }
    public static boolean pending(ServerPlayer p){return PENDING.containsKey(p.getUUID());}
    public static boolean enter(ServerPlayer p){
        if(!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)||
            p.getEyePosition().distanceToSqr(UPPER_PANEL.getCenter())>36||!LowerQuest.eligibleEntry(p)){
            LowerQuest.say(p,"entry_locked");return false;
        }
        return begin(p,true);
    }
    public static boolean exit(ServerPlayer p){
        if(!p.level().dimension().equals(LOWER_LEVEL)){LowerQuest.say(p,"exit_wrong");return false;}
        return begin(p,false);
    }
    private static boolean begin(ServerPlayer p,boolean down){
        if(!eligible(p)||pending(p)||com.agartha.transition.AgarthaTransition.pending(p)||com.agartha.sun.SunRuntime.pending(p)){LowerQuest.say(p,"lift_busy");return false;}
        ServerLevel destination=p.level().getServer().getLevel(down?LOWER_LEVEL:AgarthaTeleport.AGARTHA_LEVEL);
        if(destination==null){LowerQuest.say(p,"lift_failed");return false;}
        Lift lift=new Lift(p,down,destination,down?LowerDungeon.ENTRY:UPPER_RETURN);
        PENDING.put(p.getUUID(),lift);
        try{lift.prepare();LowerQuest.say(p,"lift_start");return true;}
        catch(RuntimeException e){LOG.warn("Cannot prepare lower lift",e);PENDING.remove(p.getUUID());release(lift);LowerQuest.say(p,"lift_failed");return false;}
    }
    private static void release(Lift j){
        if(!j.ticketHeld)return;
        ChunkPos chunk=ChunkPos.containing(j.target);
        j.ready=null;j.ticketHeld=false;
        for(Lift other:PENDING.values())if(other!=j&&other.ticketHeld&&other.level==j.level&&ChunkPos.containing(other.target).equals(chunk))return;
        try{j.level.getChunkSource().removeTicketWithRadius(TICKET.get(),chunk,1);}
        catch(RuntimeException error){LOG.warn("Cannot release lower lift ticket "+chunk,error);}
    }
    private static void finish(UUID id,ServerPlayer p,boolean success){
        Lift j=PENDING.remove(id);if(j!=null)release(j);
        if(!success&&p!=null&&p.connection!=null&&p.connection.isAcceptingMessages())LowerQuest.say(p,"lift_failed");
    }
    private static void tick(ServerTickEvent.Post event){
        if(PENDING.isEmpty())return;
        for(UUID id:PENDING.keySet().toArray(UUID[]::new)){
            Lift j=PENDING.get(id);if(j==null)continue;
            ServerPlayer p=event.getServer().getPlayerList().getPlayer(id);
            if(p==null||!eligible(p)||!p.connection.isAcceptingMessages()||!p.level().dimension().equals(j.origin)
                ||p.position().distanceToSqr(j.start)>256||++j.age>600||j.ready==null||j.ready.isCompletedExceptionally()){
                finish(id,p,false);continue;
            }
            if(j.age<8||!j.ready.isDone())continue;
            try{
            if(j.ready.getNow(null) instanceof net.minecraft.server.level.ChunkResult<?> result&&!result.isSuccess()){
                finish(id,p,false);continue;
            }
            Vec3 at=find(j.level,p,j.target,j.down);
            if(at==null&&!j.down&&!j.fallback){
                release(j);j.target=CityStructure.ARRIVAL;j.fallback=true;
                j.prepare();
                continue;
            }
            if(at==null){finish(id,p,false);continue;}
            boolean moved=p.teleportTo(j.level,at.x,at.y,at.z,Set.of(),180,0,true);
            if(moved){
                p.setDeltaMovement(Vec3.ZERO);p.resetFallDistance();
                if(j.down)LowerQuest.entered(p);else LowerQuest.say(p,"lift_return");
            }
            finish(id,p,moved);
            }catch(RuntimeException error){
                LOG.warn("Lower lift transfer failed",error);
                boolean moved=p.level()==j.level;
                if(moved&&j.down){try{LowerQuest.entered(p);}catch(RuntimeException questError){LOG.warn("Lower arrival record recovery deferred",questError);}}
                finish(id,p,moved);
            }
        }
    }
    private static void stopping(ServerStoppingEvent event){
        for(UUID id:PENDING.keySet().toArray(UUID[]::new))finish(id,null,false);
    }
    public static boolean safeFloor(ServerLevel l,ServerPlayer p,BlockPos at){
        if(!l.hasChunkAt(at)||!l.isInWorldBounds(at.above(2))||!l.isInWorldBounds(at.below())||!l.getWorldBorder().isWithinBounds(at))return false;
        var ground=l.getBlockState(at.below());
        if(!Block.isFaceFull(ground.getCollisionShape(l,at.below()),Direction.UP)||!ground.getFluidState().isEmpty()||
            ground.is(Blocks.MAGMA_BLOCK)||ground.is(Blocks.CACTUS)||ground.is(Blocks.CAMPFIRE)||ground.is(Blocks.SOUL_CAMPFIRE)||ground.is(Blocks.POWDER_SNOW))return false;
        if(!l.getBlockState(at).isAir()||!l.getBlockState(at.above()).isAir())return false;
        double half=Math.max(.3,p.getBbWidth()/2.0);
        AABB box=new AABB(at.getX()+.5-half,at.getY(),at.getZ()+.5-half,at.getX()+.5+half,at.getY()+Math.max(1.8,p.getBbHeight()),at.getZ()+.5+half);
        return l.noCollision(p,box)&&!l.containsAnyLiquid(box);
    }
    private static Vec3 find(ServerLevel level,ServerPlayer p,BlockPos target,boolean down){
        for(int d:new int[]{0,1,-1,2,-2}){
            if(down&&d!=0)continue;
            for(int r=0;r<=3;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                if(Math.max(Math.abs(x),Math.abs(z))!=r)continue;
                BlockPos at=target.offset(x,d,z);
                if(down&&LowerDungeon.area(at.getX(),at.getZ())!=LowerDungeon.Area.LOBBY)continue;
                if(safeFloor(level,p,at))return Vec3.atBottomCenterOf(at);
            }
        }
        return null;
    }
    private static final class Lift{
        final ResourceKey<Level> origin;final Vec3 start;final boolean down;final ServerLevel level;
        BlockPos target;CompletableFuture<?> ready;int age;boolean fallback,ticketHeld;
        Lift(ServerPlayer p,boolean down,ServerLevel level,BlockPos target){
            origin=p.level().dimension();start=p.position();this.down=down;this.level=level;this.target=target;
        }
        void prepare(){ticketHeld=true;ready=level.getChunkSource().addTicketAndLoadWithRadius(TICKET.get(),ChunkPos.containing(target),1);}
    }
}
