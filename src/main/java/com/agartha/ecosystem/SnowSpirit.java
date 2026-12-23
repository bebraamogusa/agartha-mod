package com.agartha.ecosystem;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A floating, local-only pet. It stops at walls/unloaded chunks; it never catches up by teleporting. */
public final class SnowSpirit extends FaunaMob {
    private UUID owner;
    private boolean waiting;
    private Vec3 rest;
    private double phase;

    public SnowSpirit(EntityType<? extends SnowSpirit> type,Level level) {
        super(type,level);setNoGravity(true);setNoAi(true);
    }
    @Override protected void registerGoals() {}
    @Override public boolean isPushable(){return false;}
    @Override public boolean canBeLeashed(){return false;}
    public UUID getOwnerUuid(){return owner;}
    public boolean isWaiting(){return waiting;}
    private void tell(ServerPlayer p,String key) {
        p.sendSystemMessage(Component.translatable("fauna.agartha.spirit."+key),true);
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(hand!=InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        var item=player.getItemInHand(hand);
        if(!item.is(Items.SNOWBALL) && !item.isEmpty()) return InteractionResult.PASS;
        if(player instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() && distanceToSqr(p)<=36) {
            if(owner==null) {
                if(item.is(Items.SNOWBALL) && item.getCount()>=3) {
                    if(!p.isCreative()) item.shrink(3);
                    owner=p.getUUID();waiting=false;clearHome();rest=position();tell(p,"tamed");
                } else tell(p,"price");
            } else if(!owner.equals(p.getUUID())) tell(p,"owner");
            else if(item.isEmpty()) {
                waiting=!waiting;rest=position();tell(p,waiting?"stay":"follow");
            } else if(getHealth()<getMaxHealth()) {
                if(!p.isCreative()) item.shrink(1);heal(2);
            }
        }
        return InteractionResult.SUCCESS;
    }
    @Override public void tick() {
        setDeltaMovement(Vec3.ZERO);super.tick();
        if(!(level() instanceof ServerLevel level) || !isAlive()) return;
        if(rest==null) rest=position();
        phase=(phase+.065)%(2*Math.PI);
        ServerPlayer p=owner==null?null:level.getServer().getPlayerList().getPlayer(owner);
        if(!waiting && p!=null && p.level()==level && p.isAlive() && !p.isSpectator()
            && distanceToSqr(p)<=24*24) {
            double yaw=Math.toRadians(p.getYRot());
            Vec3 goal=p.position().add(Math.cos(yaw)*1.5,.75+.12*Math.sin(phase),Math.sin(yaw)*1.5);
            if(position().distanceToSqr(goal)>.12) {
                // A blocked pet stops and waits for a clear local line; no force-load or teleport.
                if(LocalFlight.step(level,this,goal,.16,null)) rest=position();
            } else rest=position();
        } else {
            // Fixed rest anchor avoids cumulative drift and follows no unloaded owner.
            Vec3 target=rest.add(.18*Math.cos(phase),.10*Math.sin(2*phase),.18*Math.sin(phase));
            LocalFlight.step(level,this,target,.055,null);
        }
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if(owner!=null) out.store("agartha_owner",UUIDUtil.CODEC,owner);
        out.putBoolean("agartha_waiting",waiting);
        if(rest!=null) out.store("agartha_rest",Vec3.CODEC,rest);
        out.putDouble("agartha_phase",phase);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        owner=in.read("agartha_owner",UUIDUtil.CODEC).orElse(null);
        waiting=in.getBooleanOr("agartha_waiting",false);
        rest=in.read("agartha_rest",Vec3.CODEC).orElse(null);
        if(rest!=null && (!Double.isFinite(rest.x) || !Double.isFinite(rest.y) || !Double.isFinite(rest.z))) rest=null;
        phase=in.getDoubleOr("agartha_phase",0);
        if(!Double.isFinite(phase)) phase=0;
        if(owner!=null) clearHome();
    }
}

