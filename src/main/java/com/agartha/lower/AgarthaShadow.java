package com.agartha.lower;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Mirrors posture and the visible swing, and accelerates only while the target sprints. */
public final class AgarthaShadow extends LowerMonster {
    private boolean lastSwing;
    public AgarthaShadow(EntityType<? extends AgarthaShadow> type,Level level){super(type,level);}
    @Override protected void combatTick(ServerLevel server){
        if(getTarget() instanceof Player p && distanceToSqr(p)<144&&hasLineOfSight(p)){
            setShiftKeyDown(p.isShiftKeyDown());setSprinting(p.isSprinting());
            if(p.swinging&&!lastSwing)swing(p.swingingArm==null?InteractionHand.MAIN_HAND:p.swingingArm,true);
            lastSwing=p.swinging;special(true);
        }else{
            setShiftKeyDown(false);setSprinting(false);lastSwing=false;special(false);
        }
    }
}
