package com.agartha.client;

import com.agartha.worldgen.Resident;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** Same resident rig with physical shoulder armor; the shared UV layout stays intact. */
final class GuardRenderer extends MobRenderer<Resident, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("agartha","textures/entity/guard.png");

    GuardRenderer(EntityRendererProvider.Context c) {
        super(c,new HumanoidModel<>(createLayer().bakeRoot()), .4F);
    }

    private static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE,0);
        PartDefinition root = mesh.getRoot();
        CubeDeformation pad = new CubeDeformation(.68F);
        root.getChild("right_arm").addOrReplaceChild("shoulder_plate",
            CubeListBuilder.create().texOffs(40,16).addBox(-3,-2,-2,4,4,4,pad),PartPose.ZERO);
        root.getChild("left_arm").addOrReplaceChild("shoulder_plate",
            CubeListBuilder.create().texOffs(40,16).mirror().addBox(-1,-2,-2,4,4,4,pad),PartPose.ZERO);
        root.getChild("body").addOrReplaceChild("chest_plate",
            CubeListBuilder.create().texOffs(16,16).addBox(-4,0,-2,8,6,4,new CubeDeformation(.28F)),PartPose.ZERO);
        return LayerDefinition.create(mesh,64,32);
    }

    @Override public HumanoidRenderState createRenderState() { return new HumanoidRenderState(); }
    @Override public Identifier getTextureLocation(HumanoidRenderState state) { return TEXTURE; }
}
