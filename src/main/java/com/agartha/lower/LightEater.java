package com.agartha.lower;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Suppresses perceived nearby light by Darkness; never edits a player's lamp/torch block or light engine. */
public final class LightEater extends LowerMonster {
    public LightEater(EntityType<? extends LightEater> type,Level level){super(type,level);}
    @Override protected void combatTick(ServerLevel server){
        int cycle=Math.floorMod(tickCount,120);
        boolean pulse=cycle>=50&&cycle<85 && getTarget()!=null;
        special(pulse);
        if(pulse&&tickCount%7==0)
            server.sendParticles(ParticleTypes.SMOKE,getX(),getY()+1.15,getZ(),4,.5,.5,.5,.025);
        if(pulse&&cycle==57){
            for(Player p:server.getEntitiesOfClass(Player.class,getBoundingBox().inflate(7),p->p.isAlive()&&!p.isSpectator()&&!p.isCreative())){
                if(distanceToSqr(p)<=49&&hasLineOfSight(p))
                    p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,70,0,false,false,true),this);
            }
        }
    }
}
