package com.agartha.sun;

import com.agartha.lower.LowerQuest;
import com.agartha.lower.ServiceRecords;
import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.Archive;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** The terrace's existing surface aerial links the city to the gate and lake. No new chunks or player structures rewritten. */
public final class ServiceLine {
    private record Call(java.lang.ref.WeakReference<ServerPlayer> caller,long until){}
    private static final WeakHashMap<ServerPlayer,Call> calls=new WeakHashMap<>();
    private ServiceLine(){}
    public static boolean pendingDefense(ServerPlayer p){
        var call=calls.get(p);
        return call!=null&&call.caller.get()==p&&p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)&&call.until>p.level().getGameTime();
    }
    public static boolean fightingDefense(ServerPlayer p){return SunDefense.active(p);}
    public static boolean signal(ServerPlayer p,BlockPos pos){
        if(!pos.equals(ServiceRecords.RIM.above())||!p.isAlive()||p.isSpectator()||p.isRemoved()
            ||!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)||p.getEyePosition().distanceToSqr(pos.getCenter())>36
            ||!p.level().hasChunkAt(pos)||!Archive.isScreen(p.level(),ServiceRecords.RIM)||!LowerQuest.allComplete(p))return false;
        if(!SunProgress.done(p,SunProgress.ECLIPSE)){
            if(!SunDefense.active(p)){
                calls.remove(p);calls.put(p,new Call(new java.lang.ref.WeakReference<>(p),p.level().getGameTime()+6000));ServiceRecords.say(p,"muster");
            }
            return true;
        }
        if(!SunProgress.canFight(p,SunBoss.Kind.SKALD))return false;
        if(!SunTravel.enter(p,SunBoss.Kind.SKALD))ServiceRecords.say(p,"transit_busy");
        return true;
    }
    public static void tick(ServerPlayer p){
        if(!calls.containsKey(p))return;
        if(!pendingDefense(p)||!p.isAlive()||p.isRemoved()||p.isSpectator()||SunProgress.done(p,SunProgress.ECLIPSE)){
            calls.remove(p);return;
        }
        if(!SunDefense.nearGate(p))return;
        calls.remove(p);
        if(SunDefense.start(p)==0)ServiceRecords.say(p,"retry");
    }
}
