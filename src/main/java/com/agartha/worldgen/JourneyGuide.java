package com.agartha.worldgen;

import com.agartha.lower.LowerAgartha;
import com.agartha.lower.ServiceRecords;
import com.agartha.sun.ServiceLine;
import com.agartha.lower.LowerDungeon;
import com.agartha.lower.LowerQuest;
import com.agartha.sun.SunArena;
import com.agartha.sun.SunBoss;
import com.agartha.sun.SunProgress;
import com.agartha.worldgen.JourneyHint.Goal;
import com.agartha.worldgen.JourneyHint.Layer;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Derive at most the next accessible journey objective from the existing server advancements.
 * No NBT, advancement changes, hidden teleports, block writes or chunk requests. */
public final class JourneyGuide {
    private JourneyGuide(){}
    private static final BlockPos CAVE_MOUTH=new BlockPos(-752,94,0),CAVE_GROTTO=new BlockPos(-856,85,0);
    private static final BlockPos EXPEDITION=new BlockPos(808,99,24),DEFENSE=new BlockPos(0,0,264);
    private static final BlockPos LAKE=new BlockPos(24,74,-824);
    private record Sent(WeakReference<ServerPlayer> player,JourneyHint snapshot,int tick){}
    private static final Map<ServerPlayer,Sent> sent=new WeakHashMap<>();

