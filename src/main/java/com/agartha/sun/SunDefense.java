package com.agartha.sun;

import com.agartha.lower.LowerMobs;
import com.agartha.teleport.AgarthaTeleport;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Chapter XI: three awakened automatons outside the protected city, each tied to one saved challenge. */
public final class SunDefense {
    private static final String RUN="sun_defense_run",END="sun_defense_deadline",OWNER="sun_defense_owner",COUNT="sun_defense_kills";
    private static final String NATURAL="sun_defense_natural",SLOT="sun_defense_slot";
    private static final int GATE_Z=264;
    private static final AABB ZONE=new AABB(-30,60,242,31,190,294);
    private SunDefense(){}
    public static boolean nearGate(ServerPlayer p){
        return p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)&&ZONE.contains(p.position())&&Math.abs(p.getX())<=22&&Math.abs(p.getZ()-GATE_Z)<=16;
    }
    private static boolean inZone(ServerPlayer p){return p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)&&ZONE.contains(p.position());}
    static void playerTick(ServerPlayer p){
        if(p.tickCount%10!=0||p.getPersistentData().getStringOr(RUN,"").isEmpty())return;
        if(!p.isAlive()||!inZone(p)||p.getPersistentData().getLongOr(END,0)<=p.level().getServer().overworld().getGameTime()){
            p.getPersistentData().remove(RUN);p.getPersistentData().remove(END);p.getPersistentData().remove("sun_defense_mask");
        }
    }
    static boolean active(ServerPlayer p){
        return inZone(p)&&p.getPersistentData().getLongOr(END,0)>p.level().getServer().overworld().getGameTime()
            &&!p.getPersistentData().getStringOr(RUN,"").isEmpty()&&!SunProgress.done(p,SunProgress.ECLIPSE);
    }
    public static int start(ServerPlayer p){
        ServerLevel l=p.level();
        if(!p.isAlive()||p.isSpectator()||!nearGate(p)||l.getDifficulty()==Difficulty.PEACEFUL
            ||!SunProgress.lowerComplete(p)||SunProgress.done(p,SunProgress.ECLIPSE)||active(p)){
            p.sendSystemMessage(Component.translatable("sun.agartha.defense_gate"),false);return 0;
        }
        if(!SunArena.loadedBox(l,ZONE)||!l.getEntitiesOfClass(Mob.class,ZONE,SunDefense::tagged).isEmpty()){
            p.sendSystemMessage(Component.translatable("sun.agartha.defense_busy"),false);return 0;
        }
        String id=UUID.randomUUID().toString();
        long deadline=l.getServer().overworld().getGameTime()+1800;
        ArrayList<Mob> made=new ArrayList<>();
        int[][] sites={{-7,262},{7,262},{0,275}};
        for(int i=0;i<sites.length;i++){
            Mob m=create(l,p,sites[i][0],sites[i][1],id,deadline,false,i);
            if(m==null){p.sendSystemMessage(Component.translatable("sun.agartha.defense_space"),false);return 0;}
            made.add(m);
        }
        ArrayList<Mob> added=new ArrayList<>();
        for(Mob m:made)if(l.addFreshEntity(m))added.add(m);else{
            for(Mob a:added)a.discard();
            p.sendSystemMessage(Component.translatable("sun.agartha.defense_space"),false);return 0;
        }
        p.getPersistentData().putString(RUN,id);p.getPersistentData().putLong(END,deadline);
        p.getPersistentData().putInt(COUNT,0);p.getPersistentData().putInt("sun_defense_mask",0);
        p.sendSystemMessage(Component.translatable("sun.agartha.defense_start"),false);return 1;
    }
    static boolean natural(ServerPlayer p,int x,int z,long deadline){
        ServerLevel l=p.level();
        if(!nearGate(p)||l.getDifficulty()==Difficulty.PEACEFUL||!l.getEntitiesOfClass(Mob.class,ZONE,SunDefense::tagged).isEmpty())return false;
        Mob m=create(l,p,x,z,"natural",deadline,true,0);
        return m!=null&&l.addFreshEntity(m);
    }
    private static Mob create(ServerLevel l,ServerPlayer p,int sx,int sz,String run,long deadline,boolean natural,int slot){
        var m=LowerMobs.FORGOTTEN_AUTOMATON.get().create(l,EntitySpawnReason.EVENT);
        if(m==null)return null;
        for(int r=0;r<=3;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
            int x=sx+dx,z=sz+dz;
            if(!SunArena.loaded(l,x,z))continue;
            int top=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            for(int y:new int[]{top,top-1,top-2,top+1}){
                BlockPos at=new BlockPos(x,y,z);
                if(y==top+1&&!l.getBlockState(at.below()).is(Blocks.SNOW))continue;
                if(!SunArena.solidFloor(l,at))continue;
                m.snapTo(at,0,0);
                if(!SunArena.safe(l,m))continue;
                var tag=m.getPersistentData();tag.putString(RUN,run);tag.putLong(END,deadline);
                tag.putString(OWNER,p.getUUID().toString());tag.putBoolean(NATURAL,natural);tag.putInt(SLOT,slot);
                m.setHomeTo(at,17);m.setPersistenceRequired();m.awaken();m.setTarget(p);return m;
            }
        }
        return null;
    }
    private static boolean tagged(Entity e){return e.getType()==LowerMobs.FORGOTTEN_AUTOMATON.get()
        &&!e.getPersistentData().getStringOr(RUN,"").isEmpty();}
    static void tickMob(EntityTickEvent.Post e){
        if(!(e.getEntity() instanceof Mob m)||!(m.level() instanceof ServerLevel l)||!tagged(m))return;
        if(!m.isAlive()||m.tickCount%10!=0)return;
        var tag=m.getPersistentData();
        ServerPlayer p=null;
        try{p=l.getServer().getPlayerList().getPlayer(UUID.fromString(tag.getStringOr(OWNER,"")));}catch(IllegalArgumentException ignored){}
        if(!l.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)||tag.getLongOr(END,0)<=l.getServer().overworld().getGameTime()
            ||p==null||p.level()!=l||!p.isAlive()||!inZone(p)||!ZONE.contains(m.position())
            ||!tag.getBooleanOr(NATURAL,false)&&!tag.getStringOr(RUN,"").equals(p.getPersistentData().getStringOr(RUN,""))){
            m.discard();return;
        }
        if(m.getTarget()!=p)m.setTarget(p);
    }
    static void target(LivingChangeTargetEvent e){
        if(!tagged(e.getEntity())||e.getNewAboutToBeSetTarget()==null)return;
        if(!e.getEntity().getPersistentData().getStringOr(OWNER,"").equals(e.getNewAboutToBeSetTarget().getUUID().toString()))
            e.setNewAboutToBeSetTarget(null);
    }
    static void death(LivingDeathEvent e){
        if(!tagged(e.getEntity())||!(e.getEntity().level() instanceof ServerLevel l))return;
        var t=e.getEntity().getPersistentData();
        if(t.getBooleanOr(NATURAL,false))return;
        ServerPlayer owner=null;
        try{owner=l.getServer().getPlayerList().getPlayer(UUID.fromString(t.getStringOr(OWNER,"")));}catch(IllegalArgumentException ignored){}
        if(owner==null||!active(owner)||!t.getStringOr(RUN,"").equals(owner.getPersistentData().getStringOr(RUN,"")))return;
        if(!(e.getSource().getEntity() instanceof ServerPlayer p)||!owner.getUUID().equals(p.getUUID())||!inZone(p)){
            owner.getPersistentData().remove(RUN);owner.getPersistentData().remove(END);owner.getPersistentData().remove("sun_defense_mask");
            owner.sendSystemMessage(Component.translatable("sun.agartha.defense_aborted"),false);return;
        }
        int slot=t.getIntOr(SLOT,-1);
        if(slot<0||slot>=3)return;
        int mask=p.getPersistentData().getIntOr("sun_defense_mask",0)&7;
        if((mask&(1<<slot))!=0)return;
        mask|=1<<slot;
        p.getPersistentData().putInt("sun_defense_mask",mask);int n=Integer.bitCount(mask);p.getPersistentData().putInt(COUNT,n);
        p.sendSystemMessage(Component.translatable("sun.agartha.defense_count",n),true);
        if(mask==7){SunProgress.eclipseDefended(p);p.getPersistentData().remove(RUN);p.getPersistentData().remove(END);}
    }
    static void drops(LivingDropsEvent e){
        if(tagged(e.getEntity())||e.getEntity() instanceof SunEcho)e.getDrops().clear();
    }
}
