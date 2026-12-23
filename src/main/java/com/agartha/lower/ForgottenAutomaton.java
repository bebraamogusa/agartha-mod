package com.agartha.lower;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ForgottenAutomaton extends LowerMonster {
    private boolean awakened;
    public ForgottenAutomaton(EntityType<? extends ForgottenAutomaton> type,Level level){super(type,level);setNoAi(true);}
    public boolean awakened(){return awakened;}
    public void awaken(){
        if(awakened)return;
        awakened=true;setNoAi(false);special(true);
    }
    @Override protected void combatTick(ServerLevel server){
        if(!awakened && tickCount%10==0){
            Player p=server.getNearestPlayer(this,7.0);
            if((p!=null&&p.isAlive()&&!p.isSpectator()&&!p.isCreative()&&hasLineOfSight(p))||getTarget()!=null){
                awaken();
                server.sendParticles(ParticleTypes.END_ROD,getX(),getY()+1.2,getZ(),12,.35,.65,.35,.035);
            }
        }
        special(awakened);
    }
    @Override public boolean hurtServer(ServerLevel server,net.minecraft.world.damagesource.DamageSource damage,float amount){
        boolean hit=super.hurtServer(server,damage,amount);
        if(hit)awaken();
        return hit;
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);out.putBoolean("agartha_awakened",awakened);}
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);awakened=in.getBooleanOr("agartha_awakened",false);setNoAi(!awakened);special(awakened);
    }
}
