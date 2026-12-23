package com.agartha.particle;

import com.agartha.Agartha;
import com.agartha.lower.LowerAgartha;
import com.agartha.teleport.AgarthaTeleport;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry only: the optional ambient emitter and sprite providers are entirely client-side. */
public final class AgarthaParticles {
    private static final DeferredRegister<ParticleType<?>> TYPES=DeferredRegister.create(Registries.PARTICLE_TYPE,Agartha.MODID);
    public static final Supplier<SimpleParticleType> CRYSTAL_MOTE=TYPES.register("crystal_mote",()->new SimpleParticleType(false));
    public static final Supplier<SimpleParticleType> AURORA_WISP=TYPES.register("aurora_wisp",()->new SimpleParticleType(false));
    public static final Supplier<SimpleParticleType> FROST_SPARK=TYPES.register("frost_spark",()->new SimpleParticleType(false));
    private AgarthaParticles(){}
    public static void register(IEventBus modBus){TYPES.register(modBus);}

    /** The solar boss arenas deliberately use only their own combat cues, not ambient clutter. */
    public static boolean inAmbientDimension(ResourceKey<Level> dimension){
        return dimension.equals(AgarthaTeleport.AGARTHA_LEVEL)||dimension.equals(LowerAgartha.LOWER_LEVEL);
    }

    /** Attempts, not guaranteed spawns: 12/s maximum on All; 1.67/s on Decreased; none on Minimal. */
    public static int spawnBudget(ParticleStatus setting,int tick){
        return switch(setting){
            case ALL -> Math.floorMod(tick,5)==0?3:0;
            case DECREASED -> Math.floorMod(tick,12)==0?1:0;
            case MINIMAL -> 0;
        };
    }
}
