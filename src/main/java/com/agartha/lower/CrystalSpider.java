package com.agartha.lower;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Temporary, telegraphed trap on a target's last ground tile, without placing ice into builds. */
public final class CrystalSpider extends LowerMonster {
    private BlockPos trap;
    private int delay;
    private int cooldown=30;
    public CrystalSpider(EntityType<? extends CrystalSpider> type,Level level){super(type,level);}
    @Override protected void combatTick(ServerLevel server){
        if(cooldown>0)cooldown--;
        if(trap==null && cooldown==0 && getTarget() instanceof Player p && distanceToSqr(p)<64&&hasLineOfSight(p)){
            BlockPos pos=p.blockPosition();
            if(p.onGround()&&server.hasChunkAt(pos)&&server.isPositionEntityTicking(pos)){
                trap=pos;delay=22;cooldown=110;special(true);
            }
        }
        if(trap==null){special(false);return;}
        if(!server.hasChunkAt(trap) || trap.distSqr(blockPosition())>144){trap=null;special(false);return;}
        Vec3 c=trap.getCenter();
        if(delay%4==0) server.sendParticles(ParticleTypes.SNOWFLAKE,c.x,c.y-.32,c.z,12,.8,.08,.8,.02);
        if(--delay<=0){
            AABB box=new AABB(trap).inflate(.85,.2,.85);
            for(Player p:server.getEntitiesOfClass(Player.class,box,p->p.isAlive()&&!p.isSpectator()&&!p.isCreative()))
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,74,2,false,true,true),this);
            server.sendParticles(ParticleTypes.SNOWFLAKE,c.x,c.y,c.z,18,.9,.25,.9,.05);
            trap=null;special(false);
        }
    }
}
