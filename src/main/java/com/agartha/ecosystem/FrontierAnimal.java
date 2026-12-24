package com.agartha.ecosystem;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

/** The additional frontier population has durable home anchors and local, non-destructive movement. */
public abstract class FrontierAnimal extends FaunaMob {
    private static final double TAU=2*Math.PI;
    private BlockPos origin;
    private double phase;
    private boolean phaseReady;
    private int dryTicks;
    private BlockPos displacedFishHome;

    FrontierAnimal(EntityType<? extends FrontierAnimal> type, Level level) {
        super(type,level);
    }

    public static final class CrystalMoth extends FrontierAnimal {
        CrystalMoth(EntityType<CrystalMoth> type,Level l){super(type,l);}
    }
    public static final class Glassfin extends FrontierAnimal {
        Glassfin(EntityType<Glassfin> type,Level l){super(type,l);}
        @Override public boolean canBreatheUnderwater(){return true;}
        @Override public boolean isPushedByFluid(FluidType type){return false;}
    }
    public static final class WinterHare extends FrontierAnimal {
        WinterHare(EntityType<WinterHare> type,Level l){super(type,l);}
        @Override protected void registerGoals(){
            goalSelector.addGoal(0,new FloatGoal(this));
            goalSelector.addGoal(1,new AvoidEntityGoal<>(this,net.minecraft.world.entity.player.Player.class,5,1.1,1.4));
            goalSelector.addGoal(2,new MoveTowardsRestrictionGoal(this,.95));
            goalSelector.addGoal(3,new WaterAvoidingRandomStrollGoal(this,.85));
            goalSelector.addGoal(4,new RandomLookAroundGoal(this));
        }
    }
    public static final class CloudRay extends FrontierAnimal {
        CloudRay(EntityType<CloudRay> type,Level l){super(type,l);}
    }

    /** Called before a natural occupant is added, so even an immediate save records its real home. */
    private void initializeRoost(BlockPos at){
        if(origin==null){origin=at.immutable();setHomeTo(origin,8);}
        if(!phaseReady){
            phase=Math.floorMod(getUUID().getLeastSignificantBits(),100000L)*(TAU/100000.0);
            phaseReady=true;
        }
    }
    final void establishRoost(BlockPos at){
        initializeRoost(at);
        if(!(this instanceof WinterHare)&&level() instanceof ServerLevel l)
            setNoGravity(!(this instanceof Glassfin)||fullyInHabitatWater(l));
    }
    // Generation already preflighted the destination using its own ProtoChunk;
    // do not inspect ServerLevel chunks from the worldgen thread.
    final void establishGeneratedRoost(BlockPos at){
        initializeRoost(at);
        if(!(this instanceof WinterHare))setNoGravity(true);
    }
    public final BlockPos roost(){return origin;}
    public final double habitatPhase(){return phase;}
    public final boolean fullyInHabitatWater(ServerLevel level){
        if(!(this instanceof Glassfin))return false;
        BlockPos here=blockPosition(),home=origin!=null&&LocalFlight.sameChunk(origin,here)?origin:here;
        return waterVolume(level,getBoundingBox(),home);
    }

    /** All touched cells must actually contain enough water for the entire body, in a ticking local chunk. */
    private static boolean waterVolume(ServerLevel l,AABB b,BlockPos home){
        if(!LocalFlight.entirelyInChunk(b,home)||!AgarthaFauna.loadedBox(l,b)
            ||!l.isPositionEntityTicking(BlockPos.containing(b.getCenter()))||!l.getWorldBorder().isWithinBounds(b))return false;
        int x0=Mth.floor(b.minX+1e-6),x1=Mth.floor(b.maxX-1e-6);
        int y0=Mth.floor(b.minY+1e-6),y1=Mth.floor(b.maxY-1e-6);
        int z0=Mth.floor(b.minZ+1e-6),z1=Mth.floor(b.maxZ-1e-6);
        BlockPos.MutableBlockPos q=new BlockPos.MutableBlockPos();
        for(int x=x0;x<=x1;x++)for(int y=y0;y<=y1;y++)for(int z=z0;z<=z1;z++){
            q.set(x,y,z);
            if(!l.isInWorldBounds(q))return false;
            var fluid=l.getFluidState(q);
            if(!fluid.is(FluidTags.WATER)||Math.min(b.maxY,y+1.0)>y+fluid.getHeight(l,q)+1e-6)return false;
        }
        return true;
    }

