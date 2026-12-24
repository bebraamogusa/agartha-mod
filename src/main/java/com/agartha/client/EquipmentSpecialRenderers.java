package com.agartha.client;

import com.agartha.Agartha;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import org.joml.Vector3fc;

/**
 * The two native special-rendered weapons use Minecraft's own item display
 * transforms, including active-use and off-hand poses. Only the appearance
 * differs. No global trident/shield texture, animation, or game item is replaced.
 */
@EventBusSubscriber(modid=Agartha.MODID,value=Dist.CLIENT)
public final class EquipmentSpecialRenderers {
    private static final Identifier SHIELD_TEXTURE = id("textures/item/solar_disk_special.png");
    private static final ModelLayerLocation SHIELD_LAYER = new ModelLayerLocation(id("solar_disk"), "main");
    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Agartha.MODID,path);
    }
    private EquipmentSpecialRenderers() {}

    @SubscribeEvent
    public static void registerModelLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SHIELD_LAYER,SolarDiskModel::createLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(RegisterSpecialModelRendererEvent event) {
        event.register(id("polar_spear"),Spear.MAP_CODEC);
        event.register(id("solar_disk"),Disk.MAP_CODEC);
    }

    // Same root submission contract as vanilla's TridentSpecialRenderer, including
    // lighting, overlay, outline and enchantment foil. The disk is opaque geometry,
    // with an actual vanilla-grip handle, so the same node method suffices.
    private record OpaqueWeapon(Model<Unit> model,Identifier texture) implements NoDataSpecialModelRenderer {
        @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,int overlay,boolean foil,int outline) {
            collector.submitModelPart(model.root(),pose,model.renderType(texture),light,overlay,null,false,foil,-1,null,outline);
        }
        @Override public void getExtents(Consumer<Vector3fc> output) {
            model.root().getExtentsForGui(new PoseStack(),output);
        }
    }

    public record Spear() implements NoDataSpecialModelRenderer.Unbaked {
        public static final MapCodec<Spear> MAP_CODEC = MapCodec.unit(new Spear());
        @Override public MapCodec<Spear> type() { return MAP_CODEC; }
        @Override public SpecialModelRenderer<Void> bake(SpecialModelRenderer.BakingContext context) {
            return new OpaqueWeapon(new PolarSpearModel(context.entityModelSet().bakeLayer(PolarSpearRender.LAYER)),PolarSpearRender.TEXTURE);
        }
    }

    public record Disk() implements NoDataSpecialModelRenderer.Unbaked {
        public static final MapCodec<Disk> MAP_CODEC = MapCodec.unit(new Disk());
        @Override public MapCodec<Disk> type() { return MAP_CODEC; }
        @Override public SpecialModelRenderer<Void> bake(SpecialModelRenderer.BakingContext context) {
            return new OpaqueWeapon(new SolarDiskModel(context.entityModelSet().bakeLayer(SHIELD_LAYER)),SHIELD_TEXTURE);
        }
    }
}
