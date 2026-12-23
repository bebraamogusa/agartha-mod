package com.agartha.ecosystem;

import com.agartha.teleport.AgarthaTeleport;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Follows real, existing city caches; it neither creates nor refills loot. */
public final class PolarFox extends FaunaMob {
    // The existing CityPiece creates these terrace chests. Check the actual block before guiding.
    private static final BlockPos WEST_CACHE=new BlockPos(-11,89,220);
    private static final BlockPos EAST_CACHE=new BlockPos(11,89,220);
    private static final Direction[] SIDES={Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST};
    private Path guidePath;
    private BlockPos cache;
    private ServerPlayer visitor;
    private long nextGuide, nextAttempt, guideUntil;
    private boolean started;

    public PolarFox(EntityType<? extends PolarFox> type,Level level) { super(type,level); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new PanicGoal(this,1.25));
        goalSelector.addGoal(2,new GuideGoal());
        goalSelector.addGoal(3,new MoveTowardsRestrictionGoal(this,.85));
        goalSelector.addGoal(4,new LookAtPlayerGoal(this,Player.class,7));
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.76));
        goalSelector.addGoal(6,new RandomLookAroundGoal(this));
    }

    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(hand!=InteractionHand.MAIN_HAND || !player.getItemInHand(hand).is(Items.SWEET_BERRIES) ||
            !level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) return InteractionResult.PASS;
        if(player instanceof ServerPlayer p && !p.isSpectator() && p.isAlive() && distanceToSqr(p)<=36) {
            ServerLevel server=p.level();
            long now=server.getGameTime();
            if(guidePath!=null || now<nextGuide || now<nextAttempt) {
                tell(p,"wait");
            } else {
                nextAttempt=now+40;
                if(findGuide(server)) {
                    visitor=p;
                    guideUntil=now+60; // a pending, preempted goal must not hold an old player reference
                } else tell(p,"missing");
            }
        }
        return InteractionResult.SUCCESS;
    }

    private boolean findGuide(ServerLevel level) {
        BlockPos first=getX()<0 ? WEST_CACHE : EAST_CACHE;
        BlockPos second=first.equals(WEST_CACHE) ? EAST_CACHE : WEST_CACHE;
        int attempts=0;
        BlockPos frontier=com.agartha.worldgen.FrontierRegion.at(getBlockX(),getBlockZ())
            ==com.agartha.worldgen.FrontierRegion.SILVER_FOREST ? FrontierWildlife.forestCache(level) : null;
        BlockPos[] candidates=frontier==null ? new BlockPos[]{first,second} : new BlockPos[]{frontier,first,second};
        for(BlockPos candidate:candidates) {
            if(candidate.distToCenterSqr(position())>24*24 ||
                !AgarthaFauna.loaded(level,candidate.getX(),candidate.getZ()) ||
                !level.getBlockState(candidate).is(Blocks.CHEST)) continue;
            for(Direction side:SIDES) {
                BlockPos goal=candidate.relative(side);
                if(!AgarthaFauna.safeFloor(level,goal)) continue;
                if(attempts++>=4) return false;
                Path path=getNavigation().createPath(goal,0,24);
                if(path!=null && path.canReach()) {
                    guidePath=path; cache=candidate; return true;
                }
            }
        }
        return false;
    }

    private void tell(ServerPlayer p,String key) {
        p.sendSystemMessage(Component.translatable("fauna.agartha.fox."+key),true);
    }
    private boolean visitorReady() {
        return visitor!=null && visitor.isAlive() && !visitor.isRemoved() && visitor.level()==level()
            && !visitor.isSpectator();
    }

    @Override public void tick() {
        super.tick();
        if(!level().isClientSide() && guidePath!=null && !started &&
            (!visitorReady() || level().getGameTime()>guideUntil)) clearGuide();
    }

    private void clearGuide() {
        guidePath=null; cache=null; visitor=null; started=false; guideUntil=0;
    }
    private final class GuideGoal extends Goal {
        GuideGoal(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse() {
            return guidePath!=null && visitorReady() && level().getGameTime()<=guideUntil;
        }
        @Override public void start() {
            if(!visitorReady() || distanceToSqr(visitor)>64 ||
                !visitor.getMainHandItem().is(Items.SWEET_BERRIES) || !getNavigation().moveTo(guidePath,1.0)) {
                clearGuide(); return;
            }
            started=true;
            if(!visitor.isCreative()) visitor.getMainHandItem().shrink(1);
            nextGuide=level().getGameTime()+600;
            guideUntil=level().getGameTime()+360;
            tell(visitor,"known");
        }
        @Override public boolean canContinueToUse() {
            return started && visitorReady() && distanceToSqr(visitor)<48*48 &&
                level().getGameTime()<guideUntil && !getNavigation().isDone();
        }
        @Override public void stop() {
            if(started && visitorReady() && cache!=null && level() instanceof ServerLevel server &&
                cache.distToCenterSqr(position())<9 &&
                AgarthaFauna.loaded(server,cache.getX(),cache.getZ()) && server.getBlockState(cache).is(Blocks.CHEST)) {
                tell(visitor,"arrived");
                server.sendParticles(ParticleTypes.END_ROD,cache.getX()+.5,cache.getY()+1.0,cache.getZ()+.5,12,.25,.3,.25,.01);
            }
            getNavigation().stop();
            clearGuide();
        }
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putLong("agartha_next_guide",nextGuide);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        nextGuide=in.getLongOr("agartha_next_guide",0);
        clearGuide();
    }
}

