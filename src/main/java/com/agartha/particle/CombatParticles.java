package com.agartha.particle;

import com.agartha.Agartha;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Cosmetic cues from accepted server-side gear mechanics.
 * One normal vanilla particle packet emits one oriented client quad per nearby recipient.
 * No custom client input/payload, persistent data, chunk loads or gameplay changes.
 */
public final class CombatParticles {
    private static final DeferredRegister<ParticleType<?>> TYPES =
        DeferredRegister.create(Registries.PARTICLE_TYPE, Agartha.MODID);
    private static final Map<ServerPlayer, BurstBudget> BUDGETS = new WeakHashMap<>();

    public enum Kind {
        DAWN_SWEEP(4), SPEAR_LAUNCH(4), SPEAR_IMPACT(4), BOW_SPLIT(4),
        HAMMER_RING(4), STAFF_PLATFORM(4), DAGGER_DASH(4), SHIELD_REFLECT(4),
        POLAR_FROST(40), SOLAR_GUARD(12), AURORA_JUMP(4), GUARDIAN_WARD(12), ASTRAL_HOVER(20);

        private final int minimumTicks;
        private final String id;
        private final Supplier<SimpleParticleType> type;
        Kind(int minimumTicks) {
            this.minimumTicks = minimumTicks;
            this.id = name().toLowerCase(Locale.ROOT);
            this.type = TYPES.register(id, () -> new SimpleParticleType(false));
        }
        public String id() { return id; }
        public SimpleParticleType type() { return type.get(); }
    }

    private CombatParticles() {}

    public static void register(IEventBus modBus) {
        // Initialize all enum registry entries before attaching the DeferredRegister.
        Kind.values();
        TYPES.register(modBus);
    }

    /** At most three immediate cues, then one token per five ticks; no persisted state. */
    public static final class BurstBudget {
        private static final int CAPACITY = 3;
        private static final int REFILL_TICKS = 5;
        private final int[] last = new int[Kind.values().length];
        private int tokens, refillAt;

        public BurstBudget(int tick) { reset(tick); }

        private void reset(int tick) {
            Arrays.fill(last, Integer.MIN_VALUE);
            tokens = CAPACITY;
            refillAt = tick;
        }

        public boolean tryAcquire(Kind kind, int tick) {
            if (tick < refillAt) reset(tick);
            long elapsed = (long)tick - refillAt;
            if (elapsed >= REFILL_TICKS) {
                long earned = elapsed / REFILL_TICKS;
                tokens = (int)Math.min(CAPACITY, tokens + earned);
                refillAt = (int)(refillAt + earned * REFILL_TICKS);
            }
            int slot = kind.ordinal();
            if (tokens == 0 || (long)tick - last[slot] < kind.minimumTicks) return false;
            last[slot] = tick;
            --tokens;
            return true;
        }
    }

    private static boolean finite(Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    /**
     * Returns actual recipient count. On 26.1.2 count=0 supplies the exact offset vector
     * multiplied by speed to the particle factory. Treat it as orientation, not motion.
     * overrideLimiter false / alwaysShow false retain client settings and vanilla 32-block range.
     */
    public static int emit(ServerPlayer owner, Kind kind, Vec3 origin, Vec3 direction) {
        if (!owner.isAlive() || owner.isSpectator() || !finite(origin) || !finite(direction)) return 0;
        synchronized (BUDGETS) {
            if (!BUDGETS.computeIfAbsent(owner, p -> new BurstBudget(p.tickCount)).tryAcquire(kind, owner.tickCount))
                return 0;
        }
        Vec3 aim = direction.lengthSqr() < 1.0e-8 ? Vec3.ZERO : direction.normalize();
        return owner.level().sendParticles(kind.type(), false, false,
            origin.x, origin.y, origin.z, 0, aim.x, aim.y, aim.z, 1.0);
    }
}
