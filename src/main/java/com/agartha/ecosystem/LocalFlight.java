package com.agartha.ecosystem;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bounded, block-colliding flight. It never acquires chunk tickets or teleports. */
final class LocalFlight {
    private LocalFlight() {}
    static boolean sameChunk(BlockPos a,BlockPos b) {
        return Math.floorDiv(a.getX(),16)==Math.floorDiv(b.getX(),16)
            && Math.floorDiv(a.getZ(),16)==Math.floorDiv(b.getZ(),16);
    }
    static boolean entirelyInChunk(AABB box,BlockPos anchor) {
        int x=Math.floorDiv(anchor.getX(),16)*16,z=Math.floorDiv(anchor.getZ(),16)*16;
        return box.minX>=x+.01 && box.maxX<=x+15.99 && box.minZ>=z+.01 && box.maxZ<=z+15.99;
    }
    static boolean clear(ServerLevel level,FaunaMob mob,Vec3 target,BlockPos restrictChunk) {
        if(!Double.isFinite(target.x) || !Double.isFinite(target.y) || !Double.isFinite(target.z)) return false;
        AABB box=mob.getBoundingBox().move(target.subtract(mob.position()));
        BlockPos at=BlockPos.containing(target.x,target.y,target.z);
        return (restrictChunk==null || entirelyInChunk(box,restrictChunk))
            && level.isInWorldBounds(at) && level.isInWorldBounds(BlockPos.containing(target.x,box.maxY,target.z))
            && AgarthaFauna.loadedBox(level,box) && level.isPositionEntityTicking(at)
            && level.getWorldBorder().isWithinBounds(box) && level.noCollision(mob,box)
            && !level.containsAnyLiquid(box);
    }
    /** Preflight no more than 49 points; all must be in the same live chunk. */
    static boolean segmentClear(ServerLevel level,FaunaMob mob,Vec3 from,Vec3 to,BlockPos chunk) {
        double d=from.distanceTo(to);
        if(d>16) return false;
        int n=Math.max(1,(int)Math.ceil(d/.35));
        for(int i=1;i<=n;i++) {
            double t=(double)i/n;
            Vec3 p=from.add(to.subtract(from).scale(t));
            if(!clear(level,mob,p,chunk)) return false;
        }
        return true;
    }
    static boolean step(ServerLevel level,FaunaMob mob,Vec3 target,double speed,BlockPos chunk) {
        Vec3 delta=target.subtract(mob.position());
        if(delta.lengthSqr()<.0001) return true;
        if(delta.lengthSqr()>speed*speed) delta=delta.normalize().scale(speed);
        Vec3 next=mob.position().add(delta);
        if(!clear(level,mob,next,chunk)) return false;
        if(delta.x*delta.x+delta.z*delta.z>.000001) {
            float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));
            mob.setYRot(yaw); mob.setYBodyRot(yaw); mob.setYHeadRot(yaw);
        }
        mob.move(MoverType.SELF,delta);
        return true;
    }
}

