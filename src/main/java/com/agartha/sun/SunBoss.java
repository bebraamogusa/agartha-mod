package com.agartha.sun;

import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import com.agartha.particle.BossParticles;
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
    // Do not reorder: the first eight ordinals are stored in existing save data.
    public enum Attack { IDLE, RAY, RING, SLAM, BURROW, BLIZZARD, MIRROR, NULL_FIELD,
        HELION_SOLAR_CROSS, HELION_FLARE, SKALD_ICE_WALL, SKALD_FROST_WAKE, NAMELESS_ECLIPSE, NAMELESS_SCYTHE }
    private static final EntityDataAccessor<Integer> PHASE=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIMER=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> NODES=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CORE=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ATTACK_STAGE=SynchedEntityData.defineId(SunBoss.class,EntityDataSerializers.INT);
    private UUID owner;
    private boolean started,rewarded;
    private int sequence,rest=35,idle,openTicks;
    private Vec3 strike=Vec3.ZERO,rayOrigin=Vec3.ZERO;
    private ServerBossEvent bar;
    // At most one currently owned encounter per player. Server-thread only; never
    // persist a player/entity reference, and never touch other mods' boss events.
    private static final Map<UUID,ServerBossEvent> ACTIVE_BARS=new HashMap<>();
    private static void removePlayer(ServerBossEvent event,UUID id){
        for(ServerPlayer shown:List.copyOf(event.getPlayers()))
            if(shown.getUUID().equals(id))event.removePlayer(shown);
    }
    static void clearBar(ServerPlayer p){
        ServerBossEvent event=ACTIVE_BARS.remove(p.getUUID());
        if(event!=null)removePlayer(event,p.getUUID());
    }
    static void clearBarsOnStop(){
        var events=List.copyOf(ACTIVE_BARS.values());
        ACTIVE_BARS.clear();
        for(ServerBossEvent event:events)event.removeAllPlayers();
    }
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
        super.defineSynchedData(d);d.define(PHASE,1);d.define(ATTACK,0);d.define(TIMER,0);d.define(NODES,0);d.define(CORE,false);d.define(ATTACK_STAGE,0);
    }
    public int phase(){return entityData.get(PHASE);}
    public Attack attack(){return Attack.values()[Math.clamp(entityData.get(ATTACK),0,Attack.values().length-1)];}
    public int telegraphTicks(){return entityData.get(TIMER);}
    public int attackStage(){return entityData.get(ATTACK_STAGE);}
    public int nodeMask(){return entityData.get(NODES);}
    public boolean coreOpen(){return entityData.get(CORE);}
    public UUID challenger(){return owner;}
    public boolean encounterActive(){return started&&!rewarded;}
    void start(ServerPlayer p){
        started=true;rewarded=false;owner=p.getUUID();idle=0;
        setHomeTo(SunArena.center(kind()),SunArena.R-2);setPersistenceRequired();
        setHealth(getMaxHealth());rest=45;
        p.sendSystemMessage(Component.translatable("sun.agartha.fight_hint."+kind().name().toLowerCase(java.util.Locale.ROOT)),false);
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
        ServerBossEvent previous=ACTIVE_BARS.put(p.getUUID(),bar);
        if(previous!=null&&previous!=bar)removePlayer(previous,p.getUUID());
        bar.addPlayer(p);bar.setProgress(Math.clamp(getHealth()/getMaxHealth(),0F,1F));
        Component title=Component.translatable("sun.agartha.bossbar_phase",getDisplayName(),phase());
        bar.setName(title);
        // Never obscure required floor telegraphs with the vanilla screen-darkening bossbar effect.
        bar.setDarkenScreen(false);
    }
    private void hideBar(){
        if(bar==null||bar.getPlayers().isEmpty())return;
        for(ServerPlayer shown:bar.getPlayers())ACTIVE_BARS.remove(shown.getUUID(),bar);
        bar.removeAllPlayers();
    }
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
            // Never resume an old windup with one tick remaining after a disconnect/chunk pause.
            if(attack()!=Attack.IDLE)cancelTelegraph(l);
            if(++idle>=600)discard();
            return;
        }
        idle=0;bar(p);
        int desired=getHealth()<=getMaxHealth()*.30F?3:getHealth()<=getMaxHealth()*.66F?2:1;
        if(desired>phase()){
            entityData.set(PHASE,desired);entityData.set(NODES,0);entityData.set(CORE,false);openTicks=0;
            cancelTelegraph(l);rest=Math.max(rest,38);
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
            if(kind()!=Kind.SKALD||a!=Attack.BURROW)faceStrike();
            if(left%10==0||left==3)warn(l,a);
            if(left<=1){
                resolve(l,p,a);
                if(valid(p,kind())&&attackStage()+1<SunAttackPattern.stages(a)){
                    entityData.set(ATTACK_STAGE,attackStage()+1);
                    entityData.set(TIMER,SunAttackPattern.warningTicks(a,phase(),attackStage()));
                    describeAttack(l,p,a);warn(l,a);
                }else {
                    entityData.set(ATTACK,0);entityData.set(TIMER,0);entityData.set(ATTACK_STAGE,0);
                    rest=SunAttackPattern.recoveryTicks(a,phase());
                    if(valid(p,kind())){
                        String hint=kind()==Kind.HELION&&phase()==3&&!coreOpen()?"align_hint":
                            kind()==Kind.NAMELESS&&phase()>=2&&SunEcho.shielding(l,this)?"mirror_shielded":"attack.recover";
                        p.sendSystemMessage(Component.translatable("sun.agartha."+hint),true);
                    }
                }
            }else entityData.set(TIMER,left-1);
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
    private void faceStrike(){
        Vec3 aim=strike.subtract(position());
        if(aim.horizontalDistanceSqr()<.04)return;
        float yaw=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));setYRot(yaw);setYBodyRot(yaw);setYHeadRot(yaw);
    }
    private void cancelTelegraph(ServerLevel l){
        entityData.set(ATTACK,0);entityData.set(TIMER,0);entityData.set(ATTACK_STAGE,0);
        rest=Math.max(rest,32);
        if(kind()==Kind.SKALD&&getY()<SunArena.Y&&SunArena.loaded(l,blockPosition()))setPos(getX(),SunArena.Y,getZ());
    }
    private Attack nextAttack(){
        int n=sequence;if(sequence==Integer.MAX_VALUE)sequence=0;else sequence++;
        Attack[] schedule=switch(kind()){
            case HELION -> switch(phase()){
                case 1->new Attack[]{Attack.RAY,Attack.HELION_SOLAR_CROSS,Attack.SLAM};
                case 2->new Attack[]{Attack.HELION_SOLAR_CROSS,Attack.RAY,Attack.HELION_FLARE};
                default->new Attack[]{Attack.HELION_FLARE,Attack.HELION_SOLAR_CROSS,Attack.RAY};};
            case SKALD -> switch(phase()){
                case 1->new Attack[]{Attack.BURROW,Attack.SKALD_FROST_WAKE,Attack.BLIZZARD};
                case 2->new Attack[]{Attack.SKALD_ICE_WALL,Attack.BURROW,Attack.SKALD_FROST_WAKE};
                default->new Attack[]{Attack.SKALD_FROST_WAKE,Attack.SKALD_ICE_WALL,Attack.BURROW};};
            case NAMELESS -> switch(phase()){
                case 1->new Attack[]{Attack.NAMELESS_SCYTHE,Attack.MIRROR,Attack.RAY};
                case 2->new Attack[]{Attack.MIRROR,Attack.NAMELESS_SCYTHE,Attack.NULL_FIELD,Attack.NAMELESS_ECLIPSE};
                default->new Attack[]{Attack.NAMELESS_ECLIPSE,Attack.NAMELESS_SCYTHE,Attack.MIRROR,Attack.NULL_FIELD};};
        };
        return schedule[Math.floorMod(n,schedule.length)];
    }
    private void begin(ServerLevel l,ServerPlayer p,Attack a){
        strike=a==Attack.BURROW?burrowTarget(p.position()):SunArena.clamp(kind(),p.position(),15);
        rayOrigin=position();entityData.set(ATTACK,a.ordinal());entityData.set(ATTACK_STAGE,0);
        entityData.set(TIMER,SunAttackPattern.warningTicks(a,phase(),0));
        getNavigation().stop();faceStrike();describeAttack(l,p,a);warn(l,a);
    }
    private void describeAttack(ServerLevel l,ServerPlayer p,Attack a){
        Component tell=Component.translatable("sun.agartha.attack."+a.name().toLowerCase(java.util.Locale.ROOT));
        if(SunAttackPattern.stages(a)>1)tell=Component.translatable("sun.agartha.attack_step",tell,attackStage()+1,SunAttackPattern.stages(a));
        p.sendSystemMessage(tell,true);
        l.playSound(null,blockPosition(),switch(kind()){
            case HELION->SoundEvents.BEACON_POWER_SELECT;
            case SKALD->SoundEvents.AMETHYST_BLOCK_CHIME;
            case NAMELESS->SoundEvents.ILLUSIONER_PREPARE_MIRROR;
        },SoundSource.HOSTILE,.95F,.6F+.13F*attackStage());
    }
    private BossParticles.Kind edgeCue(){return switch(kind()){
        case HELION->BossParticles.Kind.HELION_EDGE;case SKALD->BossParticles.Kind.SKALD_EDGE;case NAMELESS->BossParticles.Kind.NAMELESS_EDGE;};}
    private BossParticles.Kind warningCue(){return switch(kind()){
        case HELION->BossParticles.Kind.HELION_WARNING;case SKALD->BossParticles.Kind.SKALD_WARNING;case NAMELESS->BossParticles.Kind.NAMELESS_WARNING;};}
    private BossParticles.Kind impactCue(){return switch(kind()){
        case HELION->BossParticles.Kind.HELION_IMPACT;case SKALD->BossParticles.Kind.SKALD_IMPACT;case NAMELESS->BossParticles.Kind.NAMELESS_IMPACT;};}
    private void warn(ServerLevel l,Attack a){
        for(var cue:SunAttackPattern.warning(kind(),a,attackStage(),rayOrigin,strike,sequence))
            BossParticles.emit(l,cue.safe()?BossParticles.Kind.NAMELESS_SAFE:edgeCue(),cue.at(),cue.tangent(),telegraphTicks());
        var center=SunAttackPattern.impactCenter(kind(),a,rayOrigin,strike,sequence,attackStage());
        if(SunArena.inside(kind(),center))BossParticles.emit(l,warningCue(),center,strike.subtract(rayOrigin),telegraphTicks());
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
        if(!valid(p,kind())||!SunArena.active(l,kind()))return;
        boolean hit=SunAttackPattern.hits(kind(),a,attackStage(),rayOrigin,strike,sequence,p.position());
        float damage=10F+2F*(phase()-1);
        switch(a){
            case RAY->damage+=2;
            case BURROW->{Vec3 x=burrowTarget(strike);if(SunArena.loaded(l,BlockPos.containing(x)))setPos(x.x,SunArena.Y,x.z);damage+=2;}
            case MIRROR->{SunEcho.spawn(l,this,p);if(hit&&!p.isCreative())p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,70,0));hit=false;}
            case NULL_FIELD->{damage=7F+phase();}
            case HELION_FLARE,SKALD_ICE_WALL,NAMELESS_ECLIPSE->damage-=2; // each pulse is avoidable independently
            default->{}
        }
        // Area hazards bypass the shield (move out); directional beam/scythe can be guarded if facing the boss.
        boolean directional=a==Attack.RAY||a==Attack.NAMELESS_SCYTHE;
        if(hit && p.hurtServer(l,directional?damageSources().mobAttack(this):damageSources().source(ARENA_HAZARD,this),damage)){
            if(a==Attack.BLIZZARD||a==Attack.SKALD_ICE_WALL||a==Attack.SKALD_FROST_WAKE)
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,a==Attack.BLIZZARD?70:36,0));
            if(a==Attack.NULL_FIELD){
                p.addEffect(new MobEffectInstance(MobEffects.LEVITATION,22,0));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,85,0));
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,45,0));
            }else if(a==Attack.NAMELESS_ECLIPSE)p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,42,0));
            // The follow-up is separately telegraphed; don't throw players halfway across the arena.
            double dx=p.getX()-getX(),dz=p.getZ()-getZ();p.knockback(.6,-dx,-dz);
        }
        var center=SunAttackPattern.impactCenter(kind(),a,rayOrigin,strike,sequence,attackStage());
        if(SunArena.inside(kind(),center))BossParticles.emit(l,impactCue(),center.add(0,.35,0),strike.subtract(rayOrigin));
        var marks=SunAttackPattern.warning(kind(),a,attackStage(),rayOrigin,strike,sequence);
        for(int i=0;i<Math.min(8,marks.size());i++){
            var cue=marks.get(i*marks.size()/Math.min(8,marks.size()));
            if(!cue.safe())BossParticles.emit(l,impactCue(),cue.at(),cue.tangent());
        }
        l.playSound(null,blockPosition(),switch(kind()){
            case HELION->SoundEvents.GENERIC_EXPLODE.value();
            case SKALD->SoundEvents.GLASS_BREAK;
            case NAMELESS->SoundEvents.ILLUSIONER_MIRROR_MOVE;
        },SoundSource.HOSTILE,1F,.82F+.08F*attackStage());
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
        if(kind()==Kind.SKALD&&(attack()==Attack.SKALD_ICE_WALL||attack()==Attack.SKALD_FROST_WAKE))damage*=.70F;
        if(kind()==Kind.NAMELESS&&phase()>=2&&SunEcho.shielding(l,this))damage*=.55F;
        // A large attack cannot skip any phase. The next tick changes phase and cancels the previous telegraph.
        if(phase()<3){float threshold=getMaxHealth()*(phase()==1?.65F:.29F);damage=Math.min(damage,Math.max(1F,getHealth()-threshold));}
        return super.hurtServer(l,source,Math.clamp(damage,0F,28F));
    }
    @Override public void die(DamageSource source){
        if(!rewarded&&encounterActive()&&source.getEntity() instanceof ServerPlayer p&&owner!=null&&owner.equals(p.getUUID())
            &&valid(p,kind())&&phase()==3){rewarded=true;SunProgress.victory(p,kind());}
        if(level() instanceof ServerLevel l){
            if(kind()==Kind.NAMELESS)SunEcho.cleanup(l,this);
            if(rewarded){
                // Defeat cue is cosmetic and cannot damage or create an extra reward.
                for(int i=0;i<8;i++){double a=i*Math.PI/4;var d=new Vec3(Math.cos(a),0,Math.sin(a));
                    BossParticles.emit(l,impactCue(),position().add(d.scale(2.4)).add(0,1.1,0),d);}
                l.playSound(null,blockPosition(),SoundEvents.BEACON_DEACTIVATE,SoundSource.HOSTILE,1.3F,.7F);
            }
        }
        hideBar();super.die(source);
    }
    private static boolean finite(Vec3 v){return Double.isFinite(v.x)&&Double.isFinite(v.y)&&Double.isFinite(v.z);}
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);out.storeNullable("sun_owner",UUIDUtil.CODEC,owner);
        out.putBoolean("sun_started",started);out.putBoolean("sun_rewarded",rewarded);
        out.putInt("sun_phase",phase());out.putInt("sun_attack",attack().ordinal());out.putInt("sun_timer",telegraphTicks());out.putInt("sun_attack_stage",attackStage());
        out.putInt("sun_nodes",nodeMask());out.putInt("sun_open",openTicks);
        out.putInt("sun_sequence",sequence);out.putInt("sun_rest",rest);out.putInt("sun_idle",idle);
        out.store("sun_strike",Vec3.CODEC,strike);out.store("sun_ray_origin",Vec3.CODEC,rayOrigin);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);owner=in.read("sun_owner",UUIDUtil.CODEC).orElse(null);
        started=in.getBooleanOr("sun_started",false)&&owner!=null;rewarded=in.getBooleanOr("sun_rewarded",false);
        entityData.set(PHASE,Math.clamp(in.getIntOr("sun_phase",1),1,3));
        entityData.set(ATTACK,Math.clamp(in.getIntOr("sun_attack",0),0,Attack.values().length-1));
        entityData.set(ATTACK_STAGE,Math.clamp(in.getIntOr("sun_attack_stage",0),0,SunAttackPattern.stages(attack())-1));
        // A reloaded windup always visibly warns again for a full stage before it can hit.
        int timer=Math.clamp(in.getIntOr("sun_timer",0),0,60);
        entityData.set(TIMER,attack()==Attack.IDLE?0:Math.max(timer,SunAttackPattern.warningTicks(attack(),phase(),attackStage())));
        entityData.set(NODES,in.getIntOr("sun_nodes",0)&7);
        openTicks=Math.clamp(in.getIntOr("sun_open",0),0,180);entityData.set(CORE,openTicks>0);
        sequence=Math.max(0,in.getIntOr("sun_sequence",0));rest=Math.clamp(in.getIntOr("sun_rest",35),0,60);
        idle=Math.clamp(in.getIntOr("sun_idle",0),0,599);
        strike=in.read("sun_strike",Vec3.CODEC).orElse(Vec3.ZERO);rayOrigin=in.read("sun_ray_origin",Vec3.CODEC).orElse(Vec3.ZERO);
        if(!finite(strike)||!finite(rayOrigin)||!SunArena.inside(kind(),strike)||!SunArena.inside(kind(),rayOrigin)){
            entityData.set(ATTACK,0);entityData.set(TIMER,0);entityData.set(ATTACK_STAGE,0);rest=Math.max(rest,32);
            strike=position();rayOrigin=position();
        }
        if(kind()==Kind.SKALD&&attack()==Attack.BURROW)strike=burrowTarget(strike);
        setPersistenceRequired();
    }
}
