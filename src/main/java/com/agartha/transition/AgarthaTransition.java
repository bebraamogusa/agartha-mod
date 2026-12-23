package com.agartha.transition;

import com.agartha.teleport.AgarthaTeleport;
import com.agartha.transition.TransitionPayload.Phase;
import com.agartha.worldgen.CityStructure;
import com.agartha.registry.AgarthaItems;
import com.agartha.teleport.AgarthaTeleport.Destination;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class AgarthaTransition {
    public static final DeferredRegister<TicketType> TICKETS = DeferredRegister.create(Registries.TICKET_TYPE, "agartha");
    private static final java.util.function.Supplier<TicketType> TICKET = TICKETS.register("journey",
        () -> new TicketType(0, TicketType.FLAG_LOADING | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    private static final Map<UUID, Journey> JOURNEYS = new HashMap<>();
    private static long nextId;

    private AgarthaTransition() {}

    public static void register(IEventBus bus) {
        bus.addListener(AgarthaTransition::tick);
        bus.addListener(AgarthaTeleport::copyReturnPoint);
        bus.addListener(AgarthaTransition::died);
        bus.addListener(AgarthaTransition::loggedOut);
        bus.addListener(AgarthaTransition::changedDimension);
        bus.addListener(AgarthaTransition::stopping);
    }

    private static boolean eligible(Player player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && !player.isSleeping()
            && !player.isPassenger() && !player.isVehicle();
    }

    public static boolean pending(ServerPlayer player) { return JOURNEYS.containsKey(player.getUUID()); }

    public static boolean canDrink(Player player) {
        return eligible(player) && !AgarthaTeleport.internalAgarthaDimension(player.level().dimension())
            && (!(player instanceof ServerPlayer p) || (!pending(p) && !com.agartha.lower.LowerAgartha.pending(p) && !com.agartha.sun.SunRuntime.pending(p)));
    }

    public static void start(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        if (canDrink(player) && stack.is(AgarthaItems.WHITE_MONSTER.get()) && player.getItemInHand(hand) == stack) {
            begin(player, false, hand, stack);
        }
    }

    public static boolean travel(ServerPlayer player, boolean home) {
        return begin(player, home, null, ItemStack.EMPTY);
    }

    private static boolean begin(ServerPlayer p, boolean home, InteractionHand hand, ItemStack stack) {
        if (pending(p) || com.agartha.lower.LowerAgartha.pending(p) || com.agartha.sun.SunRuntime.pending(p)) return false;
        if (!home && AgarthaTeleport.internalAgarthaDimension(p.level().dimension())) return fail(p);
        if (!eligible(p) || p.isChangingDimension() || !p.connection.hasClientLoaded()
            || home != p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) return fail(p);
        var target = home ? AgarthaTeleport.home(p, false) : new Destination(
            p.level().getServer().getLevel(AgarthaTeleport.AGARTHA_LEVEL), CityStructure.ARRIVAL, false);
        if (target == null || target.level() == null) return fail(p);
        Journey j = new Journey(p, hand, stack, home);
        JOURNEYS.put(p.getUUID(), j);
        try {
            j.prepare(target);
            send(p, j, Phase.BUILDUP);
        } catch (RuntimeException error) {
            finish(p.getUUID(), p, false);
            throw error;
        }
        return true;
    }

    private static boolean fail(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable("transition.agartha.failed"));
        return false;
    }

    private static void send(ServerPlayer p, Journey j, Phase phase) {
        if (p.connection.isAcceptingMessages() && p.connection.hasChannel(TransitionPayload.TYPE)) {
            PacketDistributor.sendToPlayer(p, new TransitionPayload(j.id, phase, j.expected.identifier()));
        }
    }

    private static void release(Journey j) {
        if (j.target == null) return;
        var level = j.target.level();
        var chunk = ChunkPos.containing(j.target.pos());
        j.target = null;
        for (Journey other : JOURNEYS.values()) {
            if (other.target != null && other.target.level() == level
                && ChunkPos.containing(other.target.pos()).equals(chunk)) return;
        }
        level.getChunkSource().removeTicketWithRadius(TICKET.get(), chunk, 1);
    }

    private static void finish(UUID uuid, ServerPlayer player, boolean success) {
        Journey j = JOURNEYS.remove(uuid);
        if (j == null) return;
        release(j);
        if (player != null && player.connection.isAcceptingMessages()) {
            send(player, j, success ? Phase.ARRIVAL : Phase.ABORTED);
            if (!success) fail(player);
        }
    }

    private static void tick(ServerTickEvent.Post event) {
        if (JOURNEYS.isEmpty()) return;
        for (UUID uuid : JOURNEYS.keySet().toArray(UUID[]::new)) {
            var p = event.getServer().getPlayerList().getPlayer(uuid);
            Journey j = JOURNEYS.get(uuid);
            if (j == null) continue;
            if (p == null || !eligible(p) || !p.connection.isAcceptingMessages() || p.isChangingDimension()
                || !p.level().dimension().equals(j.origin) || p.position().distanceToSqr(j.position) > 1024
                || ++j.ticks > 400 || j.ready.isCompletedExceptionally()
                || (j.hand != null && (p.getItemInHand(j.hand) != j.stack || !j.stack.is(AgarthaItems.WHITE_MONSTER.get())))) {
                finish(uuid, p, false);
                continue;
            }
            if (j.ticks == 7) send(p, j, Phase.CROSSING);
            if (j.ticks < 22 || !j.ready.isDone()) continue;
            if ((j.ready.getNow(null) instanceof net.minecraft.server.level.ChunkResult<?> result && !result.isSuccess())
                || !j.target.level().hasChunkAt(j.target.pos())) {
                finish(uuid, p, false);
                continue;
            }
            boolean success = false;
            boolean retrying = false;
            j.teleporting = true;
            try {
                if (j.home) {
                    var result = AgarthaTeleport.returnFromAgartha(p, j.target);
                    if (result == AgarthaTeleport.ReturnResult.INVALID_LOCATION && !j.target.fallback()) {
                        var fallback = AgarthaTeleport.home(p, true);
                        if (fallback != null) {
                            release(j);
                            j.prepare(fallback);
                            retrying = true;
                            continue;
                        }
                    }
                    success = result == AgarthaTeleport.ReturnResult.SUCCESS;
                    if (success && j.target.fallback()) p.sendSystemMessage(Component.translatable("route.agartha.spawn"));
                } else {
                    success = AgarthaTeleport.travelToAgartha(p);
                    if (success && j.hand != null) AgarthaItems.WHITE_MONSTER.get().commit(j.stack, p);
                }
            } finally {
                j.teleporting = false;
                if (!retrying) finish(uuid, p, success);

            }
        }
    }

    private static void died(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) finish(p.getUUID(), p, false);
    }

    private static void loggedOut(PlayerEvent.PlayerLoggedOutEvent e) {
        finish(e.getEntity().getUUID(), null, false);
    }

    private static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Journey j = JOURNEYS.get(p.getUUID());
            if (j != null && !j.teleporting) finish(p.getUUID(), p, false);
        }
    }

    private static void stopping(ServerStoppingEvent e) {
        for (UUID id : JOURNEYS.keySet().toArray(UUID[]::new)) finish(id, null, false);
    }

    private static final class Journey {
        final long id = ++nextId;
        final ResourceKey<Level> origin;
        final Vec3 position;
        final InteractionHand hand;
        final ItemStack stack;
        final boolean home;
        ResourceKey<Level> expected;
        Destination target;
        CompletableFuture<?> ready;
        int ticks;
        boolean teleporting;

        Journey(ServerPlayer p, InteractionHand hand, ItemStack stack, boolean home) {
            origin = p.level().dimension();
            position = p.position();
            this.hand = hand;
            this.stack = stack;
            this.home = home;
        }

        void prepare(Destination destination) {

            target = destination;
            expected = target.level().dimension();
            ready = target.level().getChunkSource().addTicketAndLoadWithRadius(TICKET.get(), ChunkPos.containing(target.pos()), 1);
        }
    }
}


