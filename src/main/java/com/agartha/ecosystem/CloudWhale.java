package com.agartha.ecosystem;

import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** One peaceful aerial landmark. No pathfinder, collision, griefing, loot or forced chunk tickets. */
public final class CloudWhale extends FaunaMob {
    private static final double RX=60, RZ=64, STEP=.00155;
    private double centerX,centerY,centerZ,phase;
    private boolean route;

    public CloudWhale(EntityType<? extends CloudWhale> type,Level level) {
        super(type,level);
        setNoGravity(true); noPhysics=true; setNoAi(true); setInvulnerable(true);
    }
    @Override protected void registerGoals() {}
    @Override public boolean isPushable(){return false;}
    @Override public boolean canBeCollidedWith(Entity other){return false;}
    @Override public boolean isAttackable(){return false;}
    @Override public boolean canBeLeashed(){return false;}
    @Override protected boolean canAddPassenger(Entity other){return false;}

    void setCityRoute() {
        centerX=0; centerY=196; centerZ=-20; phase=0; route=true;
        Vec3 p=point(phase);
        setPos(p.x,p.y,p.z);
    }
    private Vec3 point(double angle) {
        return new Vec3(centerX+RX*Math.cos(angle),centerY+3*Math.sin(2*angle),centerZ+RZ*Math.sin(angle));
    }

    @Override public void tick() {
        noPhysics=true; setNoGravity(true); setDeltaMovement(Vec3.ZERO);
        super.tick();
        if(!(level() instanceof ServerLevel server) || !isAlive() ||
            !level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) return;
        // A command-summoned whale at low altitude remains harmless instead of jumping to the sky.
        if(!route) {
            if(getY()<185) return;
            centerX=getX()-RX; centerY=getY(); centerZ=getZ(); phase=0; route=true;
        }
        double next=(phase+STEP)%(2*Math.PI);
        Vec3 target=point(next), delta=target.subtract(position());
        if(delta.lengthSqr()>1) {
            // Recover from a command relocation without a giant teleport on the next tick.
            centerX=getX()-RX*Math.cos(phase); centerY=getY()-3*Math.sin(2*phase);
            centerZ=getZ()-RZ*Math.sin(phase);
            target=point(next); delta=target.subtract(position());
        }
        if(!server.isInWorldBounds(BlockPos.containing(target.x,target.y+5,target.z)) ||
            !server.getWorldBorder().isWithinBounds(getBoundingBox().move(delta)) ||
            !AgarthaFauna.loadedBox(server,getBoundingBox().move(delta))) return;
        phase=next;
        setPos(target.x,target.y,target.z);
        float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));
        setYRot(yaw); setYBodyRot(yaw); setYHeadRot(yaw);
        if(tickCount%460==0)
            server.playSound(null,blockPosition(),SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.NEUTRAL,.8F,.48F);
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("agartha_route",route);
        out.putDouble("agartha_cx",centerX); out.putDouble("agartha_cy",centerY); out.putDouble("agartha_cz",centerZ);
        out.putDouble("agartha_phase",phase);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        route=in.getBooleanOr("agartha_route",false);
        centerX=in.getDoubleOr("agartha_cx",0); centerY=in.getDoubleOr("agartha_cy",196); centerZ=in.getDoubleOr("agartha_cz",-20);
        phase=in.getDoubleOr("agartha_phase",0);
        if(!Double.isFinite(centerX) || !Double.isFinite(centerY) || !Double.isFinite(centerZ) || !Double.isFinite(phase)) route=false;
        setNoGravity(true); noPhysics=true; setNoAi(true); setInvulnerable(true);
    }
}

