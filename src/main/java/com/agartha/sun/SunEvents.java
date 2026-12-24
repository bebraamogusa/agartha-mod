package com.agartha.sun;

import com.agartha.registry.DecorBlocks;
import com.agartha.ecosystem.AgarthaFauna;
import com.agartha.energy.AgarthaMachines;
import com.agartha.lower.LowerAgartha;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.AgarthaItems;
import com.agartha.registry.FrontierBlocks;
import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.FrontierRegion;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** A predictable five-window cycle tied to authoritative game time. No weather/gravity gamerule or permanent world edit. */
public final class SunEvents {
    public enum Event { NONE,GREAT_AURORA,POLAR_STORM,STARFALL,SUN_FESTIVAL,ECLIPSE }
    private static final Event[] EVENTS=Event.values();
    public static final long PERIOD=16000,ACTIVE=3600;
    public record Snapshot(Event event,int remaining,Event next,int delay,long epoch){}
    private SunEvents(){}
    public static Snapshot schedule(long time){
        long epoch=Math.floorDiv(time,PERIOD),phase=Math.floorMod(time,PERIOD);
        Event event=EVENTS[1+Math.floorMod(epoch,5)];
        Event next=EVENTS[1+Math.floorMod(epoch+1,5)];
        return new Snapshot(phase<ACTIVE?event:Event.NONE,phase<ACTIVE?(int)(ACTIVE-phase):0,next,(int)(PERIOD-phase),epoch);
    }
    private static Snapshot now(ServerLevel l){return schedule(l.getServer().overworld().getGameTime());}
    public static boolean polarStorm(ServerLevel l,BlockPos p){
        long time=l.getServer().overworld().getGameTime();
        return (l.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)||l.dimension().equals(LowerAgartha.LOWER_LEVEL))
            &&Math.floorMod(time,PERIOD)<ACTIVE && Math.floorMod(Math.floorDiv(time,PERIOD),5)==1;
    }
    private static Component label(Event e){return Component.translatable("sun.agartha.event."+e.name().toLowerCase(java.util.Locale.ROOT));}
    public static int status(ServerPlayer p){
        Snapshot s=now(p.level());Event current=SunDefense.active(p)?Event.ECLIPSE:s.event();
        int remaining=SunDefense.active(p)?(int)Math.max(0,p.getPersistentData().getLongOr("sun_defense_deadline",0)-p.level().getServer().overworld().getGameTime()):s.remaining();
        p.sendSystemMessage(Component.translatable("sun.agartha.clock",label(current),Math.max(0,remaining/20),label(s.next()),s.delay()/20),false);
        if(SunDefense.active(p))p.sendSystemMessage(Component.translatable("sun.agartha.local_eclipse"),false);
        return 1;
    }
    private static final class Ledger extends SavedData{
        long epoch;int mask;
        long nextGrowthAttempt=Long.MIN_VALUE;
        Ledger(){this(-1,0);}Ledger(long epoch,int mask){this.epoch=epoch;this.mask=mask;}
        static final Codec<Ledger> CODEC=RecordCodecBuilder.create(i->i.group(
            Codec.LONG.optionalFieldOf("epoch",-1L).forGetter(l->l.epoch),
            Codec.INT.optionalFieldOf("mask",0).forGetter(l->l.mask)).apply(i,Ledger::new));
        static final SavedDataType<Ledger> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath("agartha","sun_events"),Ledger::new,CODEC);
        void ensure(long e){if(epoch!=e){epoch=e;mask=0;nextGrowthAttempt=Long.MIN_VALUE;setDirty();}}
        boolean has(int bit){return (mask&(1<<bit))!=0;}
        void mark(int bit){mask|=1<<bit;setDirty();}
    }
    static void tickFor(ServerPlayer p){
        if(!p.isAlive()||p.isSpectator()||!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL))return;
        if(Math.floorMod(p.tickCount+p.getId(),40)!=0)return;
        ServerLevel l=p.level();Snapshot s=now(l);boolean defense=SunDefense.active(p);
        Event active=defense?Event.ECLIPSE:s.event();
        if(p.connection.isAcceptingMessages()&&p.connection.hasChannel(SunEventPayload.TYPE)){
            int remaining=defense?(int)Math.max(0,p.getPersistentData().getLongOr("sun_defense_deadline",0)-l.getServer().overworld().getGameTime()):s.remaining();
            PacketDistributor.sendToPlayer(p,new SunEventPayload(active.ordinal(),remaining,s.next().ordinal(),s.delay()));
        }
        if(active==Event.NONE)return;
        if(active==Event.POLAR_STORM){
            if(l.canSeeSky(p.blockPosition().above())){
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,65,0,false,false,true));
                // Cosmetic burst only: do not spawn the opaque vanilla flake directly on the camera.
                // Four small clusters 6 blocks away, rotating slowly without consuming world RNG.
                double phase=Math.floorMod(l.getGameTime()+p.getId()*31L,720L)*(Math.PI/360.0);
                for(int i=0;i<4;i++){
                    double a=phase+i*Math.PI*.5;
                    l.sendParticles(p,ParticleTypes.SNOWFLAKE,false,false,p.getX()+6*Math.cos(a),
                        p.getY()+1.6+(i%2)*.9,p.getZ()+6*Math.sin(a),2,.35,.55,.35,.022);
                }
            }
            return;
        }
        if(active==Event.ECLIPSE){
            if(l.canSeeSky(p.blockPosition().above())){
                // Cosmetic eclipse only: reuse the existing custom frost sprite away from the camera.
                // Same maximum six particles/player per 40 ticks; no extra RNG or chunks.
                double phase=Math.floorMod(l.getGameTime()+p.getId()*31L,720L)*(Math.PI/360.0);
                for(int i=0;i<3;i++){
                    double a=phase+i*Math.PI*2/3;
                    l.sendParticles(p,com.agartha.particle.AgarthaParticles.FROST_SPARK.get(),false,false,p.getX()+5*Math.cos(a),
                        p.getY()+1.6+(i%2)*.7,p.getZ()+5*Math.sin(a),2,.35,.4,.35,.012);
                }
            }
            if(!defense&&SunDefense.nearGate(p)){
                Ledger d=l.getDataStorage().computeIfAbsent(Ledger.TYPE);d.ensure(s.epoch());
                if(!d.has(10)&&SunDefense.natural(p,8,266,l.getServer().overworld().getGameTime()+Math.min(600,s.remaining())))d.mark(10);
            }
            return;
        }
        if(active==Event.GREAT_AURORA){
            if(l.canSeeSky(p.blockPosition().above())){
                l.sendParticles(p,ParticleTypes.GLOW,false,false,p.getX(),p.getY()+3,p.getZ(),10,3,1.2,3,.035);
                p.addEffect(new MobEffectInstance(MobEffects.HASTE,65,0,false,false,true));
            }
            Ledger d=l.getDataStorage().computeIfAbsent(Ledger.TYPE);d.ensure(s.epoch());
            // A maximum of two temporary light-following visitors per event, only in loaded city chunks.
            int[][] lights={{70,112},{-70,112}};
            for(int i=0;i<lights.length;i++)if(!d.has(4+i)&&near(p,lights[i][0],lights[i][1],45)
                &&firefly(l,lights[i][0],lights[i][1],l.getServer().overworld().getGameTime()+Math.min(s.remaining(),1000)))d.mark(4+i);
            if(near(p,-856,8,25)&&FrontierRegion.at(p.getBlockX(),p.getBlockZ())==FrontierRegion.CRYSTAL_CAVES){
                for(int bit=6;bit<=9;bit++)if(!d.has(bit)){
                    if(l.getGameTime()<d.nextGrowthAttempt)break;
                    boolean grown=grow(l,p);
                    // Shift a failed scan past this player's next fixed 40-tick
                    // phase, so one bare stretch cannot starve the whole cave.
                    d.nextGrowthAttempt=l.getGameTime()+(grown?40:41);
                    if(grown)d.mark(bit);
                    break;
                }
            }
            return;
        }
        if(active==Event.STARFALL){
            l.sendParticles(p,ParticleTypes.END_ROD,false,false,p.getX(),p.getY()+5,p.getZ(),8,3,2,3,.05);
            Ledger d=l.getDataStorage().computeIfAbsent(Ledger.TYPE);d.ensure(s.epoch());
            int[][] sites={{24,850},{-24,850},{832,20},{0,288}};
            for(int i=0;i<sites.length;i++)if(!d.has(i)&&near(p,sites[i][0],sites[i][1],64)&&meteor(l,sites[i][0],sites[i][1]))d.mark(i);
            return;
        }
        if(active==Event.SUN_FESTIVAL&&near(p,3,116,48)){
            l.sendParticles(p,ParticleTypes.HAPPY_VILLAGER,false,false,p.getX(),p.getY()+1,p.getZ(),8,2,.6,2,.02);
            p.addEffect(new MobEffectInstance(MobEffects.LUCK,65,0,false,false,true));
        }
    }
    private static boolean near(ServerPlayer p,int x,int z,double r){
        double dx=p.getX()-x,dz=p.getZ()-z;return dx*dx+dz*dz<=r*r;
    }
    private static boolean firefly(ServerLevel l,int bx,int bz,long deadline){
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)for(int y=88;y<=93;y++){
            BlockPos source=new BlockPos(bx+dx,y,bz+dz);
            if(!SunArena.loaded(l,source))continue;
            var state=l.getBlockState(source);
            if(!state.is(AgarthaBlocks.LANTERN.get())&&!state.is(Blocks.LANTERN)&&!state.is(Blocks.OCHRE_FROGLIGHT)
                &&!state.is(DecorBlocks.SOLAR_LIGHT.get())&&!state.is(DecorBlocks.SUN_CAGE_LANTERN.get()))continue;
            var m=AgarthaFauna.AURORA_FIREFLY.get().create(l,EntitySpawnReason.EVENT);
            if(m==null)return false;
            m.setPos(source.getX()+.5,source.getY()+1.6,source.getZ()+.5);
            if(!SunArena.safe(l,m))continue;
            m.getPersistentData().putLong("sun_event_deadline",deadline);
            return l.addFreshEntity(m);
        }
        return false;
    }
    static void expire(EntityTickEvent.Post e){
        if(e.getEntity().getType()!=AgarthaFauna.AURORA_FIREFLY.get()||!(e.getEntity().level() instanceof ServerLevel l))return;
        long deadline=e.getEntity().getPersistentData().getLongOr("sun_event_deadline",-1);
        if(deadline>=0&&l.getServer().overworld().getGameTime()>=deadline)e.getEntity().discard();
    }
    private static boolean grow(ServerLevel l,ServerPlayer p){
        // No excavations or replaced blocks; only add a supported crystal to a bare aurorite surface inside the natural chamber.
        int ox=p.getBlockX(),oz=p.getBlockZ();
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++){
            int x=ox+dx,z=oz+dz;
            if(Math.abs(x+856)>18||Math.abs(z)>14||!SunArena.loaded(l,x,z))continue;
            for(int y=79;y<=89;y++){
                BlockPos a=new BlockPos(x,y,z),q;
                if(!l.getBlockState(a).is(AgarthaBlocks.AURORITE.get()))continue;
                for(var side:new net.minecraft.core.Direction[]{net.minecraft.core.Direction.UP,net.minecraft.core.Direction.NORTH,
                    net.minecraft.core.Direction.EAST,net.minecraft.core.Direction.SOUTH,net.minecraft.core.Direction.WEST}){
                    q=a.relative(side);if(!SunArena.loaded(l,q)||!l.isPositionEntityTicking(q)||!l.getBlockState(q).isAir()
                        ||!l.getBlockState(q.above()).isAir())continue;
                    var base=l.getBlockState(q.below());
                    if(!base.is(AgarthaBlocks.AURORITE.get())&&!base.is(Blocks.CALCITE)&&!base.is(Blocks.STONE)
                        &&!base.is(Blocks.AMETHYST_BLOCK)&&!base.is(Blocks.PACKED_ICE)&&!base.is(FrontierBlocks.ETERNAL_ICE.get()))continue;
                    if(q.distToCenterSqr(p.position())<4)continue;
                    var state=FrontierBlocks.CRYSTAL_CLUSTER.get().defaultBlockState();
                    if(state.canSurvive(l,q)&&l.setBlockAndUpdate(q,state)){
                        l.sendParticles(ParticleTypes.GLOW,q.getX()+.5,q.getY()+.5,q.getZ()+.5,14,.2,.3,.2,.01);return true;
                    }
                }
            }
        }
        return false;
    }
    private static boolean meteor(ServerLevel l,int sx,int sz){
        for(int r=0;r<=3;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
            int x=sx+dx,z=sz+dz;
            if(!SunArena.loaded(l,x,z))continue;
            int y=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            BlockPos q=new BlockPos(x,y+5,z);
            if(!l.isInWorldBounds(q)||!l.isPositionEntityTicking(q)||!l.canSeeSky(q)||!l.getBlockState(q).isAir())continue;
            ItemEntity star=new ItemEntity(l,x+.5,y+5,z+.5,new ItemStack(AgarthaMachines.STAR_DUST.get(),2),0,-.12,0);
            star.setDefaultPickUpDelay();
            if(l.addFreshEntity(star)){l.sendParticles(ParticleTypes.END_ROD,x+.5,y+4,z+.5,22,.15,1,.15,.035);return true;}
        }
        return false;
    }
    public static int festival(ServerPlayer p){
        if(p.isSpectator()||!p.isAlive()||!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)||!near(p,3,116,8)){
            p.sendSystemMessage(Component.translatable("sun.agartha.festival_place"),false);return 0;
        }
        Snapshot s=now(p.level());
        if(s.event()!=Event.SUN_FESTIVAL){p.sendSystemMessage(Component.translatable("sun.agartha.festival_closed"),false);return 0;}
        if(p.getPersistentData().getLongOr("sun_festival_trade",-1)==s.epoch()){
            p.sendSystemMessage(Component.translatable("sun.agartha.festival_done"),false);return 0;
        }
        for(int i=0;i<p.getInventory().getContainerSize();i++){
            ItemStack coin=p.getInventory().getItem(i);
            if(!coin.is(AgarthaItems.AGARTHAN_COIN.get()))continue;
            p.getPersistentData().putLong("sun_festival_trade",s.epoch());coin.shrink(1);p.getInventory().setChanged();
            SunProgress.give(p,new ItemStack(AgarthaMachines.STAR_DUST.get(),3));
            p.sendSystemMessage(Component.translatable("sun.agartha.festival_trade"),false);return 1;
        }
        p.sendSystemMessage(Component.translatable("sun.agartha.festival_coin"),false);return 0;
    }
}
