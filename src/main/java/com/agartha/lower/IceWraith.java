package com.agartha.lower;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Telegraphed fade, with genuine weather hook for the later world-event layer. */
public final class IceWraith extends LowerMonster {
    public IceWraith(EntityType<? extends IceWraith> type,Level level){super(type,level);}
    @Override protected void combatTick(ServerLevel server){
        boolean cold=server.isRaining()||server.isThundering()||LowerMobs.storm(server,blockPosition());
        int cycle=Math.floorMod(tickCount, cold?95:145);
        boolean fade=cycle>=60 && cycle<(cold?87:74);
        special(fade||cycle>=52&&cycle<60);setInvisible(fade);
        if((fade||cycle>=52&&cycle<60) && tickCount%5==0)
            server.sendParticles(ParticleTypes.SNOWFLAKE,getX(),getY()+.8,getZ(),6,.35,.65,.35,.02);
    }
}
