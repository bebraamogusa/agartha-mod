package com.agartha.sun;

import com.agartha.lower.LowerAgartha;
import com.agartha.lower.LowerMobs;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.FrontierBlocks;
import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Public server entry points. Commands are discoverable alternatives to physical markers, never remote summons. */
public final class SunRuntime {
    private static final BlockPos LOWER_GATE=new BlockPos(0,36,-5);
    private SunRuntime(){}
    public static void register(){
        NeoForge.EVENT_BUS.addListener(SunRuntime::use);
        NeoForge.EVENT_BUS.addListener(SunRuntime::playerTick);
        NeoForge.EVENT_BUS.addListener(SunTravel::tick);
        NeoForge.EVENT_BUS.addListener(SunTravel::stopping);
        NeoForge.EVENT_BUS.addListener(SunDefense::tickMob);
        NeoForge.EVENT_BUS.addListener(SunDefense::death);
        NeoForge.EVENT_BUS.addListener(SunDefense::target);
        NeoForge.EVENT_BUS.addListener(SunRuntime::cloneData);
        NeoForge.EVENT_BUS.addListener(SunRuntime::playerDeath);
        NeoForge.EVENT_BUS.addListener(SunRuntime::playerLogout);
        NeoForge.EVENT_BUS.addListener(SunRuntime::playerChangedDimension);
        NeoForge.EVENT_BUS.addListener(SunDefense::drops);
        NeoForge.EVENT_BUS.addListener(SunEvents::expire);
        LowerMobs.stormPredicate(SunEvents::polarStorm);
    }
    public static int status(ServerPlayer p){
        SunEvents.status(p);
        p.sendSystemMessage(Component.translatable("sun.agartha.roadmap"),false);
        if(!SunProgress.lowerComplete(p))p.sendSystemMessage(Component.translatable("sun.agartha.need_forge"),false);
        else if(!SunProgress.done(p,SunProgress.ECLIPSE))p.sendSystemMessage(Component.translatable("sun.agartha.defense_hint"),false);
        else{
            boolean heart=SunProgress.done(p,SunProgress.HEART),fang=SunProgress.done(p,SunProgress.FANG);
            if(!fang)p.sendSystemMessage(Component.translatable("sun.agartha.skald_hint"),false);
            if(!heart)p.sendSystemMessage(Component.translatable("sun.agartha.helion_hint"),false);
            if(heart&&fang){
                if(!SunProgress.done(p,SunProgress.LAST_GUARDIAN))
                    p.sendSystemMessage(Component.translatable("sun.agartha.nameless_hint"),false);
                else if(!SunProgress.done(p,SunProgress.PRICE)){
                    if(!p.level().dimension().equals(SunArena.LEVEL)||SunArena.containing(p.blockPosition())!=SunBoss.Kind.NAMELESS)
                        p.sendSystemMessage(Component.translatable("sun.agartha.archive_return"),false);
                    p.sendSystemMessage(Component.translatable("sun.agartha.archive_hint"),false);
                }else p.sendSystemMessage(Component.translatable("sun.agartha.story_complete"),false);
            }
        }
        if(p.level().dimension().equals(SunArena.LEVEL)){
            var kind=SunArena.containing(p.blockPosition());
            String victory=kind==null?null:switch(kind){
                case HELION->SunProgress.HEART;case SKALD->SunProgress.FANG;case NAMELESS->SunProgress.LAST_GUARDIAN;
            };
            // A completed encounter is no longer the next story step. The exit and optional rematches remain available.
            boolean completed=victory!=null&&SunProgress.done(p,victory);
            p.sendSystemMessage(Component.translatable(completed?"sun.agartha.arena_exit_hint":"sun.agartha.arena_hint"),false);
        }
        return 1;
    }
    public static boolean pending(ServerPlayer p){return SunTravel.pending(p);}
    private static void cloneData(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone e){
        var old=e.getOriginal().getPersistentData();var next=e.getEntity().getPersistentData();
        for(String key:new String[]{"sun_rematch_helion","sun_rematch_skald","sun_rematch_nameless",
            "sun_relic_crown","sun_relic_oath","sun_festival_trade"})
            if(old.contains(key))next.putLong(key,old.getLongOr(key,0));
        old.getCompound(SunTravel.ORIGIN).ifPresent(tag->next.put(SunTravel.ORIGIN,tag.copy()));
    }
    private static void playerDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p){SunTravel.cancel(p);SunBoss.clearBar(p);}
    }
    private static void playerLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){SunTravel.cancel(p);SunBoss.clearBar(p);}
    }
    private static void playerChangedDimension(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent e){
        if(!e.getTo().equals(SunArena.LEVEL)&&e.getEntity() instanceof ServerPlayer p)SunBoss.clearBar(p);
    }
    public static int defend(ServerPlayer p){return SunDefense.start(p);}
    public static int festival(ServerPlayer p){return SunEvents.festival(p);}
    public static int enter(ServerPlayer p,SunBoss.Kind k){
        if(!SunProgress.canFight(p,k)){
            p.sendSystemMessage(Component.translatable("sun.agartha.progress_locked"),false);return 0;
        }
        if(k==SunBoss.Kind.SKALD?!skaldAccess(p):!atForgeGate(p)){
            p.sendSystemMessage(Component.translatable(k==SunBoss.Kind.SKALD?"sun.agartha.skald_hint":"sun.agartha.helion_hint"),false);return 0;
        }
        return SunTravel.enter(p,k)?1:0;
    }
    public static int leave(ServerPlayer p){return SunTravel.exit(p)?1:0;}
    private static boolean atForgeGate(ServerPlayer p){
        return p.level().dimension().equals(LowerAgartha.LOWER_LEVEL)&&p.distanceToSqr(LOWER_GATE.getCenter())<=9*9
            &&SunArena.loaded(p.level(),LOWER_GATE)&&p.level().getBlockState(LOWER_GATE).is(Blocks.REINFORCED_DEEPSLATE);
    }
    private static boolean atLakeColumns(ServerPlayer p){
        if(!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)||Math.abs(p.getX()-24)>14||Math.abs(p.getZ()+824)>14
            ||p.getY()<66||p.getY()>90)return false;
        // Physical click remains bound to the exact generated ruin; no geographic fallback for clicks.
        ServerLevel l=p.level();
        for(int x:new int[]{21,27})for(int z:new int[]{-827,-821})for(int y=69;y<=78;y++){
            BlockPos q=new BlockPos(x,y,z);
            if(SunArena.loaded(l,q)&&l.getBlockState(q).is(AgarthaBlocks.SOLAR_COLUMN.get()))return true;
        }
        return false;
    }
    /** A legacy lake may have been fully generated before the ruin existed, or its pillars removed.
     * Command-only geographic fallback: exact lake vicinity, already-loaded chunks, actual safe surface,
     * and actual saved Agartha/frozen-lake biome. No block writes, chunk requests or progression bypass. */
    public static boolean skaldAccess(ServerPlayer p){
        if(!p.isAlive()||p.isRemoved()||p.isSpectator()||!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            ||Math.abs(p.getX()-24)>14||Math.abs(p.getZ()+824)>14||p.getY()<66||p.getY()>140)return false;
        if(atLakeColumns(p))return true;
        ServerLevel l=p.level();
        for(int x:new int[]{21,27})for(int z:new int[]{-827,-821})if(!SunArena.loaded(l,x,z))return false;
        BlockPos at=p.blockPosition();
        var chunk=l.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4);
        if(chunk==null||!SunArena.loadedBox(l,p.getBoundingBox())||!SunArena.solidFloor(l,at)
            ||!l.noCollision(p,p.getBoundingBox())||l.containsAnyLiquid(p.getBoundingBox()))return false;
        int surface=chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,at.getX()&15,at.getZ()&15)+1;
        if(Math.abs(at.getY()-surface)>2)return false;
        var biome=chunk.getNoiseBiome(QuartPos.fromBlock(at.getX()),QuartPos.fromBlock(at.getY()),QuartPos.fromBlock(at.getZ()))
            .unwrapKey().map(k->k.identifier().toString()).orElse("");
        return biome.equals("agartha:agartha")||biome.equals("agartha:frozen_lake");
    }
    private static int challengeRefusal(ServerPlayer p,String reason,Object...args){
        p.sendSystemMessage(Component.translatable("sun.agartha."+reason,args),false);return 0;
    }
    public static int challenge(ServerPlayer p){
        if(!p.isAlive()||p.isSpectator())return 0;
        if(!p.level().dimension().equals(SunArena.LEVEL))return challengeRefusal(p,"challenge_location");
        SunBoss.Kind k=SunArena.containing(p.blockPosition());
        if(k==null)return challengeRefusal(p,"challenge_location");
        BlockPos plate=SunArena.challenge(k);
        if(p.getEyePosition().distanceToSqr(plate.getCenter())>7*7)
            return challengeRefusal(p,"challenge_plate",plate.getX(),plate.getY(),plate.getZ());
        ServerLevel l=p.level();
        // Same gate predicates, same order, same return codes. Explain the first failing predicate.
        if(l.getDifficulty()==Difficulty.PEACEFUL)return challengeRefusal(p,"challenge_peaceful");
        if(!SunProgress.canFight(p,k))return challengeRefusal(p,"progress_locked");
        if(!SunProgress.ready(p,k))return challengeRefusal(p,"challenge_cooldown",SunProgress.rematchWaitSeconds(p,k));
        if(!SunArena.active(l,k))return challengeRefusal(p,"challenge_loading");
        if(!l.getBlockState(plate).is(AgarthaBlocks.RUNIC_TILE.get()))return challengeRefusal(p,"challenge_missing");
        if(!l.getEntitiesOfClass(SunBoss.class,SunArena.bounds(k),m->m.encounterActive()).isEmpty())
            return challengeRefusal(p,"challenge_busy");
        BlockPos at=SunArena.center(k);
        SunBoss m=SunRegistries.type(k).create(l,EntitySpawnReason.EVENT);
        if(m==null||!SunArena.solidFloor(l,at))return challengeRefusal(p,"challenge_space");
        m.snapTo(at,0,0);
        if(!SunArena.safe(l,m))return challengeRefusal(p,"challenge_space");
        m.start(p);
        if(!l.addFreshEntity(m))return challengeRefusal(p,"challenge_space");
        p.sendSystemMessage(Component.translatable("sun.agartha.challenge_start",m.getDisplayName()),false);return 1;
    }
    private static void playerTick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        SunDefense.playerTick(p);
        SunEvents.tickFor(p);
    }
    private static void use(PlayerInteractEvent.RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator()||!p.isAlive())return;
        BlockPos q=e.getPos();ServerLevel l=p.level();
        if(p.getEyePosition().distanceToSqr(q.getCenter())>36||!SunArena.loaded(l,q))return;
        var block=l.getBlockState(q);
        if(block.is(SunRegistries.SOLAR_CLOCK.get())){
            cancel(e);SunEvents.status(p);return;
        }
        if(l.dimension().equals(LowerAgartha.LOWER_LEVEL)&&q.equals(LOWER_GATE)&&block.is(Blocks.REINFORCED_DEEPSLATE)){
            cancel(e);enter(p,SunProgress.done(p,SunProgress.HEART)&&SunProgress.done(p,SunProgress.FANG)&&p.isShiftKeyDown()
                ?SunBoss.Kind.NAMELESS:SunBoss.Kind.HELION);return;
        }
        if(l.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)&&atLakeColumns(p)&&block.is(AgarthaBlocks.SOLAR_COLUMN.get())
            &&Math.abs(q.getX()-24)<=4&&Math.abs(q.getZ()+824)<=4){
            cancel(e);enter(p,SunBoss.Kind.SKALD);return;
        }
        if(!l.dimension().equals(SunArena.LEVEL))return;
        SunBoss.Kind k=SunArena.containing(q);if(k==null)return;
        if(q.equals(SunArena.challenge(k))&&block.is(AgarthaBlocks.RUNIC_TILE.get())){cancel(e);challenge(p);return;}
        if(q.equals(SunArena.exit(k))&&block.is(Blocks.LODESTONE)){cancel(e);leave(p);return;}
        if(k==SunBoss.Kind.NAMELESS&&q.equals(SunArena.lore())&&block.is(Blocks.CHISELED_BOOKSHELF)){
            cancel(e);if(!SunProgress.readPrice(p))p.sendSystemMessage(Component.translatable("sun.agartha.progress_locked"),false);return;
        }
        if(k!=SunBoss.Kind.HELION||!block.is(AgarthaBlocks.RUNIC_TILE.get()))return;
        for(int i=0;i<3;i++)if(q.equals(SunArena.node(k,i))){
            cancel(e);
            for(SunBoss boss:l.getEntitiesOfClass(SunBoss.class,SunArena.bounds(k),m->m.encounterActive()))
                if(boss.align(p,i))return;
            p.sendSystemMessage(Component.translatable("sun.agartha.node_locked"),true);return;
        }
    }
    private static void cancel(PlayerInteractEvent.RightClickBlock e){e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);}
}
