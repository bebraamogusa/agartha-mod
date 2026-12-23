package com.agartha.sun;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A real short-lived hostile reflection. No loot, equipment drops, remote ticks or player data storage. */
public final class SunEcho extends Monster {
    private UUID boss,owner;
    private int remaining=0,attackDelay;
    public SunEcho(EntityType<? extends SunEcho> type,Level level){super(type,level);xpReward=0;setPersistenceRequired();}
    @Override protected void registerGoals(){}
    @Override public boolean canUsePortal(boolean ignorePassenger){return false;}
    static void spawn(ServerLevel l,SunBoss parent,ServerPlayer p){
        if(!SunArena.active(l,SunBoss.Kind.NAMELESS))return;
        int existing=l.getEntitiesOfClass(SunEcho.class,SunArena.bounds(SunBoss.Kind.NAMELESS),e->parent.getUUID().equals(e.boss)).size();
        for(int sign:new int[]{-1,1}){
            if(existing>=2)break;
            Vec3 pos=SunArena.clamp(SunBoss.Kind.NAMELESS,p.position().add(sign*4,0,-3),14);
            BlockPos at=BlockPos.containing(pos.x,SunArena.Y,pos.z);
            if(!SunArena.solidFloor(l,at))continue;
            SunEcho e=SunRegistries.SUN_ECHO.get().create(l,EntitySpawnReason.EVENT);
            if(e==null)continue;e.snapTo(at,0,0);
            if(!SunArena.safe(l,e))continue;
            e.boss=parent.getUUID();e.owner=p.getUUID();e.remaining=160;e.setHomeTo(SunArena.center(SunBoss.Kind.NAMELESS),17);
            if(!p.getMainHandItem().isEmpty()){
                e.setItemSlot(EquipmentSlot.MAINHAND,new net.minecraft.world.item.ItemStack(p.getMainHandItem().getItem()));e.setDropChance(EquipmentSlot.MAINHAND,0F);
            }
            if(l.addFreshEntity(e))existing++;
        }
    }
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel l)||!isAlive())return;
        if(boss==null&&owner==null){if(tickCount>600)discard();return;}
        var parent=boss==null?null:l.getEntity(boss);
        ServerPlayer p=owner==null?null:l.getServer().getPlayerList().getPlayer(owner);
        if(--remaining<=0||!(parent instanceof SunBoss b)||!b.encounterActive()||p==null||!p.isAlive()||p.isSpectator()
            ||p.level()!=l||!SunArena.inside(SunBoss.Kind.NAMELESS,position())||!SunArena.inside(SunBoss.Kind.NAMELESS,p.position())){
            discard();return;
        }
        if(tickCount%10==0){
            Vec3 c=b.position(),v=p.position();
            Vec3 mirrored=SunArena.clamp(SunBoss.Kind.NAMELESS,new Vec3(2*c.x-v.x,SunArena.Y,2*c.z-v.z),15);
            // Mirror the owner's route around the guardian; close contact is an actual attack.
            if(distanceToSqr(p)<16)getNavigation().moveTo(p,1.05);
            else getNavigation().moveTo(mirrored.x,mirrored.y,mirrored.z,.9);
        }
        if(attackDelay>0)attackDelay--;
        if(attackDelay==0&&distanceToSqr(p)<=7.3&&hasLineOfSight(p)){
            attackDelay=24;swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            p.hurtServer(l,damageSources().mobAttack(this),4F);
        }
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);out.storeNullable("sun_boss",UUIDUtil.CODEC,boss);
        out.storeNullable("sun_owner",UUIDUtil.CODEC,owner);out.putInt("sun_remaining",remaining);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);boss=in.read("sun_boss",UUIDUtil.CODEC).orElse(null);
        owner=in.read("sun_owner",UUIDUtil.CODEC).orElse(null);remaining=Math.clamp(in.getIntOr("sun_remaining",0),0,160);
    }
}
