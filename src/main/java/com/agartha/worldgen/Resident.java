package com.agartha.worldgen;

import com.agartha.Agartha;
import com.agartha.registry.AgarthaItems;
import com.agartha.teleport.AgarthaTeleport;
import java.util.EnumSet;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Resident extends PathfinderMob implements Merchant {
    private Player customer;
    private MerchantOffers stock;
    private long nextDelivery;
    private int stockSchema;
    /** A deliberate, persisted work stand (null for legacy/summoned residents). */
    private BlockPos workPosition;

    @Override public Player getTradingPlayer() { return customer; }
    @Override public void setTradingPlayer(Player player) { customer=player; }
    @Override public boolean isClientSide() { return level().isClientSide(); }
    @Override public boolean stillValid(Player player) {
        return player==customer && isAlive() && player.isAlive() && player.level()==level()
            && distanceToSqr(player)<=36
            && (!(player instanceof ServerPlayer visitor) || ResidentEconomy.canTrade(visitor,roleId()));
    }
    @Override public boolean showProgressBar() { return false; }
    @Override public boolean canRestock() { return true; }
    @Override public int getVillagerXp() { return 0; }
    @Override public void overrideXp(int ignored) {}
    @Override public void overrideOffers(MerchantOffers offers) { if (isClientSide()) stock=offers; }
    @Override public void notifyTradeUpdated(ItemStack stack) {}
    @Override public net.minecraft.sounds.SoundEvent getNotifyTradeSound() { return SoundEvents.AMETHYST_BLOCK_RESONATE; }
    @Override public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        if (customer instanceof ServerPlayer player) {
            Hearth.trade(player); // Keep the original chapter I trade credit.
            ResidentEconomy.onTrade(player,roleId(),offer);
        }
    }
    @Override public MerchantOffers getOffers() {
        if (stock==null) {
            stock=new MerchantOffers();
            // The original three quest-facing occupations retain their full stock.
            if (isOriginalRole()) {
                stock.add(new MerchantOffer(new ItemCost(Items.SNOWBALL,8),new ItemStack(Items.SWEET_BERRIES,4),5,0,0));
                if (getType()==GUIDE.get()) {
                    stock.add(new MerchantOffer(new ItemCost(Items.IRON_INGOT,3),new ItemStack(Items.COMPASS),3,0,0));
                    stock.add(new MerchantOffer(new ItemCost(Items.EMERALD),new ItemStack(Items.TORCH,16),8,0,0));
                    stock.add(new MerchantOffer(new ItemCost(Items.LEATHER,3),new ItemStack(Items.LEATHER_BOOTS),3,0,0));
                } else if (getType()==HEALER.get()) {
                    stock.add(new MerchantOffer(new ItemCost(Items.SWEET_BERRIES,4),new ItemStack(Items.HONEY_BOTTLE),6,0,0));
                    stock.add(new MerchantOffer(new ItemCost(Items.EMERALD),new ItemStack(Items.BREAD,5),6,0,0));
                    stock.add(new MerchantOffer(new ItemCost(Items.GOLD_INGOT,5),new ItemStack(Items.GOLDEN_CARROT,3),4,0,0));
                } else {
                    stock.add(new MerchantOffer(new ItemCost(Items.EMERALD,2),new ItemStack(Items.AMETHYST_SHARD,2),4,0,0));
                    stock.add(new MerchantOffer(new ItemCost(Items.AMETHYST_SHARD,3),new ItemStack(Items.SPYGLASS),2,0,0));
                    stock.add(new MerchantOffer(new ItemCost(Items.PAPER,8),new ItemStack(Items.BOOK),5,0,0));
                }
            }
            nextDelivery=level().getGameTime()+6000;
        }
        // Merge once per server stock schema, preserving every legacy offer/use.
        if (!isClientSide() && stockSchema<ResidentEconomy.STOCK_VERSION) {
            ResidentEconomy.mergeOffers(stock,roleId());
            stockSchema=ResidentEconomy.STOCK_VERSION;
        }
        return stock;
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (stock!=null) {
            out.store("agartha_stock",MerchantOffers.CODEC,stock);
            out.putLong("agartha_delivery",nextDelivery);
            out.putInt("agartha_stock_schema",stockSchema);
        }
        if (workPosition!=null) out.store("agartha_work",BlockPos.CODEC,workPosition);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        stock=in.read("agartha_stock",MerchantOffers.CODEC).orElse(null);
        nextDelivery=in.getLongOr("agartha_delivery",0);
        stockSchema=stock==null ? 0 : in.getIntOr("agartha_stock_schema",0);
        workPosition=hasHome() ? in.read("agartha_work",BlockPos.CODEC).filter(this::isWithinHome).orElse(null) : null;
    }
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Agartha.MODID);
    public static final Supplier<EntityType<Resident>> GUIDE = type("guide");
    public static final Supplier<EntityType<Resident>> HEALER = type("healer");
    public static final Supplier<EntityType<Resident>> SEER = type("seer");
    public static final Supplier<EntityType<Resident>> SMITH = type("smith");
    public static final Supplier<EntityType<Resident>> ARCHIVIST = type("archivist");
    public static final Supplier<EntityType<Resident>> GARDENER = type("gardener");
    public static final Supplier<EntityType<Resident>> GUARD = type("guard");
    public static final Supplier<EntityType<Resident>> ASTRONOMER = type("astronomer");
    public static final Supplier<EntityType<Resident>> ALCHEMIST = type("alchemist");
    public static final Supplier<EntityType<Resident>> TRADER = type("trader");

    private static Supplier<EntityType<Resident>> type(String name) {
        return TYPES.register(name, () -> EntityType.Builder.<Resident>of(Resident::new, MobCategory.CREATURE)
            .sized(.6F, 1.9F).clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("agartha",name))));
    }

    public static void attributes(EntityAttributeCreationEvent event) {
        var stats = Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED,.26)
            .add(Attributes.MAX_HEALTH,32).add(Attributes.FOLLOW_RANGE,24).build();
        event.put(GUIDE.get(),stats);
        event.put(HEALER.get(),stats);
        event.put(SEER.get(),stats);
        event.put(SMITH.get(),stats);
        event.put(ARCHIVIST.get(),stats);
        event.put(GARDENER.get(),stats);
        event.put(ASTRONOMER.get(),stats);
        event.put(ALCHEMIST.get(),stats);
        event.put(TRADER.get(),stats);
        event.put(GUARD.get(),Mob.createMobAttributes()
            .add(Attributes.MOVEMENT_SPEED,.26).add(Attributes.MAX_HEALTH,40)
            .add(Attributes.FOLLOW_RANGE,16).add(Attributes.ATTACK_DAMAGE,5).build());
    }

    /** The entity registry ID is the stable role, including in an older save. */
    public String roleId() {
        var key=BuiltInRegistries.ENTITY_TYPE.getKey(getType());
        return key==null ? "resident" : key.getPath();
    }

    private boolean isOriginalRole() {
        return getType()==GUIDE.get() || getType()==HEALER.get() || getType()==SEER.get();
    }

    /** Called once by LivingCity before adding a new profession to the world. */
    public void initializeProfession(BlockPos home,BlockPos work) {
        if (isOriginalRole() || home.distSqr(work)>=22*22)
            throw new IllegalArgumentException("Invalid profession assignment");
        setHomeTo(home.immutable(),22);
        workPosition=work.immutable();
    }

    public BlockPos workPosition() { return workPosition; }

    private Resident(EntityType<? extends Resident> type, Level level) {
        super(type,level);
        setPersistenceRequired();
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        if ("guard".equals(roleId())) {
            // Only hostile mobs in the guard's own home radius; never players or residents.
            goalSelector.addGoal(1,new MeleeAttackGoal(this,1.05,true) {
                @Override public boolean canUse() {
                    return validGuardTarget(Resident.this.getTarget()) && super.canUse();
                }
                @Override public boolean canContinueToUse() {
                    return validGuardTarget(Resident.this.getTarget()) && super.canContinueToUse();
                }
            });
            targetSelector.addGoal(1,new NearestAttackableTargetGoal<Monster>(
                    this,Monster.class,10,true,true,(target,server)->validGuardTarget(target)) {
                @Override public boolean canContinueToUse() {
                    return validGuardTarget(Resident.this.getTarget()) && super.canContinueToUse();
                }
            });
        } else {
            goalSelector.addGoal(1,new PanicGoal(this,1.3));
        }
        goalSelector.addGoal(2,new DutyGoal());
        goalSelector.addGoal(2,new MoveTowardsRestrictionGoal(this,1.0));
        goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,6F,.25F));
        goalSelector.addGoal(4,new WaterAvoidingRandomStrollGoal(this,.72));
        goalSelector.addGoal(5,new LookAtPlayerGoal(this,Resident.class,7F));
        goalSelector.addGoal(6,new RandomLookAroundGoal(this));
    }

    private boolean validGuardTarget(LivingEntity target) {
        return hasHome() && target instanceof Monster && target.isAlive()
            && target.level()==level() && isWithinHome(target.blockPosition())
            && level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL);
    }

    private long shiftOffset() { return Math.floorMod(getUUID().hashCode(),300); }

    private boolean workShift(ServerLevel server) {
        long day=Math.floorMod(server.getOverworldClockTime(),24000L);
        return day>=1000+shiftOffset() && day<12000+shiftOffset();
    }

    /** A real clock/cycle report, not a forecast of unimplemented events. */
    private void showAstronomy(ServerPlayer visitor) {
        ServerLevel server=visitor.level();
        long day=Math.floorMod(server.getOverworldClockTime(),24000L);
        long begin=1000+shiftOffset(), end=12000+shiftOffset();
        boolean working=workShift(server);
        long remaining=working ? end-day : day<begin ? begin-day : 24000L-day+begin;
        visitor.sendSystemMessage(Component.translatable("talk.agartha.astronomer.clock",
            day,Component.translatable(working ? "talk.agartha.shift.work" : "talk.agartha.shift.rest"),remaining),false);
    }

    /** The overworld clock drives a normal schedule even under Agartha's custom sky. */
    public BlockPos plannedDutyTarget(ServerLevel server) {
        if (workPosition==null || !hasHome() || !isWithinHome(workPosition)
                || !server.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) return null;
        if (com.agartha.sun.SunEvents.polarStorm(server,getHomePosition())) return getHomePosition();
        if (!workShift(server)) return getHomePosition();
        if ("guard".equals(roleId()) && Math.floorMod(server.getOverworldClockTime(),800L)>=400L)
            return workPosition.offset(4,0,0);
        return workPosition;
    }

    private boolean safeDutyTarget(ServerLevel server,BlockPos target) {
        return target!=null && isWithinHome(target) && server.hasChunkAt(target)
            && server.isEmptyBlock(target) && server.isEmptyBlock(target.above())
            && server.getBlockState(target.below()).isSolidRender();
    }

    private boolean atDutyTarget(BlockPos target) {
        return target!=null && target.distToCenterSqr(position())<=3.0;
    }

    /**
     * Owns MOVE while working/resting. Missing, blocked or unreachable waypoints
     * cause bounded retries and normal bounded wandering, not a teleport or a chunk ticket.
     */
    private final class DutyGoal extends Goal {
        private BlockPos target;
        private Path path;
        private long nextAttempt;

        DutyGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        private boolean eligible() {
            return workPosition!=null && isAlive() && !isNoAi() && !isPanicking()
                && customer==null && getTarget()==null && level() instanceof ServerLevel;
        }

        @Override public boolean canUse() {
            if (!eligible() || !(level() instanceof ServerLevel server)) return false;
            long time=server.getGameTime();
            if (time<nextAttempt) return false;
            nextAttempt=time+60+Math.floorMod(getId(),20);
            target=plannedDutyTarget(server);
            path=null;
            if (!safeDutyTarget(server,target)) return false;
            if (atDutyTarget(target)) return true;
            path=getNavigation().createPath(target,1);
            return path!=null && path.canReach();
        }

        @Override public void start() {
            if (path==null) getNavigation().stop();
            else getNavigation().moveTo(path,.82);
        }

        @Override public boolean canContinueToUse() {
            if (!eligible() || !(level() instanceof ServerLevel server)) return false;
            return target!=null && target.equals(plannedDutyTarget(server)) && safeDutyTarget(server,target)
                && (atDutyTarget(target) || !getNavigation().isDone());
        }

        @Override public void stop() {
            getNavigation().stop();
            target=null;
            path=null;
        }
    }

    private void showDutyWork(ServerLevel server) {
        if ((tickCount+getId())%160!=0 || !workShift(server) || !atDutyTarget(workPosition)
                || isPanicking() || getTarget()!=null || !safeDutyTarget(server,workPosition)) return;
        // A brief, role-specific visible activity; no block edits or global resource grants.
        var particles=switch(roleId()) {
            case "smith" -> ParticleTypes.CRIT;
            case "archivist" -> ParticleTypes.ENCHANT;
            case "gardener" -> ParticleTypes.COMPOSTER;
            case "astronomer" -> ParticleTypes.END_ROD;
            case "alchemist" -> ParticleTypes.WHITE_SMOKE;
            case "trader" -> ParticleTypes.HAPPY_VILLAGER;
            default -> null;
        };
        if (particles!=null) {
            swing(InteractionHand.MAIN_HAND);
            server.sendParticles(particles,getX(),getY()+1.15,getZ(),3,.2,.2,.2,.025);
        }
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive() || isNoAi()) return;
        if (customer!=null) {
            if (!stillValid(customer) || customer.isRemoved() || !(customer.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu))
                customer=null;
            else {
                getNavigation().stop();
                getLookControl().setLookAt(customer,30,30);
                return;
            }
        }
        if (stock!=null && server.getGameTime()>=nextDelivery) {
            stock.forEach(MerchantOffer::resetUses);
            nextDelivery=server.getGameTime()+6000;
        }
        if ((tickCount+getId())%80==0 && getType()==HEALER.get()) {
            for (Resident patient : server.getEntitiesOfClass(Resident.class,getBoundingBox().inflate(7))) {
                if (!patient.isAlive() || patient.getHealth()>=patient.getMaxHealth()) continue;
                patient.heal(3);
                server.sendParticles(ParticleTypes.HEART,patient.getX(),patient.getY()+2,patient.getZ(),2,.2,.1,.2,0);
                getLookControl().setLookAt(patient,30,30);
                break;
            }
        }
        // New professions use their own MOVE goal; never let legacy circuits overwrite it.
        if (!isOriginalRole()) {
            if (workPosition!=null && server.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL))
                showDutyWork(server);
            return;
        }
        // Alternating circuits at the twin houses, even without a visitor.
        BlockPos home=getHomePosition();
        if ((home.getZ()==118 || home.getZ()==146) && legacyCircuitTick(80) && !isPanicking()) {
            int phase=(int)((server.getGameTime()/600+Math.abs(home.getX())/16)%4);
            int lane=home.getZ()==118 ? 128 : 136;
            int targetZ=switch(phase) {case 1 -> lane; case 2 -> 132; default -> home.getZ();};
            legacyMoveTo(home.getX(),targetZ,.8);
        }
        if (home.getZ()==49 && Math.abs(home.getX())<=2 && legacyCircuitTick(100) && !isPanicking()) {
            int stage=(int)(server.getGameTime()/200%6);
            int z=49-14*Math.min(stage,6-stage);
            legacyMoveTo(home.getX(),z,.8);
        }
        if (home.getZ()==32 && Math.abs(home.getX())==13 && legacyCircuitTick(220) && !isPanicking()) {
            int x=legacyCircuitTick(440) ? home.getX() : Integer.signum(home.getX())*6;
            legacyMoveTo(x,30,.85);
        }
    }

    // Preserve clock routes and frequencies, but do not synchronize every household's
    // path request on the same entity-age tick. The UUID phase survives save/reload.
    private boolean legacyCircuitTick(int period) {
        return Math.floorMod((long)tickCount+getUUID().hashCode(),period)==0;
    }

    private void legacyMoveTo(int x,int z,double speed) {
        // A completed route to the exact current block need not restart a path search.
        if (getNavigation().isDone() && getBlockX()==x && getBlockY()==89 && getBlockZ()==z) return;
        getNavigation().moveTo(x+.5,89,z+.5,speed);
    }

    private boolean service(ServerPlayer player, boolean guide, boolean healer) {
        var held=player.getMainHandItem();
        if (guide && held.is(Items.COMPASS)) {
            // Point to the next landmark without loading its chunk.
            int z=player.getBlockZ();
            BlockPos point=z>120 ? new BlockPos(0,89,115) : z>72 ? new BlockPos(20,89,72) :
                z>35 ? new BlockPos(0,89,30) : z> -45 ? new BlockPos(0,89,-47) : new BlockPos(0,89,-90);
            var origin=player.position().add(0,.35,0);
            var dir=point.getCenter().subtract(origin).normalize();
            for(int i=1;i<=16;i++) {
                var p=origin.add(dir.scale(.55*i));
                player.level().sendParticles(player,ParticleTypes.END_ROD,false,false,p.x,p.y,p.z,1,.04,.04,.04,0);
            }
            player.sendSystemMessage(Component.translatable("talk.agartha.route",point.getX(),point.getZ()),true);
            return true;
        }
        if (healer && held.is(Items.SWEET_BERRIES)) {
            if (held.getCount()<4) {
                player.sendSystemMessage(Component.translatable("talk.agartha.price"),true);
                return true;
            }
            if (!player.isCreative()) held.shrink(4);
            var reward=new ItemStack(Items.HONEY_BOTTLE);
            if (!player.getInventory().add(reward)) player.drop(reward,false);
            player.sendSystemMessage(Component.translatable("talk.agartha.honey"),true);
            return true;
        }
        if (!guide && !healer && held.is(Items.AMETHYST_SHARD)) {
            int count=0;
            for (Resident resident : player.level().getEntitiesOfClass(Resident.class,getBoundingBox().inflate(48))) {
                if (resident==this || !resident.isAlive()) continue;
                resident.addEffect(new MobEffectInstance(MobEffects.GLOWING,300,0,false,false));
                count++;
            }
            player.sendSystemMessage(Component.translatable("talk.agartha.sight",count),true);
            return true;
        }
        return false;
    }

    /** Preserve old dialogue/services; holding a known supply opens the matching market.
     * Ordinary berry use remains the direct honey service. Crouch with berries to
     * access the actual gardener contract (and merchant honey offer) instead. */
    public static boolean marketIntent(ItemStack held, String role, boolean crouching) {
        if (held.is(Items.EMERALD) || held.is(Items.SNOWBALL)
                || held.is(AgarthaItems.AGARTHAN_COIN.get())) return true;
        return switch (role) {
            case "guide" -> held.is(Items.IRON_INGOT) || held.is(Items.LEATHER) || held.is(Items.COPPER_INGOT);
            case "healer" -> held.is(Items.GOLD_INGOT) || crouching && held.is(Items.SWEET_BERRIES);
            case "seer" -> held.is(Items.PAPER);
            default -> false;
        };
    }

    private void openMarket(ServerPlayer visitor) {
        if (!ResidentEconomy.canTrade(visitor,roleId())) {
            ResidentEconomy.showLocked(visitor,roleId());
            return;
        }
        if (customer==null && distanceToSqr(visitor)<=36) {
            customer=visitor;
            openTradingScreen(visitor,getDisplayName(),1);
            if (!(visitor.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu)) customer=null;
        } else visitor.sendSystemMessage(Component.translatable("hearth.agartha.busy"),true);
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer visitor && !player.isSpectator()) {
            getNavigation().stop();
            getLookControl().setLookAt(player,30,30);
            boolean guide = getType() == GUIDE.get(), healer = getType() == HEALER.get();
            String role = roleId();
            if (!isOriginalRole()) {
                if ("archivist".equals(role) && player.isShiftKeyDown()) {
                    Archive.read(visitor); // Read existing clues only, no criteria awarded.
                    ResidentEconomy.showReputation(visitor);
                } else if ("astronomer".equals(role) && (player.isShiftKeyDown()
                        || player.getMainHandItem().is(Items.CLOCK))) {
                    showAstronomy(visitor);
                    if (player.isShiftKeyDown()) ResidentEconomy.showReputation(visitor);
                } else if ("guard".equals(role) || player.isShiftKeyDown()) {
                    visitor.sendSystemMessage(Component.translatable("talk.agartha."+role), !player.isShiftKeyDown());
                    if (player.isShiftKeyDown()) ResidentEconomy.showReputation(visitor);
                } else openMarket(visitor);
                return InteractionResult.SUCCESS;
            }
            if (marketIntent(visitor.getMainHandItem(), role, visitor.isShiftKeyDown())) {
                openMarket(visitor);
                return InteractionResult.SUCCESS;
            }
            if (healer && player.getMainHandItem().is(Items.HONEY_BOTTLE)) {
                Hearth.gift(visitor);
                return InteractionResult.SUCCESS;
            }
            if (service(visitor,guide,healer)) return InteractionResult.SUCCESS;
            if (!guide && !healer && player.isShiftKeyDown()) {
                Archive.read(visitor);
                return InteractionResult.SUCCESS;
            }
            var effect = guide ? MobEffects.SPEED : healer ? MobEffects.REGENERATION : MobEffects.NIGHT_VISION;
            boolean ready = !player.hasEffect(effect);
            visitor.sendSystemMessage(Component.translatable("talk.agartha."+role+
                (ready ? "" : player.isShiftKeyDown() ? ".hint" : ".service")),true);
            if (ready) {
                visitor.addEffect(new MobEffectInstance(effect,healer ? 200 : 1800,0,false,false,true));
                visitor.level().sendParticles(ParticleTypes.END_ROD,getX(),getY()+1.35,getZ(),14,.4,.25,.4,.015);
                visitor.level().playSound(null,blockPosition(),SoundEvents.AMETHYST_BLOCK_RESONATE,
                    SoundSource.NEUTRAL,.45F,guide ? 1.2F : healer ? 1F : .8F);
                swing(hand);
            }
        }
        return InteractionResult.SUCCESS;
    }

    // Only during structure generation. Loading an existing chunk never creates a replacement.
    static void settle(WorldGenLevel level, BoundingBox clip, int x, int z, Supplier<EntityType<Resident>> type) {
        var pos = new BlockPos(x,Citadel.FLOOR+1,z);
        if (!clip.isInside(pos) || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())
                || !level.getBlockState(pos.below()).isSolidRender()) return;
        var mob = type.get().create(level.getLevel(),EntitySpawnReason.STRUCTURE);
        if (mob == null) return;
        mob.snapTo(pos,0,0);
        mob.setHomeTo(pos,z==49 ? 48 : z==118 || z==146 ? 18 : 9);
        level.addFreshEntity(mob);
    }
}
