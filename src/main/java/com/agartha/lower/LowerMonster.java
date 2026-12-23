package com.agartha.lower;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Shared persistent dungeon identity, finite home region, and synchronized readable combat cue. */
public abstract class LowerMonster extends Monster {
    private static final EntityDataAccessor<Boolean> SPECIAL=SynchedEntityData.defineId(LowerMonster.class, EntityDataSerializers.BOOLEAN);
    private int encounterSlot=-1;
    private BlockPos encounterHome=BlockPos.ZERO;
    protected LowerMonster(EntityType<? extends LowerMonster> type, Level level) { super(type,level); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        super.defineSynchedData(b); b.define(SPECIAL,false);
    }
    public final boolean specialActive(){return entityData.get(SPECIAL);}
    protected final void special(boolean active){entityData.set(SPECIAL,active);}
    public final int encounterSlot(){return encounterSlot;}
    public final void establishEncounter(int slot, BlockPos home){
        encounterSlot=slot; encounterHome=home.immutable(); setHomeTo(encounterHome,13);setPersistenceRequired();
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1.05,true));
        goalSelector.addGoal(3,new MoveTowardsRestrictionGoal(this,.95));
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.7));
        goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(8,new RandomLookAroundGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true,
            (candidate, level) -> encounterSlot<0 || candidate.distanceToSqr(encounterHome.getCenter())<=19*19));
    }
    @Override public void tick(){
        super.tick();
        if(level() instanceof ServerLevel server){
            if(encounterSlot>=0 && getTarget()!=null &&
                getTarget().distanceToSqr(encounterHome.getCenter())>19*19){
                setTarget(null);getNavigation().stop();
            }
            combatTick(server);
        }
    }
    protected void combatTick(ServerLevel server){}
    @Override public boolean canUsePortal(boolean ignorePassenger){return false;}
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putInt("agartha_encounter_slot",encounterSlot);
        if(encounterSlot>=0)out.store("agartha_encounter_home",BlockPos.CODEC,encounterHome);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        encounterSlot=in.getIntOr("agartha_encounter_slot",-1);
        encounterHome=in.read("agartha_encounter_home",BlockPos.CODEC).orElse(blockPosition());
        if(encounterSlot>=0){setHomeTo(encounterHome,13);setPersistenceRequired();}
    }
}