    private BlockPos swimHome(){
        BlockPos here=blockPosition();
        if(LocalFlight.sameChunk(origin,here)){displacedFishHome=null;return origin;}
        // A physically relocated fish can still swim in new water without losing its durable original home.
        if(displacedFishHome==null||!LocalFlight.sameChunk(displacedFishHome,here))displacedFishHome=here.immutable();
        return displacedFishHome;
    }

    private boolean swimStep(ServerLevel l,Vec3 target,BlockPos home){
        Vec3 delta=target.subtract(position());
        if(delta.lengthSqr()>0.055*0.055)delta=delta.normalize().scale(.055);
        if(delta.lengthSqr()<1e-6)return true;
        AABB box=getBoundingBox().move(delta);
        if(!waterVolume(l,box,home)||!l.noCollision(this,box))return false;
        setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
        setYBodyRot(getYRot());setYHeadRot(getYRot());
        move(MoverType.SELF,delta);
        return true;
    }

    /** When a player drains part of the pond, attempt a small physical flop toward nearby real water.
     * No teleports and no edits to the water or terrain. Completely dry fish have a generous grace period. */
    private void recoverFish(ServerLevel l,BlockPos home){
        if(!onGround()||dryTicks%20!=0)return;
        BlockPos here=blockPosition();Vec3 best=null;double nearest=Double.MAX_VALUE;
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)for(int dy=-1;dy<=1;dy++){
            BlockPos p=here.offset(dx,dy,dz);
            if(!LocalFlight.sameChunk(home,p)||!AgarthaFauna.loaded(l,p.getX(),p.getZ()))continue;
            Vec3 candidate=Vec3.atBottomCenterOf(p).add(0,.10,0);
            double distance=position().distanceToSqr(candidate);
            if(distance>=nearest||!waterVolume(l,getBoundingBox().move(candidate.subtract(position())),home)
                ||!l.noCollision(this,getBoundingBox().move(candidate.subtract(position()))))continue;
            nearest=distance;best=candidate;
        }
        if(best!=null){
            Vec3 d=best.subtract(position());double len=Math.max(.001,d.horizontalDistance());
            setDeltaMovement(d.x/len*.10,.12,d.z/len*.10);
        }
    }

    @Override public void tick(){
        boolean hare=this instanceof WinterHare;
        if(!hare&&level() instanceof ServerLevel l){
            boolean floating=!(this instanceof Glassfin)||fullyInHabitatWater(l);
            setNoGravity(floating);
            if(floating)setDeltaMovement(Vec3.ZERO);
        }
        super.tick();
        if(!(level() instanceof ServerLevel l)||!isAlive())return;
        if(origin==null||!phaseReady)establishRoost(blockPosition());
        if(hare){
            if(onGround()&&!getNavigation().isDone()&&tickCount%12==0)jumpFromGround();
            return;
        }
        if(!l.isPositionEntityTicking(blockPosition()))return;
        if(this instanceof Glassfin){
            BlockPos home=swimHome();
            if(!isInWater()&&!l.getFluidState(blockPosition()).is(FluidTags.WATER)){
                setNoGravity(false);
                dryTicks++;
                recoverFish(l,home);
                if(dryTicks>=200&&dryTicks%40==0)hurtServer(l,damageSources().dryOut(),1F);
                return;
            }
            dryTicks=0;
            phase=(phase+.045)%TAU;
            Vec3 goal=Vec3.atBottomCenterOf(home).add(.85*Math.cos(phase),.22,.95*Math.sin(phase));
            swimStep(l,goal,home);
            return;
        }
        if(!LocalFlight.sameChunk(origin,blockPosition()))return;
        boolean ray=this instanceof CloudRay;
        phase=(phase+(ray?.022:.092))%TAU;
        double radius=ray?3.5:.85;
        Vec3 next=Vec3.atCenterOf(origin).add(radius*Math.cos(phase),Math.sin(2*phase)*(ray?.7:.32),radius*Math.sin(phase));
        LocalFlight.step(l,this,next,ray?.10:.12,origin);
    }

    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        if(origin!=null)out.store("agartha_roost",BlockPos.CODEC,origin);
        if(phaseReady)out.putDouble("agartha_species_phase",phase);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        origin=in.read("agartha_roost",BlockPos.CODEC).orElse(null);
        phase=in.getDoubleOr("agartha_species_phase",Double.NaN);
        phaseReady=Double.isFinite(phase);
        if(phaseReady)phase=(phase%TAU+TAU)%TAU;
        else phase=0;
        if(origin!=null)setHomeTo(origin,8);
        dryTicks=0;displacedFishHome=null;
    }
}
