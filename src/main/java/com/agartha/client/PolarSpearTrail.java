package com.agartha.client;

import com.agartha.Agartha;
import com.agartha.gear.PolarSpearVisuals;
import com.agartha.particle.CombatParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Existing synced marker identifies the genuine vanilla projectile. No flight physics or packets. */
@EventBusSubscriber(modid=Agartha.MODID,value=Dist.CLIENT)
public final class PolarSpearTrail {
    private PolarSpearTrail() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var level = mc.level;
        var player = mc.player;
        if(level == null || player == null || mc.isPaused() || mc.screen != null
            || !player.isAlive() || player.isSpectator() || mc.options.screenEffectScale().get() <= 0
            || mc.options.particles().get() == ParticleStatus.MINIMAL) return;
        boolean reduced = mc.options.particles().get() == ParticleStatus.DECREASED
            || mc.options.screenEffectScale().get() < 1.0;
        int cadence = reduced ? 10 : 5;
        if(Math.floorMod(player.tickCount,cadence) != 0) return;
        int remaining = reduced ? 2 : 4;
        // Vanilla client entity query considers only known loaded entities, not chunks or world scans.
        for(ThrownTrident spear : level.getEntitiesOfClass(ThrownTrident.class,player.getBoundingBox().inflate(32),
            t -> t.isAlive() && PolarSpearVisuals.isPolar(t) && t.distanceToSqr(player) <= 32*32
                && t.getDeltaMovement().lengthSqr() > .0225)) {
            var direction = spear.getDeltaMovement().normalize().scale(.35);
            level.addParticle(CombatParticles.Kind.SPEAR_LAUNCH.type(),spear.getX(),spear.getY(),spear.getZ(),
                direction.x,direction.y,direction.z);
            if(--remaining <= 0) break;
        }
    }
}
