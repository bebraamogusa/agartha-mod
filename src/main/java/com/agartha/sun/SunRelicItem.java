package com.agartha.sun;

import com.agartha.lower.LowerAgartha;
import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class SunRelicItem extends Item {
    public enum Kind { CROWN,OATH }
    private final Kind kind;
    SunRelicItem(Properties p,Kind kind){super(p);this.kind=kind;}
    @Override public InteractionResult use(Level l,Player player,InteractionHand hand){
        if(hand!=InteractionHand.MAIN_HAND||player.isSpectator()||!player.isAlive()||!(l.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            ||l.dimension().equals(LowerAgartha.LOWER_LEVEL)||l.dimension().equals(SunArena.LEVEL)))return InteractionResult.FAIL;
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        String key=kind==Kind.CROWN?"sun_relic_crown":"sun_relic_oath";
        long now=p.level().getServer().overworld().getGameTime();
        if(now<p.getPersistentData().getLongOr(key,0)){
            p.sendSystemMessage(Component.translatable("sun.agartha.relic_wait"),true);return InteractionResult.FAIL;
        }
        int cooldown;
        if(kind==Kind.CROWN){
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,200,1));
            p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,200,1));cooldown=1200;
            p.level().sendParticles(ParticleTypes.END_ROD,p.getX(),p.getY()+1,p.getZ(),28,1,.8,1,.035);
        }else{
            var box=p.getBoundingBox().inflate(6,3,6);
            if(!SunArena.loadedBox(p.level(),box))return InteractionResult.FAIL;
            var mobs=p.level().getEntitiesOfClass(Monster.class,box,m->m.isAlive()&&!(m instanceof SunBoss)&&!m.isAlliedTo(p)&&p.hasLineOfSight(m)&&m.distanceToSqr(p)<=36);
            if(mobs.isEmpty())return InteractionResult.FAIL;
            for(var m:mobs.stream().limit(12).toList()){
                m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,120,3));
                m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,120,0));
                m.setTicksFrozen(Math.max(m.getTicksFrozen(),80));
            }
            p.level().sendParticles(ParticleTypes.SNOWFLAKE,p.getX(),p.getY()+.7,p.getZ(),28,2,.5,2,.025);cooldown=360;
        }
        p.getPersistentData().putLong(key,now+cooldown);p.getCooldowns().addCooldown(p.getItemInHand(hand),cooldown);
        p.level().playSound(null,p.blockPosition(),SoundEvents.BEACON_POWER_SELECT,SoundSource.PLAYERS,.75F,1.15F);
        return InteractionResult.SUCCESS;
    }
}
