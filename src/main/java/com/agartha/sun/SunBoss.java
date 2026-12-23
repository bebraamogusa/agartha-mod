package com.agartha.sun;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Bounded challenge encounter. All damage, pylon state, ownership and rewards are server-authoritative. */
public final class SunBoss extends Monster {
    public enum Kind { HELION, SKALD, NAMELESS }
    public enum Attack { IDLE, RAY, RING, SLAM, BURROW, BLIZZARD, MIRROR, NULL_FIELD }
    private static final EntityDataAccessor<Integer> PHASE=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIMER=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> NODES=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CORE=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.BOOLEAN);
    private UUID owner;
    private boolean started,rewarded;
    private int sequence,rest=35,idle,openTicks;
    private Vec3 strike=Vec3.ZERO,rayOrigin=Vec3.ZERO;
    private ServerBossEvent bar;
    public SunBoss(EntityType<? extends SunBoss> type,Level level){
        super(type,level);setPersistenceRequired();xpReward=0;
        if(kind()==Kind.SKALD){setNoGravity(true);noPhysics=true;}
    }
    public Kind kind(){
        if(getType()==SunRegistries.SKALD.get())return Kind.SKALD;
        if(getType()==SunRegistries.NAMELESS.get())return Kind.NAMELESS;
        return Kind.HELION;
    }
    @Override protected void registerGoals(){}
    @Override protected void defineSynchedData(SynchedEntityData.Builder d){
        super.defineSynchedData(d);d.define(PHASE,1);d.define(ATTACK,0);d.define(TIMER,0);d.define(NODES,0);d.define(CORE,false);
    }
    public int phase(){return entityData.get(PHASE);}
    public Attack attack(){return Attack.values()[Math.clamp(entityData.get(ATTACK),0,Attack.values().length-1)];}
    public int telegraphTicks(){return entityData.get(TIMER);}
    public int nodeMask(){return entityData.get(NODES);}
    public boolean coreOpen(){return entityData.get(CORE);}
    public UUID challenger(){return owner;}
    public boolean encounterActive(){return started&&!rewarded;}
    void start(ServerPlayer p){
        started=true;rewarded=false;owner=p.getUUID();idle=0;
        setHomeTo(SunArena.center(kind()),SunArena.R-2);setPersistenceRequired();
        setHealth(getMaxHealth());rest=35;
    }
    private static boolean valid(ServerPlayer p,Kind k){
        return p!=null&&p.isAlive()&&!p.isRemoved()&&!p.isSpectator()&&p.level().dimension().equals(SunArena.LEVEL)
            &&SunArena.inside(k,p.position());
    }
    private ServerPlayer player(ServerLevel l){
        if(owner==null)return null;
        ServerPlayer p=l.getServer().getPlayerList().getPlayer(owner);
        return valid(p,kind())&&p.level()==l?p:null;
    }
    private void bar(ServerPlayer p){
        if(bar==null)bar=new ServerBossEvent(getUUID(),getDisplayName(),
            switch(kind()){case HELION->BossEvent.BossBarColor.YELLOW;case SKALD->BossEvent.BossBarColor.BLUE;case NAMELESS->BossEvent.BossBarColor.PURPLE;},
            BossEvent.BossBarOverlay.PROGRESS);
        bar.addPlayer(p);bar.setProgress(Math.clamp(getHealth()/getMaxHealth(),0F,1F));
        bar.setDarkenScreen(kind()==Kind.NAMELESS&&phase()>=2);
    }
    private void hideBar(){if(bar!=null)bar.removeAllPlayers();}
    @Override public void remove(Entity.RemovalReason reason){hideBar();super.remove(reason);}
    @Override public boolean canUsePortal(boolean ignorePassenger){return false;}
    @Override public boolean isPushable(){return false;}

    @Override public void tick(){
        if(kind()==Kind.SKALD){noPhysics=true;setNoGravity(true);setDeltaMovement(Vec3.ZERO);}
        super.tick();
        if(!(level() instanceof ServerLevel l)||!isAlive())return;
        if(!started||rewarded){hideBar();getNavigation().stop();return;}
        if(!l.dimension().equals(SunArena.LEVEL)||!SunArena.inside(kind(),position())){
            hideBar();discard();return;
        }
        ServerPlayer p=player(l);
        if(p==null||!SunArena.active(l,kind())){
            hideBar();getNavigation().stop();
            if(++idle>=600)discard();
            return;
        }
        idle=0;bar(p);
        int desired=getHealth()<=getMaxHealth()*.30F?3:getHealth()<=getMaxHealth()*.66F?2:1;
        if(desired>phase()){
            entityData.set(PHASE,desired);entityData.set(NODES,0);entityData.set(CORE,false);openTicks=0;
            rest=Math.max(rest,20);
            l.playSound(null,blockPosition(),SoundEvents.RESPAWN_ANCHOR_CHARGE,SoundSource.HOSTILE,1F,.7F);
            p.sendSystemMessage(Component.translatable("sun.agartha.phase",getDisplayName(),desired),true);
            if(kind()==Kind.HELION&&desired==3)p.sendSystemMessage(Component.translatable("sun.agartha.align_hint"),false);
        }
        if(openTicks>0&&--openTicks==0){entityData.set(CORE,false);entityData.set(NODES,0);}
        Attack a=attack();
        if(a!=Attack.IDLE){
            getNavigation().stop();
            int left=telegraphTicks();
            if(kind()==Kind.SKALD&&a==Attack.BURROW){
                Vec3 t=burrowTarget(strike);
                // Keep the entire body above the ice until its horizontal footprint fits the actual ±12 water basin.
                Vec3 from=position();
                double y=submergedCenter(from)?Math.max(32,from.y+(32-from.y)*.28):SunArena.Y;
                Vec3 next=new Vec3(from.x+(t.x-from.x)*.24,y,from.z+(t.z-from.z)*.24);
                if(SunArena.loaded(l,BlockPos.containing(next)))setPos(next);
            }
            if(left%5==0 || left==3)warn(l,a);
            if(left<=1){resolve(l,p,a);entityData.set(ATTACK,0);entityData.set(TIMER,0);rest=phase()==3?22:34;}
            else entityData.set(TIMER,left-1);
            return;
        }
        if(kind()==Kind.SKALD)swim(l,p);
        else if(tickCount%15==0&&distanceToSqr(p)>9)getNavigation().moveTo(p,phase()==2?1.2:1.0);
        if(rest>0){rest--;return;}
        begin(l,p,nextAttack());
    }
    private void swim(ServerLevel l,ServerPlayer p){
        Vec3 h=SunArena.clamp(kind(),p.position(),15);
        Vec3 v=new Vec3(h.x-getX(),0,h.z-getZ());
        if(v.horizontalDistanceSqr()>10){
            Vec3 n=v.normalize().scale(.12),next=position().add(n.x,Math.clamp(SunArena.Y-getY(),-.12,.12),n.z);
            if(SunArena.loaded(l,BlockPos.containing(next))){
                setPos(next);float yaw=(float)Math.toDegrees(Math.atan2(-n.x,n.z));setYRot(yaw);setYBodyRot(yaw);
            }
        }
    }
    private Attack nextAttack(){
        int n=sequence++;
        return switch(kind()){
            case HELION -> phase()==1?(n%2==0?Attack.SLAM:Attack.RAY):
                n%3==0?Attack.RAY:n%3==1?Attack.RING:Attack.SLAM;
            case SKALD -> n%3==0?Attack.BURROW:n%3==1?Attack.BLIZZARD:Attack.SLAM;
            case NAMELESS -> phase()==1?(n%2==0?Attack.SLAM:Attack.RAY):
                n%4==0?Attack.MIRROR:n%4==1?Attack.NULL_FIELD:n%4==2?Attack.RAY:Attack.RING;
        };
    }
    private void begin(ServerLevel l,ServerPlayer p,Attack a){
        strike=a==Attack.BURROW?burrowTarget(p.position()):SunArena.clamp(kind(),p.position(),15);
        rayOrigin=position();
        int delay=switch(a){case RAY->24;case RING->30;case SLAM->24;case BURROW->34;case BLIZZARD->34;case MIRROR->35;case NULL_FIELD->32;default->24;};
        if(phase()==3)delay=Math.max(18,delay-5);
        entityData.set(ATTACK,a.ordinal());entityData.set(TIMER,delay);
        getNavigation().stop();
        p.sendSystemMessage(Component.translatable("sun.agartha.attack."+a.name().toLowerCase(java.util.Locale.ROOT)),true);
        l.playSound(null,blockPosition(),a==Attack.BURROW?SoundEvents.AMETHYST_BLOCK_CHIME:SoundEvents.BEACON_POWER_SELECT,SoundSource.HOSTILE,.85F,.65F);
        warn(l,a);
    }
    private ParticleOptions color(){return switch(kind()){case HELION->ParticleTypes.FLAME;case SKALD->ParticleTypes.SNOWFLAKE;case NAMELESS->ParticleTypes.REVERSE_PORTAL;};}
    private void warn(ServerLevel l,Attack a){
        if(a==Attack.RAY){
            Vec3 d=strike.subtract(rayOrigin);double h=Math.max(.001,d.horizontalDistance());
            Vec3 n=new Vec3(d.x/h,0,d.z/h);
            for(double f=1;f<=20;f+=1.35){
                Vec3 p=rayOrigin.add(n.scale(f));
                if(SunArena.inside(kind(),p))l.sendParticles(color(),p.x,SunArena.Y+1,p.z,1,.12,.17,.12,0);
            }
            return;
        }
        Vec3 c=a==Attack.RING?rayOrigin:strike;
        double radius=switch(a){case RING->7;case BLIZZARD->6;case NULL_FIELD->5;case MIRROR->4;case BURROW->3.6;default->4.4;};
        for(double r:a==Attack.RING?new double[]{4.5,8.4}:new double[]{radius})for(int i=0;i<16;i++){
            double t=i*Math.PI/8;
            double x=c.x+r*Math.cos(t),z=c.z+r*Math.sin(t);
            if(SunArena.inside(kind(),new Vec3(x,SunArena.Y,z)))l.sendParticles(color(),x,SunArena.Y+.18,z,1,.04,.05,.04,0);
        }
    }
    static double horizontal(Vec3 a,Vec3 b){double x=a.x-b.x,z=a.z-b.z;return Math.sqrt(x*x+z*z);}
    /** Match the actual Skald water footprint; telegraph, submerged movement and eruption use the same center. */
    public static Vec3 burrowTarget(Vec3 target){return SunArena.clamp(Kind.SKALD,target,10);}
    public static boolean submergedCenter(Vec3 target){
        var c=SunArena.center(Kind.SKALD);
        return Math.abs(target.x-c.getX()-.5)<=10.5&&Math.abs(target.z-c.getZ()-.5)<=10.5;
    }
    public static boolean rayHits(Vec3 origin,Vec3 target,Vec3 player){
        double dx=target.x-origin.x,dz=target.z-origin.z,len=Math.hypot(dx,dz);
        if(len<.01)return horizontal(origin,player)<=2;
        double x=player.x-origin.x,z=player.z-origin.z;
        double along=(x*dx+z*dz)/len,across=Math.abs(x*dz-z*dx)/len;
        return along>=0&&along<=20&&across<=1.35;
    }
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> ARENA_HAZARD=
        net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
            net.minecraft.resources.Identifier.fromNamespaceAndPath("agartha","arena_hazard"));

    private void resolve(ServerLevel l,ServerPlayer p,Attack a){
        if(!valid(p,kind()))return;
        double r=horizontal(p.position(),strike);
        boolean hit=false;float damage=phase()==3?11F:8F;
        switch(a){
            case RAY->{hit=rayHits(rayOrigin,strike,p.position());damage+=2;}
            case RING->{double d=horizontal(p.position(),rayOrigin);hit=d>=4.5&&d<=8.4;}
            case SLAM->hit=r<=4.4;
            case BURROW->{
                Vec3 x=burrowTarget(strike);
                if(SunArena.loaded(l,BlockPos.containing(x)))setPos(x.x,SunArena.Y,x.z);
                hit=r<=3.6;
            }
            case BLIZZARD->{
                hit=r<=6;
                if(hit)p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,100,1));
            }
            case MIRROR->{
                SunEcho.spawn(l,this,p);
                if(r<=4)p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,80,0));
            }
            case NULL_FIELD->{
                if(r<=5){
                    p.addEffect(new MobEffectInstance(MobEffects.LEVITATION,28,0));
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,110,0));
                    p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,70,0));hit=true;damage=5;
                }
            }
            default->{}
        }
        // Ground hazards are avoided by leaving the telegraphed area. Rays remain directional.
        if(hit && p.hurtServer(l,a==Attack.RAY ? damageSources().mobAttack(this)
                : damageSources().source(ARENA_HAZARD,this),damage)){
            double dx=p.getX()-getX(),dz=p.getZ()-getZ();
            p.knockback(.7,-dx,-dz);
        }
        l.sendParticles(color(),strike.x,SunArena.Y+.7,strike.z,22,1.3,.28,1.3,.025);
        l.playSound(null,blockPosition(),a==Attack.MIRROR?SoundEvents.ILLUSIONER_MIRROR_MOVE:SoundEvents.IRON_GOLEM_ATTACK,SoundSource.HOSTILE,.9F,.8F);
    }
    /** Only the challenger, only the real node block and phase 3, once per distinct node/window. */
    public boolean align(ServerPlayer p,int i){
        if(i<0||i>2||kind()!=Kind.HELION||phase()!=3||coreOpen()||!encounterActive()
            ||owner==null||!owner.equals(p.getUUID())||p.level()!=level()||!valid(p,kind()))return false;
        BlockPos at=SunArena.node(kind(),i);
        if(!SunArena.loaded(p.level(),at)||!p.level().getBlockState(at).is(com.agartha.registry.AgarthaBlocks.RUNIC_TILE.get())
            ||p.getEyePosition().distanceToSqr(at.getCenter())>36||(nodeMask()&(1<<i))!=0)return false;
        entityData.set(NODES,nodeMask()|(1<<i));
        p.level().sendParticles(ParticleTypes.END_ROD,at.getX()+.5,at.getY()+.8,at.getZ()+.5,18,.3,.4,.3,.025);
        p.level().playSound(null,at,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1,.8F+.15F*i);
        p.sendSystemMessage(Component.translatable("sun.agartha.aligned",Integer.bitCount(nodeMask())),true);
        if(nodeMask()==7){
            openTicks=180;entityData.set(CORE,true);
            p.sendSystemMessage(Component.translatable("sun.agartha.core_open"),false);
        }
        return true;
    }
    @Override public boolean hurtServer(ServerLevel l,DamageSource source,float damage){
        if(!started||rewarded||source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL))return super.hurtServer(l,source,damage);
        if(!encounterActive()||!l.dimension().equals(SunArena.LEVEL)||!(source.getEntity() instanceof ServerPlayer p)
            ||owner==null||!owner.equals(p.getUUID())||!valid(p,kind()))return false;
        if(kind()==Kind.SKALD&&attack()==Attack.BURROW){return false;}
        if(kind()==Kind.HELION&&phase()==3&&!coreOpen()){
            if(tickCount%10<3)p.sendSystemMessage(Component.translatable("sun.agartha.align_hint"),true);
            return false;
        }
        if(kind()==Kind.HELION&&phase()==2&&attack()!=Attack.IDLE)damage*=.55F;
        // A large attack cannot skip the final puzzle. Advancement to the threshold occurs on the next tick.
        if(phase()<3)damage=Math.min(damage,Math.max(1,getHealth()-getMaxHealth()*.29F));
        return super.hurtServer(l,source,Math.clamp(damage,0F,28F));
    }
    @Override public void die(DamageSource source){
        if(!rewarded&&encounterActive()&&source.getEntity() instanceof ServerPlayer p&&owner!=null&&owner.equals(p.getUUID())
            &&valid(p,kind())&&phase()==3){rewarded=true;SunProgress.victory(p,kind());}
        hideBar();super.die(source);
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);out.storeNullable("sun_owner",UUIDUtil.CODEC,owner);
        out.putBoolean("sun_started",started);out.putBoolean("sun_rewarded",rewarded);
        out.putInt("sun_phase",phase());out.putInt("sun_attack",attack().ordinal());out.putInt("sun_timer",telegraphTicks());
        out.putInt("sun_nodes",nodeMask());out.putInt("sun_open",openTicks);
        out.putInt("sun_sequence",sequence);out.putInt("sun_rest",rest);out.putInt("sun_idle",idle);
        out.store("sun_strike",Vec3.CODEC,strike);out.store("sun_ray_origin",Vec3.CODEC,rayOrigin);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);owner=in.read("sun_owner",UUIDUtil.CODEC).orElse(null);
        started=in.getBooleanOr("sun_started",false)&&owner!=null;rewarded=in.getBooleanOr("sun_rewarded",false);
        entityData.set(PHASE,Math.clamp(in.getIntOr("sun_phase",1),1,3));
        entityData.set(ATTACK,Math.clamp(in.getIntOr("sun_attack",0),0,Attack.values().length-1));
        entityData.set(TIMER,Math.clamp(in.getIntOr("sun_timer",0),0,35));entityData.set(NODES,in.getIntOr("sun_nodes",0)&7);
        openTicks=Math.clamp(in.getIntOr("sun_open",0),0,180);entityData.set(CORE,openTicks>0);
        sequence=Math.max(0,in.getIntOr("sun_sequence",0));rest=Math.clamp(in.getIntOr("sun_rest",35),0,60);
        idle=Math.clamp(in.getIntOr("sun_idle",0),0,599);
        strike=in.read("sun_strike",Vec3.CODEC).orElse(Vec3.ZERO);rayOrigin=in.read("sun_ray_origin",Vec3.CODEC).orElse(Vec3.ZERO);
        if(kind()==Kind.SKALD&&attack()==Attack.BURROW)strike=burrowTarget(strike);
        setPersistenceRequired();
    }
}
