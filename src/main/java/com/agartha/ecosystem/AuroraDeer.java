package com.agartha.ecosystem;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A land mount; three berries earn trust, and only its owner can ride it. */
public final class AuroraDeer extends FaunaMob {
    private static final EntityDataAccessor<Boolean> TAMED=SynchedEntityData.defineId(AuroraDeer.class,EntityDataSerializers.BOOLEAN);
    private UUID owner;
    private static final double SEAT=1.42;

    public AuroraDeer(EntityType<? extends AuroraDeer> type,Level level) { super(type,level); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data); data.define(TAMED,false);
    }
    public boolean isTamed(){return entityData.get(TAMED);}
    public UUID getOwnerUuid(){return owner;}

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new PanicGoal(this,1.2));
        goalSelector.addGoal(2,new MoveTowardsRestrictionGoal(this,.84));
        goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,7));
        goalSelector.addGoal(4,new WaterAvoidingRandomStrollGoal(this,.72));
        goalSelector.addGoal(5,new RandomLookAroundGoal(this));
    }

    private boolean owns(Player p){return p.getUUID().equals(owner);}
    private void tell(ServerPlayer p,String key){p.sendSystemMessage(Component.translatable("fauna.agartha.deer."+key),true);}
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(hand!=InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        var held=player.getItemInHand(hand);
        if(!held.is(Items.SWEET_BERRIES) && (!held.isEmpty() || player.isShiftKeyDown())) return InteractionResult.PASS;
        if(player instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() && distanceToSqr(p)<=36) {
            if(held.is(Items.SWEET_BERRIES)) {
                if(owner==null) {
                    if(held.getCount()<3) tell(p,"price");
                    else {
                        if(!p.isCreative()) held.shrink(3);
                        owner=p.getUUID(); entityData.set(TAMED,true);
                        clearHome(); getNavigation().stop(); tell(p,"tamed");
                    }
                } else if(!owns(p)) tell(p,"owner");
                else if(getHealth()<getMaxHealth()) { if(!p.isCreative()) held.shrink(1); heal(3); }
            } else if(owner==null) tell(p,"price");
            else if(!owns(p)) tell(p,"owner");
            else if(!isVehicle() && !p.isPassenger() && onGround()) {
                if(!mountClear(p,position()) || !p.startRiding(this)) tell(p,"blocked");
                else getNavigation().stop();
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected boolean canAddPassenger(Entity passenger) {
        return super.canAddPassenger(passenger) && passenger instanceof Player p &&
            (level().isClientSide() ? isTamed() : owns(p));
    }
    @Override public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }
    private boolean mountClear(Player p,Vec3 base) {
        // Conservative standing headroom for the rider in small corridors.
        Vec3 rider=base.add(0,SEAT,0);
        var bounds=p.getLocalBoundsForPose(Pose.STANDING).move(rider);
        if(level() instanceof ServerLevel server && !AgarthaFauna.loadedBox(server,bounds)) return false;
        return DismountHelper.canDismountTo(level(),p,bounds);
    }
    @Override protected void tickRidden(Player controller,Vec3 input) {
        super.tickRidden(controller,input);
        getNavigation().stop();
        setRot(controller.getYRot(),controller.getXRot()*.4F);
        yRotO=yBodyRot=yHeadRot=getYRot();
    }
    @Override protected Vec3 getRiddenInput(Player controller,Vec3 selfInput) {
        float forward=controller.zza;
        if(forward<0) forward*=.35F;
        float sideways=controller.xxa*.5F;
        double angle=Math.toRadians(controller.getYRot());
        Vec3 step=new Vec3(Math.cos(angle)*sideways-Math.sin(angle)*forward,0,
            Math.sin(angle)*sideways+Math.cos(angle)*forward).scale(.65);
        Vec3 base=position().add(step);
        if(level() instanceof ServerLevel server && !AgarthaFauna.loadedBox(server,getBoundingBox().move(step))) return Vec3.ZERO;
        if(!mountClear(controller,base)) return Vec3.ZERO;
        return new Vec3(sideways,0,forward);
    }
    @Override protected float getRiddenSpeed(Player controller) {
        return (float)getAttributeValue(Attributes.MOVEMENT_SPEED);
    }
    @Override public void tick() {
        super.tick();
        if(level() instanceof ServerLevel && getFirstPassenger() instanceof ServerPlayer p) {
            if(!owns(p) || !p.isAlive() || !mountClear(p,position())) p.stopRiding();
        }
    }

    @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if(!(level() instanceof ServerLevel server)) return super.getDismountLocationForPassenger(passenger);
        BlockPos origin=blockPosition();
        // Favor real solid adjacent ground, never load a distant chunk for a dismount.
        for(int r=1;r<=2;r++) for(int dy=0;dy<=2;dy++) for(int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++) {
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r) continue;
            BlockPos p=origin.offset(dx,dy==0?0:dy==1?-1:1,dz);
            if(!AgarthaFauna.safeFloor(server,p)) continue;
            Vec3 location=Vec3.atBottomCenterOf(p);
            for(Pose pose:passenger.getDismountPoses()) {
                var bounds=passenger.getLocalBoundsForPose(pose).move(location);
                if(AgarthaFauna.loadedBox(server,bounds) && DismountHelper.canDismountTo(server,passenger,bounds)
                    && !server.containsAnyLiquid(bounds)) { passenger.setPose(pose); return location; }
            }
        }
        // Vanilla equine fallback: the mount's own position, not a teleport into unseen space.
        return position();
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if(owner!=null) out.store("agartha_owner",UUIDUtil.CODEC,owner);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        owner=in.read("agartha_owner",UUIDUtil.CODEC).orElse(null);
        entityData.set(TAMED,owner!=null);
        if(owner!=null) clearHome();
    }
}

