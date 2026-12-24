package com.agartha.client;

import com.agartha.Agartha;
import com.agartha.gear.PolarSpearVisuals;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Only custom visual data in the client state, completely separate from server gameplay. */
@EventBusSubscriber(modid=Agartha.MODID,value=Dist.CLIENT)
public final class PolarSpearRender {
    public static final ContextKey<Boolean> POLAR = new ContextKey<>(Identifier.fromNamespaceAndPath(Agartha.MODID,"polar_spear_visual"));
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(Agartha.MODID,"polar_star_spear"),"main");
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Agartha.MODID,"textures/item/polar_spear_mesh.png");
    private PolarSpearRender() {}
    @SubscribeEvent public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER,PolarSpearModel::createLayer);
    }
    @SubscribeEvent public static void extract(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(ThrownTridentRenderer.class,(ThrownTrident entity,ThrownTridentRenderState state) ->
            // Explicit null clears a reused state when the next entity is an ordinary vanilla trident.
            state.setRenderData(POLAR,PolarSpearVisuals.isPolar(entity) ? Boolean.TRUE : null));
    }
}
