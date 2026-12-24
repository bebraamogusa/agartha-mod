package com.agartha.client;

import com.agartha.Agartha;
import com.agartha.registry.AgarthaSounds;
import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import com.agartha.transition.TransitionPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = Agartha.MODID, value = Dist.CLIENT)
public final class AgarthaClient {
    private static AgarthaTransitionScreen active;

    private AgarthaClient() {
    }

    @SubscribeEvent
    public static void registerLights(net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent event) {
        event.registerPipeline(PolarSky.LIGHTS);
        event.registerPipeline(AgarthaTransitionScreen.TRANSITION);
    }

    @SubscribeEvent
    public static void polarSky(net.neoforged.neoforge.client.event.RegisterCustomEnvironmentEffectRendererEvent event) {
        event.registerSkyboxRenderer(Identifier.fromNamespaceAndPath("agartha","polar"),new PolarSky());
    }

    @SubscribeEvent
    public static void residents(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(com.agartha.worldgen.Resident.GUIDE.get(), c -> new ResidentRenderer(c,"guide"));
        event.registerEntityRenderer(com.agartha.worldgen.Resident.HEALER.get(), c -> new ResidentRenderer(c,"healer"));
        event.registerEntityRenderer(com.agartha.worldgen.Resident.SEER.get(), c -> new ResidentRenderer(c,"seer"));
        event.registerEntityRenderer(com.agartha.worldgen.Resident.SMITH.get(), c -> new ResidentRenderer(c,"smith"));
        event.registerEntityRenderer(com.agartha.worldgen.Resident.ARCHIVIST.get(), c -> new ResidentRenderer(c,"archivist"));
        event.registerEntityRenderer(com.agartha.worldgen.Resident.GARDENER.get(), c -> new ResidentRenderer(c,"gardener"));
        event.registerEntityRenderer(com.agartha.worldgen.Resident.ASTRONOMER.get(), c -> new ResidentRenderer(c,"astronomer"));
        event.registerEntityRenderer(com.agartha.worldgen.Resident.ALCHEMIST.get(), c -> new ResidentRenderer(c,"alchemist"));
        event.registerEntityRenderer(com.agartha.worldgen.Resident.TRADER.get(), c -> new ResidentRenderer(c,"trader"));
        event.registerEntityRenderer(com.agartha.worldgen.Resident.GUARD.get(), GuardRenderer::new);
        FaunaRenderers.registerRenderers(event);
        ExtraFaunaRenderers.registerRenderers(event);
        FrontierRenderers.registerRenderers(event);
        LowerMobRenderer.register(event);
        SunBossRenderers.registerRenderers(event);
    }

    @SubscribeEvent
    public static void faunaLayers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions event) {
        FaunaRenderers.registerLayers(event);
        ExtraFaunaRenderers.registerLayers(event);
        FrontierRenderers.registerLayers(event);
        LowerMobRenderer.registerLayers(event);
        SunBossRenderers.registerLayers(event);
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(com.agartha.worldgen.QuestState.TYPE,(payload, context)->QuestHud.update(payload));
        event.register(com.agartha.worldgen.JourneyHint.TYPE,(payload, context)->Minecraft.getInstance().execute(()->QuestHud.updateJourney(payload)));
        event.register(TransitionPayload.TYPE, (payload, context) -> receive(payload));
        event.register(com.agartha.sun.SunEventPayload.TYPE,(payload, context)->SunEventVisual.accept(payload.state(),payload.remaining(),payload.next(),payload.delay()));
    }

    private static long latest;
    @SubscribeEvent
    public static void keys(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) {
        event.register(QuestHud.KEY);
    }
    @SubscribeEvent
    public static void journal(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath("agartha","quest_tracker"),(g,t)->QuestHud.draw(g));
    }
    @SubscribeEvent
    public static void tracker(ClientTickEvent.Post event) {
        QuestHud.tick(Minecraft.getInstance());
    }
    private static int lastZone;
    private static int nextSound;

    @SubscribeEvent
    public static void reload(AddClientReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(Agartha.MODID,"transition_reset"),
            (ResourceManagerReloadListener) manager -> end(true));
    }

    private static void ambience(Minecraft mc) {
        if (mc.level == null || mc.player == null || !mc.level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) {
            lastZone = nextSound = 0;
            return;
        }
        var p = mc.player;
        if (p.tickCount % 10 != 0) return;
        if (mc.screen == null && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
            && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            var pos = hit.getBlockPos();
            String hint = com.agartha.worldgen.Garden.isExit(mc.level, pos) ? "exit"
                : com.agartha.worldgen.Archive.isScreen(mc.level, pos) ? "archive"
                : com.agartha.worldgen.Garden.isRing(pos) ? "ring" : pos.equals(new net.minecraft.core.BlockPos(13,89,104)) ? "hint" : null;
            if (hint != null) mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.translatable("garden.agartha." + hint), false);
        }
        int zone = p.distanceToSqr(0,92,152) < 121 ? 1 : p.distanceToSqr(0,92,135) < 49 ? 2 :
            p.distanceToSqr(9,89,104) < 121 ? 3 : 0;
        if (zone != lastZone) {
            lastZone = zone;
            nextSound = p.tickCount;
        }
        if (zone == 0 || p.tickCount < nextSound) return;
        nextSound = p.tickCount + 280;
        var sound = zone == 1 ? AgarthaSounds.WIND : zone == 2 ? AgarthaSounds.ARCH : AgarthaSounds.HUM;
        mc.level.playLocalSound(zone == 3 ? 9 : 0, zone == 3 ? 90 : 94, zone == 1 ? 152 : zone == 2 ? 135 : 104,
            sound.get(), SoundSource.AMBIENT, 0.32F, zone == 2 ? 0.86F : 0.72F, false);
    }

    private static void receive(TransitionPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.phase() == TransitionPayload.Phase.BUILDUP) {
            if (payload.id() <= latest || mc.player == null || mc.level == null) return;
            latest = payload.id();
            end(true);
            double effects = mc.options.screenEffectScale().get();
            if (effects == 0 || mc.screen != null) {
                mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.translatable("transition.agartha.wait"), false);
                return;
            }
            active = new AgarthaTransitionScreen(payload.id(), mc.level.dimension(), payload.destination(), effects < 1);
            mc.setScreen(active);
            if (active != null && mc.screen == active) active.startSound();
            else end(false);
        } else if (active != null && active.id() == payload.id()) {
            if (payload.phase() == TransitionPayload.Phase.ABORTED) end(true);
            else active.receive(payload.phase(), payload.destination());
        }
    }
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (active != null) {
            active.advance();
        } else {
            ambience(Minecraft.getInstance());
        }
    }

    @SubscribeEvent
    public static void opening(ScreenEvent.Opening event) {
        if (active != null && event.getNewScreen() != active) {
            end(false);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        QuestHud.reset();
        latest = 0;
        end(false);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        if (active != null && !active.reduced && event.usedConfiguredFov()) {
            float strength = active.strength() * Minecraft.getInstance().options.fovEffectScale().get().floatValue();
            float stretch = 4.0F * strength;
            event.setFOV(Math.min(145.0F, event.getFOV() + stretch));
        }
    }

    static void end(boolean closeScreen) {
        AgarthaTransitionScreen screen = active;
        if (screen == null) {
            return;
        }
        active = null;
        screen.stopSound();
        Minecraft minecraft = Minecraft.getInstance();
        if (closeScreen && minecraft.screen == screen) {
            minecraft.setScreen(screen.fallbackScreen());
        }
    }

}