    private static JourneyHint hint(Layer layer,int chapter,Goal goal,BlockPos target){
        return new JourneyHint(layer,chapter,goal,target,false);
    }
    // A snowfield, not a buried panel. Do not fetch a chunk just to draw the HUD.
    private static BlockPos defenseSurface(ServerPlayer p){
        var chunk=p.level().getChunkSource().getChunkNow(DEFENSE.getX()>>4,DEFENSE.getZ()>>4);
        int y=chunk==null?p.getBlockY():1+chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,DEFENSE.getX()&15,DEFENSE.getZ()&15);
        return new BlockPos(DEFENSE.getX(),y,DEFENSE.getZ());
    }
    private static JourneyHint leaveCore(ServerPlayer p,int chapter){
        var k=SunArena.containing(p.blockPosition());
        return hint(Layer.CORE,chapter,Goal.ARENA_EXIT,k==null?null:SunArena.exit(k));
    }
    private static JourneyHint toUpper(ServerPlayer p,Layer layer,int chapter){
        return layer==Layer.LOWER?hint(layer,chapter,Goal.LIFT_UP,LowerDungeon.EXIT_PANEL):layer==Layer.CORE?leaveCore(p,chapter):JourneyHint.none(layer);
    }
    private static JourneyHint toLower(ServerPlayer p,Layer layer,int chapter){
        return layer==Layer.UPPER?hint(layer,chapter,Goal.LIFT_DOWN,LowerAgartha.UPPER_PANEL):layer==Layer.CORE?leaveCore(p,chapter):JourneyHint.none(layer);
    }
    private static String victory(SunBoss.Kind kind){
        return switch(kind){case HELION->SunProgress.HEART;case SKALD->SunProgress.FANG;case NAMELESS->SunProgress.LAST_GUARDIAN;};
    }
    private static JourneyHint insideCore(ServerPlayer p,int chapter){
        var k=SunArena.containing(p.blockPosition());
        if(k==null||!SunProgress.canFight(p,k))return leaveCore(p,chapter);
        if(SunProgress.done(p,victory(k))){
            if(k==SunBoss.Kind.NAMELESS&&!SunProgress.done(p,SunProgress.PRICE))
                return hint(Layer.CORE,13,Goal.PRICE,SunArena.lore());
            return leaveCore(p,chapter);
        }
        // Never pull an entity query through an unloaded arena. An active encounter has its own boss bar.
        if(SunArena.loadedBox(p.level(),SunArena.bounds(k))
                && !p.level().getEntitiesOfClass(SunBoss.class,SunArena.bounds(k),m->m.encounterActive()).isEmpty())
            return hint(Layer.CORE,chapter,Goal.ARENA_FIGHT,null);
        return hint(Layer.CORE,chapter,Goal.ARENA_CHALLENGE,SunArena.challenge(k));
    }
    public static JourneyHint compute(ServerPlayer p){
        Layer layer=Layer.of(p.level().dimension());
        if(layer==Layer.NONE||!p.isAlive()||p.isRemoved()||p.isSpectator())return JourneyHint.none(layer);
        if(!LowerQuest.oldComplete(p)){
            // Original I–V journal remains authoritative. Never reveal later content before its gates.
            return layer==Layer.UPPER?JourneyHint.none(layer):toUpper(p,layer,0);
        }
        int chapter=6;
        while(chapter<=10&&LowerQuest.complete(p,chapter))chapter++;
        if(chapter==6){
            if(layer!=Layer.UPPER)return toUpper(p,layer,chapter);
            if(Math.abs(p.getX()+808)>112||Math.abs(p.getZ())>60)
                return ServiceRecords.knows(p,"heard")?hint(layer,chapter,Goal.CAVE_CHAMBER,ServiceRecords.ARRIVAL):hint(layer,chapter,Goal.CAVE_ROAD,ServiceRecords.GATE);
            boolean west=p.getX()<-760&&Math.abs(p.getZ())<42;
            return hint(layer,chapter,west?Goal.CAVE_CHAMBER:Goal.CAVE_ROAD,west?CAVE_GROTTO:CAVE_MOUTH);
        }
        if(chapter==7)return layer==Layer.UPPER?hint(layer,chapter,Goal.EXPEDITION,Math.abs(p.getX()-808)<100&&Math.abs(p.getZ()-24)<80?EXPEDITION:ServiceRecords.RIM):toUpper(p,layer,chapter);
        if(chapter==8){
            if(layer==Layer.LOWER)return hint(layer,chapter,Goal.LIFT_ARRIVAL,null);
            return toLower(p,layer,chapter);
        }
        if(chapter==9){
            if(layer!=Layer.LOWER)return toLower(p,layer,chapter);
            // Stable journal order prevents noisy objective switching while the visitor turns or moves.
            if(!LowerQuest.criterion(p,9,"ruins"))return hint(layer,chapter,Goal.RUINS,LowerDungeon.RECORD_RUINS);
            if(!ServiceRecords.knows(p,"collar")&&!LowerQuest.hasMaterials(p))return hint(layer,chapter,Goal.FORGE,LowerDungeon.CACHE_POSITIONS[0]);
            if(!LowerQuest.criterion(p,9,"crypt"))return hint(layer,chapter,Goal.CRYPT,LowerDungeon.RECORD_CRYPT);
            if(!ServiceRecords.knows(p,"lens")&&!LowerQuest.hasMaterials(p))return hint(layer,chapter,Goal.FORGE,LowerDungeon.CACHE_POSITIONS[1]);
            if(!LowerQuest.criterion(p,9,"archive"))return hint(layer,chapter,Goal.ARCHIVE,LowerDungeon.RECORD_ARCHIVE);
            return hint(layer,chapter,Goal.RESTORE,LowerDungeon.RESTORE_PANEL);
        }
        if(chapter==10){
            if(layer!=Layer.LOWER)return toLower(p,layer,chapter);
            if(!LowerQuest.hasMaterials(p)){
                if(!ServiceRecords.knows(p,"collar"))return hint(layer,chapter,Goal.FORGE,LowerDungeon.CACHE_POSITIONS[0]);
                if(!ServiceRecords.knows(p,"lens"))return hint(layer,chapter,Goal.FORGE,LowerDungeon.CACHE_POSITIONS[1]);
                if(ServiceRecords.dial(p,"collar")!=2)return hint(layer,chapter,Goal.FORGE,LowerDungeon.FORGE.west());
                if(ServiceRecords.dial(p,"lens")!=3)return hint(layer,chapter,Goal.FORGE,LowerDungeon.FORGE.east());
            }
            return hint(layer,chapter,Goal.FORGE,LowerDungeon.FORGE);
        }
        if(!LowerQuest.allComplete(p))return JourneyHint.none(layer);
        if(!SunProgress.done(p,SunProgress.ECLIPSE))
            return layer==Layer.UPPER?hint(layer,11,Goal.DEFENSE,ServiceLine.fightingDefense(p)?null:ServiceLine.pendingDefense(p)?defenseSurface(p):ServiceRecords.RIM.above()):toUpper(p,layer,11);
        boolean heart=SunProgress.done(p,SunProgress.HEART),fang=SunProgress.done(p,SunProgress.FANG);
        if(!heart||!fang){
            if(layer==Layer.CORE)return insideCore(p,12);
            // Both are unlocked; guide to the accessible current layer instead of imposing a new ordering.
            if(!heart&&layer==Layer.LOWER&&SunProgress.canFight(p,SunBoss.Kind.HELION))
                return hint(layer,12,Goal.CORE_GATE,LowerDungeon.CORE_PANEL);
            if(!fang&&layer==Layer.UPPER&&SunProgress.canFight(p,SunBoss.Kind.SKALD))
                return hint(layer,12,Goal.LAKE_GATE,p.blockPosition().distSqr(LAKE)<128*128?LAKE:ServiceRecords.RIM.above());
            return !heart?toLower(p,layer,12):toUpper(p,layer,12);
        }
        if(!SunProgress.done(p,SunProgress.LAST_GUARDIAN)){
            if(layer==Layer.CORE)return insideCore(p,13);
            if(!SunProgress.canFight(p,SunBoss.Kind.NAMELESS))return JourneyHint.none(layer);
            return layer==Layer.LOWER?hint(layer,13,Goal.FINAL_GATE,LowerDungeon.CORE_PANEL):toLower(p,layer,13);
        }
        if(!SunProgress.done(p,SunProgress.PRICE)){
            if(layer==Layer.CORE)return insideCore(p,13);
            return layer==Layer.LOWER?hint(layer,13,Goal.FINAL_GATE,LowerDungeon.CORE_PANEL):toLower(p,layer,13);
        }
        return hint(layer,13,Goal.COMPLETE,null);
    }

    public static void send(ServerPlayer p,boolean open){
        if(!p.connection.isAcceptingMessages()||!p.connection.hasClientLoaded()||!p.connection.hasChannel(JourneyHint.TYPE))return;
        JourneyHint snapshot=compute(p);
        Sent prev=sent.get(p);
        if(!open&&prev!=null&&prev.player().get()==p&&snapshot.equals(prev.snapshot())
            &&p.tickCount>=prev.tick()&&p.tickCount-prev.tick()<100)return;
        PacketDistributor.sendToPlayer(p,snapshot.opened(open));
        sent.remove(p);sent.put(p,new Sent(new WeakReference<>(p),snapshot,p.tickCount));
    }
    public static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        if(Layer.of(p.level().dimension())==Layer.NONE){sent.remove(p);return;}
        if(p.tickCount%20==0)send(p,false);
    }
}
