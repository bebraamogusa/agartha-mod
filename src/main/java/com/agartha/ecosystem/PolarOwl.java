package com.agartha.ecosystem;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Opt-in, one-item courier between nearby perches. No cross-chunk mail, remote delivery or teleportation. */
public final class PolarOwl extends FaunaMob {
    private static final EntityDataAccessor<Boolean> FLYING=SynchedEntityData.defineId(PolarOwl.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HAS_CARGO=SynchedEntityData.defineId(PolarOwl.class,EntityDataSerializers.BOOLEAN);
    private UUID recipient,sender,pendingSender;
    private String recipientName="";
    private BlockPos perch;
    private ItemStack cargo=ItemStack.EMPTY, pending=ItemStack.EMPTY;
    private long confirmUntil,nextRouteCheck;
    private List<Vec3> route=List.of();
    private int waypoint;

    public PolarOwl(EntityType<? extends PolarOwl> type,Level level) {
        super(type,level); setNoGravity(true); setNoAi(true);
    }
    @Override protected void registerGoals() {}
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data); data.define(FLYING,false); data.define(HAS_CARGO,false);
    }
    public boolean isFlying(){return entityData.get(FLYING);}
    public boolean hasCargo(){return entityData.get(HAS_CARGO);}
    private void tell(ServerPlayer p,String key,Object... values) {
        p.sendSystemMessage(Component.translatable("fauna.agartha.owl."+key,values),true);
    }

    private boolean validPlayer(ServerPlayer p) {
        return p!=null && p.level()==level() && p.isAlive() && !p.isRemoved() && !p.isSpectator();
    }
    private boolean local(ServerPlayer p,BlockPos to) {
        return validPlayer(p) && LocalFlight.sameChunk(p.blockPosition(),to);
    }
    private BlockPos choosePerch(ServerLevel level,ServerPlayer receiver) {
        for(Direction side:new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST}) {
            BlockPos p=receiver.blockPosition().relative(side);
            if(LocalFlight.sameChunk(blockPosition(),p) && AgarthaFauna.safeFloor(level,p)
                && p.distToCenterSqr(position())<=14*14
                && LocalFlight.clear(level,this,Vec3.atBottomCenterOf(p).add(0,.05,0),p)) return p;
        }
        return null;
    }
    private List<Vec3> makeRoute(ServerLevel level) {
        if(perch==null || !LocalFlight.sameChunk(blockPosition(),perch)
            || !AgarthaFauna.safeFloor(level,perch)) return List.of();
        Vec3 from=position(),to=Vec3.atBottomCenterOf(perch).add(0,.05,0);
        if(from.distanceToSqr(to)>14*14) return List.of();
        if(LocalFlight.segmentClear(level,this,from,to,perch)) return List.of(to);
        double y=Math.max(from.y,to.y)+1.2;
        Vec3 a=new Vec3(from.x,y,from.z),b=new Vec3(to.x,y,to.z);
        if(LocalFlight.segmentClear(level,this,from,a,perch) && LocalFlight.segmentClear(level,this,a,b,perch)
            && LocalFlight.segmentClear(level,this,b,to,perch)) return List.of(a,b,to);
        return List.of();
    }
    private void clearPending(){pendingSender=null;pending=ItemStack.EMPTY;confirmUntil=0;}
    private void clearCargo(){cargo=ItemStack.EMPTY;sender=null;route=List.of();waypoint=0;setInvulnerable(false);entityData.set(FLYING,false);entityData.set(HAS_CARGO,false);}

    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(hand!=InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if(!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if(!validPlayer(p) || distanceToSqr(p)>36) return InteractionResult.PASS;
        ServerLevel level=p.level();
        ItemStack held=p.getMainHandItem();
        if(!cargo.isEmpty()) {
            if(!held.isEmpty()) {tell(p,"busy");return InteractionResult.SUCCESS;}
            if(!p.getUUID().equals(recipient) && !p.getUUID().equals(sender)) {
                tell(p,"private");return InteractionResult.SUCCESS;
            }
            int slot=p.getInventory().getFreeSlot();
            if(slot<0) {tell(p,"full");return InteractionResult.SUCCESS;}
            p.getInventory().setItem(slot,cargo.copy());
            p.getInventory().setChanged();
            clearCargo();
            tell(p,"received");
            return InteractionResult.SUCCESS;
        }
        if(held.isEmpty()) {
            if(!p.isShiftKeyDown()) {tell(p,"instructions");return InteractionResult.SUCCESS;}
            BlockPos here=choosePerch(level,p);
            if(here==null) {tell(p,"blocked");return InteractionResult.SUCCESS;}
            perch=here;recipient=p.getUUID();recipientName=p.getScoreboardName();clearPending();
            tell(p,"bound",perch.getX(),perch.getY(),perch.getZ());
            return InteractionResult.SUCCESS;
        }
        ServerPlayer receiver=recipient==null ? null : level.getServer().getPlayerList().getPlayer(recipient);
        if(perch==null || !local(p,perch) || !local(receiver,perch) || !LocalFlight.sameChunk(blockPosition(),perch)) {
            clearPending();tell(p,"local");return InteractionResult.SUCCESS;
        }
        long now=level.getGameTime();
        if(!p.getUUID().equals(pendingSender) || now>confirmUntil || !ItemStack.isSameItemSameComponents(held,pending)) {
            pendingSender=p.getUUID();pending=held.copyWithCount(1);confirmUntil=now+200;
            tell(p,"confirm",pending.getHoverName(),recipientName);
            return InteractionResult.SUCCESS;
        }
        List<Vec3> path=makeRoute(level);
        if(path.isEmpty()){clearPending();tell(p,"blocked");return InteractionResult.SUCCESS;}
        // One-item transfer, even in creative. Copy before shrinking; the single stored cargo is
        // returned only on a server-validated pickup or one death drop, never generated anew.
        cargo=held.copyWithCount(1);held.shrink(1);sender=p.getUUID();
        clearPending();route=path;waypoint=0;setInvulnerable(true);entityData.set(HAS_CARGO,true);
        tell(p,"sent",recipientName);
        if(receiver!=p) tell(receiver,"incoming",p.getScoreboardName());
        return InteractionResult.SUCCESS;
    }

    @Override public void tick() {
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if(!(level() instanceof ServerLevel level) || !isAlive()) return;
        if(cargo.isEmpty() || perch==null || !LocalFlight.sameChunk(blockPosition(),perch)) {
            entityData.set(FLYING,false);return;
        }
        if(route.isEmpty()) {
            if(position().distanceToSqr(Vec3.atBottomCenterOf(perch).add(0,.05,0))<.08) {entityData.set(FLYING,false);return;}
            if(level.getGameTime()<nextRouteCheck) return;
            nextRouteCheck=level.getGameTime()+80;route=makeRoute(level);waypoint=0;
        }
        if(route.isEmpty()){entityData.set(FLYING,false);return;}
        Vec3 to=route.get(waypoint);
        if(!LocalFlight.step(level,this,to,.14,perch)) {
            route=List.of();waypoint=0;entityData.set(FLYING,false);nextRouteCheck=level.getGameTime()+100;return;
        }
        entityData.set(FLYING,true);
        if(position().distanceToSqr(to)<.003) {
            if(++waypoint>=route.size()) {
                route=List.of();waypoint=0;entityData.set(FLYING,false);
            }
        }
    }

    @Override protected void dropEquipment(ServerLevel level) {
        super.dropEquipment(level);
        if(!cargo.isEmpty()) {
            ItemStack item=cargo;
            clearCargo();
            spawnAtLocation(level,item);
        }
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if(recipient!=null) out.store("agartha_recipient",UUIDUtil.CODEC,recipient);
        if(sender!=null) out.store("agartha_sender",UUIDUtil.CODEC,sender);
        if(perch!=null) out.store("agartha_perch",BlockPos.CODEC,perch);
        if(!cargo.isEmpty()) out.store("agartha_cargo",ItemStack.CODEC,cargo);
        out.putString("agartha_recipient_name",recipientName);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        recipient=in.read("agartha_recipient",UUIDUtil.CODEC).orElse(null);
        sender=in.read("agartha_sender",UUIDUtil.CODEC).orElse(null);
        perch=in.read("agartha_perch",BlockPos.CODEC).orElse(null);
        cargo=in.read("agartha_cargo",ItemStack.CODEC).orElse(ItemStack.EMPTY);
        recipientName=in.getStringOr("agartha_recipient_name","");
        clearPending();route=List.of();waypoint=0;setInvulnerable(!cargo.isEmpty());entityData.set(HAS_CARGO,!cargo.isEmpty());
    }
}

