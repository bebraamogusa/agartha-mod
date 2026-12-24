package com.agartha.ecosystem;

import com.agartha.registry.DecorBlocks;
import com.agartha.registry.AgarthaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A tiny ambient creature attracted to actual local lights and aurorite, never changes blocks. */
public final class AuroraFirefly extends FaunaMob {
    private BlockPos light;
    private Vec3 rest;
    private double phase;
    public AuroraFirefly(EntityType<? extends AuroraFirefly> type,Level level) {
        super(type,level);setNoGravity(true);setNoAi(true);
    }
    @Override protected void registerGoals() {}
    @Override public boolean isPushable(){return false;}
    @Override public boolean canBeLeashed(){return false;}
    private boolean energy(ServerLevel level,BlockPos p) {
        var chunk=level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4);
        return chunk!=null && energy(chunk.getBlockState(p));
    }
    private static boolean energy(BlockState state) {
        return state.is(AgarthaBlocks.AURORITE.get()) || state.is(AgarthaBlocks.LANTERN.get())
            || state.is(Blocks.OCHRE_FROGLIGHT) || state.is(Blocks.SEA_LANTERN) || state.is(Blocks.LANTERN)
            || state.is(DecorBlocks.SOLAR_LIGHT.get())||state.is(DecorBlocks.GLACIAL_LIGHT.get())||state.is(DecorBlocks.LUNAR_LIGHT.get())
            || state.is(DecorBlocks.SUN_CAGE_LANTERN.get())||state.is(DecorBlocks.AURORA_CAGE_LANTERN.get());
    }
    boolean seedLight(ServerLevel level,BlockPos source) {
        if(!energy(level,source)) return false;
        light=source;rest=Vec3.atCenterOf(source).add(0,1.1,0);setPos(rest.x,rest.y,rest.z);return true;
    }
    private BlockPos findLight(ServerLevel level) {
        BlockPos origin=blockPosition();BlockPos best=null;double nearest=Double.MAX_VALUE;
        int ox=origin.getX(),oy=origin.getY(),oz=origin.getZ(),cx=ox>>4,cz=oz>>4;
        var chunk=level.getChunkSource().getChunkNow(cx,cz);
        if(chunk==null)return null;
        Vec3 here=position();BlockPos.MutableBlockPos probe=new BlockPos.MutableBlockPos();
        // Exactly the previous 405 max candidates and tie order, in the same loaded chunk;
        // reuse the chunk/position instead of repeating a chunk lookup for each candidate.
        for(int dy=-2;dy<=2;dy++) for(int dx=-4;dx<=4;dx++) for(int dz=-4;dz<=4;dz++) {
            int x=ox+dx,z=oz+dz;
            if((x>>4)!=cx || (z>>4)!=cz)continue;
            probe.set(x,oy+dy,z);
            if(!energy(chunk.getBlockState(probe)))continue;
            double d=probe.distToCenterSqr(here);
            if(d<nearest){nearest=d;best=probe.immutable();}
        }
        return best;
    }
    @Override public void tick() {
        setDeltaMovement(Vec3.ZERO);super.tick();
        if(!(level() instanceof ServerLevel level) || !isAlive()) return;
        if(rest==null) rest=position();
        if(light!=null && (!LocalFlight.sameChunk(blockPosition(),light) || !energy(level,light))) light=null;
        if(Math.floorMod(tickCount+getId(),light==null?100:600)==0) {
            BlockPos best=findLight(level);
            if(best!=null) light=best;
            else if(light==null) rest=position();
        }
        Vec3 center=light==null ? rest : Vec3.atCenterOf(light).add(0,1.1,0);
        phase=(phase+.055)%(2*Math.PI);
        Vec3 next=center.add(.75*Math.cos(phase),.22*Math.sin(phase*2),.75*Math.sin(phase));
        if(!LocalFlight.step(level,this,next,.075,blockPosition()))
            LocalFlight.step(level,this,center,.045,blockPosition());
        if(light!=null && Math.floorMod(tickCount+getId(),35)==0)
            level.sendParticles(ParticleTypes.GLOW,getX(),getY()+.14,getZ(),1,.08,.08,.08,0);
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if(light!=null) out.store("agartha_light",BlockPos.CODEC,light);
        if(rest!=null) out.store("agartha_rest",Vec3.CODEC,rest);
        out.putDouble("agartha_phase",phase);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        light=in.read("agartha_light",BlockPos.CODEC).orElse(null);
        rest=in.read("agartha_rest",Vec3.CODEC).orElse(null);
        if(rest!=null && (!Double.isFinite(rest.x) || !Double.isFinite(rest.y) || !Double.isFinite(rest.z))) rest=null;
        phase=in.getDoubleOr("agartha_phase",0);
        if(!Double.isFinite(phase)) phase=0;
    }
}

