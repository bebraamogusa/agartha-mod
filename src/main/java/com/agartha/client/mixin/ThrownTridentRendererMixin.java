package com.agartha.client.mixin;

import com.agartha.client.PolarSpearModel;
import com.agartha.client.PolarSpearRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Narrow client-only branch. No ordinary trident call path or texture is changed. */
@Mixin(value=ThrownTridentRenderer.class,remap=false)
public abstract class ThrownTridentRendererMixin extends EntityRenderer<ThrownTrident,ThrownTridentRenderState> {
    @Unique private PolarSpearModel agartha$polarModel;
    protected ThrownTridentRendererMixin(EntityRendererProvider.Context context) { super(context); }
    @Inject(method="<init>",at=@At("TAIL"))
    private void agartha$bakePolar(EntityRendererProvider.Context context,CallbackInfo ci) {
        agartha$polarModel=new PolarSpearModel(context.bakeLayer(PolarSpearRender.LAYER));
    }
    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/ThrownTridentRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At("HEAD"),cancellable=true)
    private void agartha$submitPolar(ThrownTridentRenderState state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera,CallbackInfo ci) {
        if (!Boolean.TRUE.equals(state.getRenderData(PolarSpearRender.POLAR)) || agartha$polarModel==null) return;
        // Match vanilla projectile orientation and light/outline/glint, including its non-model housekeeping.
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(state.yRot-90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(state.xRot+90.0F));
        collector.order(0).submitModel(agartha$polarModel,Unit.INSTANCE,pose,PolarSpearRender.TEXTURE,state.lightCoords,OverlayTexture.NO_OVERLAY,state.outlineColor,null);
        if (state.isFoil) collector.order(1).submitModel(agartha$polarModel,Unit.INSTANCE,pose,
            ItemFeatureRenderer.getFoilRenderType(agartha$polarModel.renderType(PolarSpearRender.TEXTURE),false),
            state.lightCoords,OverlayTexture.NO_OVERLAY,state.outlineColor,null);
        pose.popPose();
        super.submit(state,pose,collector,camera);
        ci.cancel();
    }
}
