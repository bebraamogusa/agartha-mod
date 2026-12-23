package com.agartha.lower;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CorruptedGuardian extends LowerMonster {
    public CorruptedGuardian(EntityType<? extends CorruptedGuardian> type,Level level){super(type,level);}
    @Override protected void combatTick(ServerLevel server){
        boolean shield=tickCount%100<55;
        special(shield);
        if(shield&&tickCount%16==0){
            Vec3 v=getLookAngle();
            server.sendParticles(ParticleTypes.END_ROD,getX()+v.x*.65,getY()+1.4,getZ()+v.z*.65,2,.14,.27,.14,.01);
        }
    }
    public boolean facing(Vec3 origin){
        if(origin==null)return false;
        Vec3 v=origin.subtract(position()); Vec3 look=getLookAngle();
        Vec3 a=new Vec3(v.x,0,v.z), b=new Vec3(look.x,0,look.z);
        return a.lengthSqr()>0.0001 && b.lengthSqr()>0.0001 && a.normalize().dot(b.normalize())>.50;
    }
    @Override public boolean hurtServer(ServerLevel server,DamageSource source,float damage){
        if(specialActive() && !source.is(DamageTypeTags.BYPASSES_ARMOR) && source.getEntity() instanceof Player p
            && facing(source.getSourcePosition())){
            server.playSound(null,blockPosition(),SoundEvents.SHIELD_BLOCK.value(),SoundSource.HOSTILE,.75F,.75F);
            server.sendParticles(ParticleTypes.CRIT,getX(),getY()+1.4,getZ(),8,.35,.5,.35,.07);
            if(source.getDirectEntity()==p && distanceToSqr(p)<16 && !p.isCreative())
                p.hurtServer(server,damageSources().mobAttack(this),Math.min(3F,damage*.3F));
            return super.hurtServer(server,source,damage*.25F);
        }
        return super.hurtServer(server,source,damage);
    }
}
