package com.agartha.client;

import com.agartha.worldgen.Resident;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

final class ResidentRenderer extends MobRenderer<Resident,HumanoidRenderState,HumanoidModel<HumanoidRenderState>> {
    private final Identifier texture;

    ResidentRenderer(EntityRendererProvider.Context context,String role) {
        super(context,new HumanoidModel<>(LayerDefinition.create(
            HumanoidModel.createMesh(CubeDeformation.NONE,0),64,32).bakeRoot()),.35F);
        texture = Identifier.fromNamespaceAndPath("agartha","textures/entity/"+role+".png");
    }

    @Override public HumanoidRenderState createRenderState() { return new HumanoidRenderState(); }
    @Override public Identifier getTextureLocation(HumanoidRenderState state) { return texture; }
}
