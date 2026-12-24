package com.agartha.particle;

import com.agartha.Agartha;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Boss-specific sigils. Boundary points are supplied by the actual server hit geometry. */
public final class BossParticles {
    private static final DeferredRegister<ParticleType<?>> TYPES=DeferredRegister.create(Registries.PARTICLE_TYPE,Agartha.MODID);
    public enum Kind {
        HELION_WARNING(0), HELION_IMPACT(1), SKALD_WARNING(0), SKALD_IMPACT(1),
        NAMELESS_WARNING(0), NAMELESS_IMPACT(1), HELION_EDGE(2), SKALD_EDGE(2), NAMELESS_EDGE(2), NAMELESS_SAFE(2);
        private final int mode;
        private final String id;
        private final Supplier<SimpleParticleType> type;
        Kind(int mode) {
            this.mode=mode;this.id=name().toLowerCase(Locale.ROOT);
            this.type=TYPES.register(id,()->new SimpleParticleType(mode!=1));
        }
        public boolean warning(){return mode!=1;}
        public boolean edge(){return mode==2;}
        public String id(){return id;}
        public SimpleParticleType type(){return type.get();}
    }
    private BossParticles(){}
    public static void register(IEventBus bus){Kind.values();TYPES.register(bus);}
    private static boolean finite(Vec3 v){return Double.isFinite(v.x)&&Double.isFinite(v.y)&&Double.isFinite(v.z);}
    /** One vanilla particle packet, default visibility/range. Aux vector carries orientation, not speed. */
    public static int emit(ServerLevel level,Kind kind,Vec3 origin,Vec3 direction){
        return emitRaw(level,kind,origin,direction,0);
    }
    /** Remaining server telegraph ticks are carried in unused Y aux, so compound-stage marks expire at impact. */
    public static int emit(ServerLevel level,Kind kind,Vec3 origin,Vec3 direction,int remaining){
        return emitRaw(level,kind,origin,direction,Math.clamp(remaining,1,14));
    }
    /** Pure client lifetime calculation; zero aux is the backwards-compatible old packet. */
    public static int warningLifetime(double remaining){
        int sent=Double.isFinite(remaining)&&remaining>=1?(int)Math.round(Math.min(14,remaining)):14;
        return Math.clamp(sent-1,1,12);
    }
    private static int emitRaw(ServerLevel level,Kind kind,Vec3 origin,Vec3 direction,int remaining){
        if(!finite(origin)||!finite(direction))return 0;
        Vec3 aim=new Vec3(direction.x,0,direction.z);
        if(!finite(aim)||aim.horizontalDistanceSqr()<1.0E-8||!Double.isFinite(aim.lengthSqr()))aim=new Vec3(0,0,1);
        else aim=aim.normalize();
        return level.sendParticles(kind.type(),false,false,origin.x,origin.y,origin.z,0,aim.x,kind.warning()?remaining:0,aim.z,1.0);
    }
}
