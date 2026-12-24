package com.agartha.gear;

import com.agartha.registry.DecorBlocks;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.particle.CombatParticles;
import com.agartha.particle.CombatParticles.Kind;
import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.Archive;
import com.agartha.worldgen.FrontierGuide;
import com.mojang.serialization.MapCodec;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/** Server-authoritative utility/combat abilities, with finite persistent cooldowns. */
public final class GearMechanics {
    public enum Action {
        PLATFORM("platform",70), DASH("dash",50), POCKET("pocket",240), RETURN("return",200),
        AMULET("amulet",60), HOURGLASS("hourglass",180), EYE("eye",100);
        final String key; final int ticks;
        Action(String key,int ticks){this.key=key;this.ticks=ticks;}
    }
    private static final String PERSISTED="agartha_gear";
    private static final FrontierGuide.Destination[] DESTINATIONS=FrontierGuide.Destination.values();
    private GearMechanics(){}

    private static CompoundTag compound(CompoundTag parent,String key){
        if(parent.get(key) instanceof CompoundTag existing)return existing;
        CompoundTag nested=new CompoundTag();parent.put(key,nested);return nested;
    }
    private static CompoundTag data(ServerPlayer p){
        return compound(compound(p.getPersistentData(),Player.PERSISTED_NBT_TAG),PERSISTED);
    }
    private static long now(ServerPlayer p){return p.level().getServer().overworld().getGameTime();}
    public static boolean ready(ServerPlayer p,String key){return data(p).getLongOr("ready_"+key,0)<=now(p);}
    public static int remainingCooldown(ServerPlayer p,String key){
        return (int)Math.clamp(data(p).getLongOr("ready_"+key,0)-now(p),0,Integer.MAX_VALUE);
    }
    public static int cooldownTicks(ItemStack stack,int base){return AgarthaGear.isAuroraUpgraded(stack)?Math.max(1,(base*4)/5):base;}
    private static void cooldown(ServerPlayer p,String key,ItemStack stack,int base,boolean show){
        int ticks=cooldownTicks(stack,base);
        data(p).putLong("ready_"+key,now(p)+ticks);
        if(show&&!stack.isEmpty())p.getCooldowns().addCooldown(stack,ticks);
    }
    private static boolean eligible(ServerPlayer p){return p.isAlive()&&!p.isSpectator();}
    private static boolean inAgartha(ServerPlayer p){return p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL);}
    private static boolean utilityRegion(ServerPlayer p){return inAgartha(p)||p.level().dimension().equals(com.agartha.lower.LowerAgartha.LOWER_LEVEL);}
    private static boolean mobile(ServerPlayer p){return eligible(p)&&!p.getAbilities().flying&&!p.isPassenger()
        &&!p.isInWater()&&!p.isInLava()&&!p.isFallFlying();}
    private static void message(ServerPlayer p,String key,Object...args){
        p.sendSystemMessage(Component.translatable("gear.agartha."+key,args),true);
    }
    private static void motion(ServerPlayer p,Vec3 v){
        p.setDeltaMovement(v);p.hurtMarked=true;p.needsSync=true;
        if(p.connection!=null)p.connection.send(new ClientboundSetEntityMotionPacket(p));
    }
    private static boolean held(ServerPlayer p,Item item){return p.getMainHandItem().is(item)||p.getOffhandItem().is(item);}

    /** Actual hostile mobs only; no custom area damage or slowing of residents/PvP/pets. */
    private static List<Mob> hostiles(ServerPlayer p,double radius,int limit,boolean forward,LivingEntity except){
        Vec3 look=forward?p.getLookAngle():Vec3.ZERO;
        Vec3 horizontalLook=forward?new Vec3(look.x,0,look.z).normalize():Vec3.ZERO;
        return p.level().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(radius),m->{
            if(!(m instanceof Enemy)||!m.isAlive()||m==except||m.isAlliedTo(p)
                ||p.distanceToSqr(m)>radius*radius)return false;
            if(!forward)return true;
            Vec3 delta=m.position().subtract(p.position());
            return new Vec3(delta.x,0,delta.z).normalize().dot(horizontalLook)>=0.2;
        }).stream().sorted(Comparator.comparingDouble(m->m.distanceToSqr(p)))
            // Same nearest visible mobs and stable tie ordering; only raycast until the cap is met.
            .filter(p::hasLineOfSight).limit(limit).toList();
    }

    /** Three actual positive melee hits against hostiles, not clicking air or blocked attacks. */
    public static void onDamagePost(LivingDamageEvent.Post event){
        if(!(event.getSource().getEntity() instanceof ServerPlayer p)||event.getHealthDamage()<=0||!eligible(p))return;
        // The real vanilla entity and origin stack remain unchanged; only an actual damaging hit emits.
        if(event.getSource().getDirectEntity() instanceof ThrownTrident spear
            &&spear.level()==p.level()&&event.getEntity().level()==p.level()
            &&spear.getPickupItemStackOrigin().is(AgarthaGear.POLAR_STAR_SPEAR.get())){
            Vec3 hit=event.getEntity().position().add(0,event.getEntity().getBbHeight()*.50,0);
            CombatParticles.emit(p,Kind.SPEAR_IMPACT,hit,spear.getDeltaMovement());
            return;
        }
        if(event.getSource().getDirectEntity()!=p||!(event.getEntity() instanceof Enemy))return;
        ItemStack blade=p.getMainHandItem();
        if(!blade.is(AgarthaGear.DAWN_BLADE.get())||!ready(p,"dawn"))return;
        var state=data(p);
        int hits=state.getLongOr("dawn_until",0)<now(p)?0:state.getIntOr("dawn_hits",0);
        state.putLong("dawn_until",now(p)+100);
        if(++hits<3){state.putInt("dawn_hits",hits);return;}
        state.putInt("dawn_hits",0);
        // Reserve cooldown before secondary damage: secondary callbacks must never charge a new wave.
        cooldown(p,"dawn",blade,80,false);
        for(Mob target:hostiles(p,5.0,6,true,event.getEntity())){
            target.hurtServer(p.level(),p.damageSources().playerAttack(p),3.0F);
        }
        CombatParticles.emit(p,Kind.DAWN_SWEEP,p.position().add(0,.65,0),p.getLookAngle());
        message(p,"dawn_wave");
    }

    /** A real falling player with the Mace-based hammer creates a bounded landing shockwave. */
    public static void onFall(LivingFallEvent event){
        if(event.isCanceled()||!(event.getEntity() instanceof ServerPlayer p)||!eligible(p)||event.getDistance()<3.0)return;
        ItemStack hammer=p.getMainHandItem();
        if(!hammer.is(AgarthaGear.HELION_HAMMER.get())||!ready(p,"hammer"))return;
        cooldown(p,"hammer",hammer,100,false);
        hammer.hurtAndBreak(1,p,EquipmentSlot.MAINHAND);
        for(Mob target:hostiles(p,3.8,8,false,null)){
            target.hurtServer(p.level(),p.damageSources().playerAttack(p),4.0F);
            Vec3 delta=target.position().subtract(p.position()).normalize();
            target.push(delta.x*0.45,0.12,delta.z*0.45);
        }
        CombatParticles.emit(p,Kind.HAMMER_RING,p.position().add(0,.12,0),Vec3.ZERO);
        message(p,"hammer_wave");
    }

    /** The spear preserves vanilla throwing and restores its innate Loyalty on a real server throw. */
    public static final class PolarSpear extends TridentItem {
        public PolarSpear(Item.Properties props){super(props);}
        @Override public boolean releaseUsing(ItemStack stack, Level level, LivingEntity owner,int remaining){
            if(level instanceof ServerLevel server){
                var loyalty=server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOYALTY);
                var enchants=new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.ENCHANTMENTS,ItemEnchantments.EMPTY));
                if(enchants.getLevel(loyalty)<3){enchants.upgrade(loyalty,3);stack.set(DataComponents.ENCHANTMENTS,enchants.toImmutable());}
            }
            boolean released=super.releaseUsing(stack,level,owner,remaining);
            // Vanilla reports true for a completed throw/spin; no cue on rejected or early release.
            if(released&&level instanceof ServerLevel&&owner instanceof ServerPlayer player)
                CombatParticles.emit(player,Kind.SPEAR_LAUNCH,player.getEyePosition().add(player.getLookAngle().scale(.45)),player.getLookAngle());
            return released;
        }
    }

    /** Charged primary arrow is vanilla; two weaker side arrows have no ammunition pickup. */
    public static final class AuroraBow extends BowItem {
        public AuroraBow(Item.Properties props){super(props);}
        @Override protected void shootProjectile(LivingEntity shooter,Projectile projectile,int index,float power,
                float uncertainty,float angle,@Nullable LivingEntity target){
            super.shootProjectile(shooter,projectile,index,power,uncertainty,angle,target);
            if(!(shooter instanceof ServerPlayer p)||index!=0||power<2.99F||!ready(p,"bow")||!eligible(p))return;
            ItemStack bow=p.getUseItem();
            if(!bow.is(AgarthaGear.AURORA_BOW.get()))bow=p.getItemInHand(p.getUsedItemHand());
            if(!bow.is(AgarthaGear.AURORA_BOW.get()))return;
            boolean spawned=false;
            for(float offset:new float[]{-9F,9F}){
                AbstractArrow arrow=bonusArrow(p,1.1);
                arrow.shootFromRotation(p,p.getXRot(),p.getYRot()+offset,0.0F,power*0.88F,0.35F);
                if(p.level().addFreshEntity(arrow))spawned=true;
            }
            if(spawned){
                cooldown(p,"bow",bow,45,false);
                CombatParticles.emit(p,Kind.BOW_SPLIT,p.getEyePosition().add(p.getLookAngle().scale(.55)),p.getLookAngle());
                message(p,"bow_split");
            }
        }
    }
    private static AbstractArrow bonusArrow(ServerPlayer p,double damage){
        ItemStack ammo=new ItemStack(Items.ARROW);ammo.set(DataComponents.INTANGIBLE_PROJECTILE,Unit.INSTANCE);
        AbstractArrow a=((ArrowItem)Items.ARROW).createArrow(p.level(),ammo,p,null);
        a.pickup=AbstractArrow.Pickup.DISALLOWED;a.setBaseDamage(damage);a.setCritArrow(false);
        return a;
    }

    /** Only an already valid, timely shield block can reflect a hostile arrow. */
    public static void onShield(LivingShieldBlockEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!eligible(p)||!e.getOriginalBlock()||!e.getBlocked()||e.getBlockedDamage()<=0)return;
        ItemStack shield=p.getUseItem();
        if(!shield.is(AgarthaGear.SOLAR_DISK_SHIELD.get())||p.getTicksUsingItem()>14||!ready(p,"shield"))return;
        if(!(e.getDamageSource().getDirectEntity() instanceof AbstractArrow original)
            ||!(original.getOwner() instanceof Mob owner)||!(owner instanceof Enemy)||!owner.isAlive()||owner.isAlliedTo(p))return;
        Vec3 dir=owner.getEyePosition().subtract(p.getEyePosition());
        if(dir.lengthSqr()<0.1||dir.lengthSqr()>64.0*64.0)return;
        AbstractArrow reflected=bonusArrow(p,2.0);
        reflected.setPos(p.getX(),p.getEyeY()-0.15,p.getZ());
        reflected.shoot(dir.x,dir.y,dir.z,2.2F,0.0F);
        if(p.level().addFreshEntity(reflected)){
            original.discard();
            cooldown(p,"shield",shield,80,false);
            CombatParticles.emit(p,Kind.SHIELD_REFLECT,p.position().add(0,1.05,0),dir);
            message(p,"reflected");
        }
    }

    public static final class PolarBoots extends Item {
        public PolarBoots(Item.Properties p){super(p);}
        @Override public boolean canWalkOnPowderedSnow(ItemStack stack,LivingEntity wearer){return true;}
    }

    /** Protection is finite and only works while every piece is actually equipped. */
    public static void onDamagePre(LivingDamageEvent.Pre event){
        if(!(event.getEntity() instanceof ServerPlayer p)||!eligible(p)||event.getNewDamage()<=0
            ||event.getSource().is(DamageTypeTags.BYPASSES_ARMOR))return;
        ItemStack chest=p.getItemBySlot(EquipmentSlot.CHEST);
        if(AgarthaGear.fullSet(p,AgarthaGear.Tier.SOLARITE)&&ready(p,"solar_armor")){
            cooldown(p,"solar_armor",chest,140,false);
            event.setNewDamage(event.getNewDamage()*0.70F);
            CombatParticles.emit(p,Kind.SOLAR_GUARD,p.position().add(0,1.05,0),p.getLookAngle());
            message(p,"solar_charge");
        }else if(AgarthaGear.fullSet(p,AgarthaGear.Tier.GUARDIAN)&&data(p).getLongOr("guardian_until",0)>now(p)){
            event.setNewDamage(event.getNewDamage()*0.75F);
            CombatParticles.emit(p,Kind.GUARDIAN_WARD,p.position().add(0,1.05,0),p.getLookAngle());
        }
    }

    private static void ensureDimension(ServerPlayer p,CompoundTag s){
        String dim=p.level().dimension().identifier().toString();
        if(!dim.equals(s.getStringOr("dimension",""))){
            s.putString("dimension",dim);s.putLong("hover_until",0);s.putLong("pocket_until",0);s.putLong("guardian_until",0);
            s.putInt("air_ticks",0);s.putBoolean("air_jump_used",!p.onGround());
        }
    }
    public static void onTick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||!eligible(p))return;
        CompoundTag s=data(p);long tick=now(p);
        ensureDimension(p,s);
        var equipped=AgarthaGear.fullTier(p);
        if(equipped==AgarthaGear.Tier.POLAR&&p.getTicksFrozen()>0){
            p.setTicksFrozen(0);
            CombatParticles.emit(p,Kind.POLAR_FROST,p.position().add(0,.12,0),Vec3.ZERO);
        }
        boolean jump=p.getLastClientInput().jump(),shift=p.getLastClientInput().shift();
        boolean lastJump=s.getBooleanOr("last_jump",false),lastShift=s.getBooleanOr("last_shift",false);
        boolean jumpEdge=jump&&!lastJump,shiftEdge=shift&&!lastShift;
        if(jump!=lastJump)s.putBoolean("last_jump",jump);
        if(shift!=lastShift)s.putBoolean("last_shift",shift);
        boolean grounded=p.onGround();
        int airTicks=s.getIntOr("air_ticks",0);
        boolean airUsed=s.getBooleanOr("air_jump_used",false);
        if(grounded){
            if(airTicks!=0)s.putInt("air_ticks",0);
            if(airUsed)s.putBoolean("air_jump_used",false);
            if(s.getLongOr("hover_until",0)!=0)s.putLong("hover_until",0);
            airTicks=0;airUsed=false;
        }else{
            int next=Math.min(600,airTicks+1);
            if(next!=airTicks)s.putInt("air_ticks",next);
            airTicks=next;
        }
        if(!grounded&&airTicks>=3&&jumpEdge&&!airUsed&&mobile(p)){
            if(equipped==AgarthaGear.Tier.AURORITE&&ready(p,"air_jump")){
                s.putBoolean("air_jump_used",true);cooldown(p,"air_jump",p.getItemBySlot(EquipmentSlot.CHEST),12,false);
                Vec3 v=p.getDeltaMovement();motion(p,new Vec3(v.x,Math.max(v.y,0.53),v.z));
                CombatParticles.emit(p,Kind.AURORA_JUMP,p.position().add(0,.12,0),Vec3.ZERO);
                message(p,"air_jump");
            }else if(equipped==AgarthaGear.Tier.ASTRAL&&ready(p,"hover")){
                s.putBoolean("air_jump_used",true);cooldown(p,"hover",p.getItemBySlot(EquipmentSlot.CHEST),220,false);
                s.putLong("hover_until",tick+32);Vec3 v=p.getDeltaMovement();motion(p,new Vec3(v.x,Math.max(v.y,0.06),v.z));
                CombatParticles.emit(p,Kind.ASTRAL_HOVER,p.position().add(0,.12,0),Vec3.ZERO);
                message(p,"hover");
            }
        }
        long hover=s.getLongOr("hover_until",0);
        if(hover>tick&&mobile(p)&&!grounded&&equipped==AgarthaGear.Tier.ASTRAL){
            Vec3 v=p.getDeltaMovement();p.resetFallDistance();
            if(v.y<-0.035){p.setDeltaMovement(v.x,-0.035,v.z);if(p.tickCount%3==0)motion(p,p.getDeltaMovement());}
        }else if(hover!=0)s.putLong("hover_until",0);
        if(shiftEdge&&equipped==AgarthaGear.Tier.GUARDIAN&&ready(p,"guardian")){
            cooldown(p,"guardian",p.getItemBySlot(EquipmentSlot.CHEST),220,false);s.putLong("guardian_until",tick+60);
            CombatParticles.emit(p,Kind.GUARDIAN_WARD,p.position().add(0,1.05,0),p.getLookAngle());
            message(p,"guardian");
        }
        if(equipped!=AgarthaGear.Tier.GUARDIAN&&s.getLongOr("guardian_until",0)!=0)s.putLong("guardian_until",0);
        if(p.tickCount%12==0&&inAgartha(p)){
            int oldSeen=s.getIntOr("visited",0),seen=oldSeen;
            for(FrontierGuide.Destination d:DESTINATIONS){
                double dx=p.getX()-d.x(),dz=p.getZ()-d.z();
                if(dx*dx+dz*dz<=48*48)seen|=1<<d.ordinal();
            }
            if(seen!=oldSeen)s.putInt("visited",seen);
        }
        if(p.tickCount%12==0&&s.getLongOr("pocket_until",0)>tick){
            if(utilityRegion(p)&&held(p,AgarthaGear.POCKET_SUN.get()))tryPocketLight(p);
            else s.putLong("pocket_until",0);
        }
        if(p.tickCount%5==0&&p.isFallFlying()&&held(p,AgarthaGear.AURORA_CLOAK.get())){
            p.level().sendParticles(ParticleTypes.END_ROD,p.getX(),p.getY()+0.5,p.getZ(),3,0.22,0.17,0.22,0.01);
        }
    }

    public static class ActiveItem extends Item {
        private final Action action;
        public ActiveItem(Item.Properties properties,Action action){super(properties);this.action=action;}
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            if(level.isClientSide())return InteractionResult.CONSUME;
            if(!(player instanceof ServerPlayer p)||!eligible(p))return InteractionResult.FAIL;
            if(active(p,hand,action))return InteractionResult.SUCCESS_SERVER;
            return InteractionResult.FAIL;
        }
    }
    public static final class ReturnRing extends ActiveItem {
        public ReturnRing(Item.Properties p){super(p,Action.RETURN);}
        @Override public InteractionResult useOn(UseOnContext ctx){
            if(!(ctx.getPlayer() instanceof ServerPlayer p)){
                return ctx.getPlayer()!=null&&ctx.getPlayer().isShiftKeyDown()?InteractionResult.CONSUME:InteractionResult.PASS;
            }
            if(!p.isShiftKeyDown())return InteractionResult.PASS;
            if(!inAgartha(p)){message(p,"need_agartha");return InteractionResult.FAIL;}
            if(bindRing(p,ctx.getItemInHand(),ctx.getClickedPos()))return InteractionResult.SUCCESS_SERVER;
            message(p,"ring_bind_fail");return InteractionResult.FAIL;
        }
    }
    private static boolean active(ServerPlayer p,InteractionHand hand,Action action){
        ItemStack stack=p.getItemInHand(hand);
        ensureDimension(p,data(p));
        if(!ready(p,action.key)){message(p,"cooldown",Math.max(1,(remainingCooldown(p,action.key)+19)/20));return false;}
        boolean success=switch(action){
            case PLATFORM -> tryPlatform(p);
            case DASH -> dash(p);
            case POCKET -> {
                if(!utilityRegion(p)){message(p,"need_agartha");yield false;}
                if(!tryPocketLight(p)){message(p,"no_space");yield false;}
                data(p).putLong("pocket_until",now(p)+140);message(p,"pocket");yield true;
            }
            case RETURN -> recall(p,stack);
            case AMULET -> point(p);
            case HOURGLASS -> hourglass(p);
            case EYE -> reveal(p);
        };
        if(!success)return false;
        cooldown(p,action.key,stack,action.ticks,true);
        if(stack.isDamageableItem())stack.hurtAndBreak(1,p,hand);
        return true;
    }
    private static boolean dash(ServerPlayer p){
        if(!mobile(p)){message(p,"no_space");return false;}
        Vec3 look=p.getLookAngle();Vec3 horizontal=new Vec3(look.x,0,look.z).normalize();
        if(horizontal.lengthSqr()<0.01)return false;
        Vec3 v=p.getDeltaMovement();
        motion(p,new Vec3(horizontal.x*0.98,Math.max(v.y,0.08),horizontal.z*0.98));
        CombatParticles.emit(p,Kind.DAGGER_DASH,p.position().add(0,.65,0),horizontal);
        return true; // vanilla collisions stop the dash; no teleport through walls.
    }
    private static boolean canPlaceTemp(ServerPlayer p,BlockPos pos){
        ServerLevel l=p.level();
        return utilityRegion(p)&&l.isInWorldBounds(pos)&&l.getWorldBorder().isWithinBounds(pos)&&l.hasChunkAt(pos)
            &&l.mayInteract(p,pos)&&p.mayInteract(l,pos)&&l.getBlockState(pos).isAir()&&l.getFluidState(pos).isEmpty();
    }
    /** Shared testable guard: no block replacement, no chunk request and no overworld edit. */
    public static boolean tryTemporaryBlock(ServerPlayer p,BlockPos pos,boolean luminous){
        if(!canPlaceTemp(p,pos))return false;
        ServerLevel l=p.level();
        if(!luminous&&!l.getEntitiesOfClass(LivingEntity.class,new AABB(pos)).isEmpty())return false;
        Block block=luminous?AgarthaGear.POCKET_LIGHT.get():AgarthaGear.AURORITE_PLATFORM.get();
        if(!l.setBlockAndUpdate(pos,block.defaultBlockState()))return false;
        l.scheduleTick(pos,block,luminous?32:100);
        return true;
    }
    private static boolean tryPlatform(ServerPlayer p){
        if(!utilityRegion(p)){message(p,"need_agartha");return false;}
        if(!mobile(p)){message(p,"no_space");return false;}
        Vec3 aim=p.getLookAngle();BlockPos pos=BlockPos.containing(p.getX()+aim.x*2.0,p.getY()-1.0,p.getZ()+aim.z*2.0);
        if(!tryTemporaryBlock(p,pos,false)){message(p,"no_space");return false;}
        CombatParticles.emit(p,Kind.STAFF_PLATFORM,pos.getCenter().add(0,.62,0),Vec3.ZERO);
        return true;
    }
    private static boolean tryPocketLight(ServerPlayer p){
        return tryTemporaryBlock(p,p.blockPosition().above(1),true);
    }

    /** A selected lamp/marker stores a nearby verified landing point; never overwrites Agartha's return home. */
    public static boolean bindRing(ServerPlayer p,ItemStack ring,BlockPos anchor){
        if(!inAgartha(p)||!ring.is(AgarthaGear.RETURN_RING.get())||!p.level().hasChunkAt(anchor)
            ||p.getEyePosition().distanceToSqr(anchor.getCenter())>36.0||!isBeacon(p.level().getBlockState(anchor)))return false;
        BlockPos landing=p.blockPosition();
        if(!safeLanding(p,landing))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,ring,tag->{
            tag.putBoolean("agartha_ring_bound",true);tag.putLong("agartha_ring_anchor",anchor.asLong());tag.putLong("agartha_ring_landing",landing.asLong());
        });
        message(p,"ring_bound",landing.getX(),landing.getY(),landing.getZ());return true;
    }
    private static boolean isBeacon(BlockState state){
        return state.is(AgarthaBlocks.LANTERN.get())||state.is(Blocks.LODESTONE)||state.is(Blocks.OCHRE_FROGLIGHT)||state.is(DecorBlocks.SOLAR_LIGHT.get());
    }
    private static boolean safeLanding(ServerPlayer p,BlockPos pos){
        ServerLevel l=p.level();if(!l.hasChunkAt(pos)||!l.isInWorldBounds(pos.below())||!l.isInWorldBounds(pos.above())
            ||!l.getWorldBorder().isWithinBounds(pos)||!l.mayInteract(p,pos))return false;
        BlockState floor=l.getBlockState(pos.below());
        if(!Block.isFaceFull(floor.getCollisionShape(l,pos.below()),Direction.UP)||!floor.getFluidState().isEmpty()
            ||floor.is(Blocks.MAGMA_BLOCK)||floor.is(Blocks.CACTUS)||floor.is(Blocks.CAMPFIRE)||floor.is(Blocks.SOUL_CAMPFIRE)
            ||floor.is(Blocks.POWDER_SNOW)||floor.is(AgarthaGear.AURORITE_PLATFORM.get()))return false;
        return l.getBlockState(pos).isAir()&&l.getBlockState(pos.above()).isAir()
            &&l.noCollision(p,new AABB(pos.getX()+0.2,pos.getY(),pos.getZ()+0.2,pos.getX()+0.8,pos.getY()+1.95,pos.getZ()+0.8));
    }
    private static boolean recall(ServerPlayer p,ItemStack ring){
        if(!inAgartha(p)){message(p,"need_agartha");return false;}
        CompoundTag tag=ring.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(!tag.getBooleanOr("agartha_ring_bound",false)){message(p,"ring_bind_fail");return false;}
        BlockPos anchor=BlockPos.of(tag.getLongOr("agartha_ring_anchor",0)),pos=BlockPos.of(tag.getLongOr("agartha_ring_landing",0));
        if(!p.level().hasChunkAt(anchor)||!p.level().hasChunkAt(pos)||!isBeacon(p.level().getBlockState(anchor))
            ||anchor.distSqr(pos)>64||!safeLanding(p,pos)){message(p,"ring_unavailable");return false;}
        p.teleportTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5);motion(p,Vec3.ZERO);p.resetFallDistance();return true;
    }
    private static boolean point(ServerPlayer p){
        if(!inAgartha(p)){message(p,"need_agartha");return false;}
        int seen=data(p).getIntOr("visited",0);FrontierGuide.Destination best=null;double distance=Double.MAX_VALUE;
        for(var d:DESTINATIONS){
            if((seen&(1<<d.ordinal()))!=0)continue;
            double dx=p.getX()-d.x(),dz=p.getZ()-d.z(),s=dx*dx+dz*dz;
            if(s<distance){distance=s;best=d;}
        }
        if(best==null){message(p,"all_discovered");return false;}
        return FrontierGuide.point(p,best)>0;
    }
    private static boolean hourglass(ServerPlayer p){
        List<Mob> targets=hostiles(p,5.5,8,false,null);
        if(targets.isEmpty()){message(p,"no_target");return false;}
        for(Mob m:targets)m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,80,2),p);
        p.level().sendParticles(ParticleTypes.END_ROD,p.getX(),p.getY()+0.6,p.getZ(),18,1.3,0.5,1.3,0.02);
        message(p,"hourglass",targets.size());return true;
    }
    private static boolean reveal(ServerPlayer p){
        if(!inAgartha(p)){message(p,"need_agartha");return false;}
        BlockPos origin=p.blockPosition(),best=null;double nearest=Double.MAX_VALUE;
        for(BlockPos pos:BlockPos.betweenClosed(origin.offset(-6,-3,-6),origin.offset(6,3,6))){
            if(!p.level().hasChunkAt(pos))continue;
            if(!p.level().getBlockState(pos).is(AgarthaBlocks.RUNIC_TILE.get())&&!Archive.isScreen(p.level(),pos))continue;
            double dist=pos.getCenter().distanceToSqr(p.position());
            if(dist<nearest){nearest=dist;best=pos.immutable();}
        }
        if(best==null){message(p,"no_target");return false;}
        p.level().sendParticles(p,ParticleTypes.END_ROD,false,false,best.getX()+0.5,best.getY()+0.7,best.getZ()+0.5,18,0.25,0.5,0.25,0.02);
        message(p,"rune",best.getX(),best.getY(),best.getZ());return true;
    }

    public static final class PlatformBlock extends Block {
        public static final MapCodec<PlatformBlock> CODEC=simpleCodec(PlatformBlock::new);
        public PlatformBlock(BlockBehaviour.Properties p){super(p);}
        @Override protected MapCodec<? extends Block> codec(){return CODEC;}
        @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
            if(level.getBlockState(pos).is(this))level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }
    }
    public static final class PocketLightBlock extends Block {
        public static final MapCodec<PocketLightBlock> CODEC=simpleCodec(PocketLightBlock::new);
        public PocketLightBlock(BlockBehaviour.Properties p){super(p);}
        @Override protected MapCodec<? extends Block> codec(){return CODEC;}
        @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
        @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
            if(level.getBlockState(pos).is(this))level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }
    }
}
