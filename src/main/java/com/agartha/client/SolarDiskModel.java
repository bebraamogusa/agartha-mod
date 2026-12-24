package com.agartha.client;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Unit;

/** Stepped circular disk anchored to vanilla shield handle; original atlas generated from one face artwork. */
public final class SolarDiskModel extends Model<Unit> {
    public SolarDiskModel(ModelPart root) { super(root, RenderTypes::entitySolid); }
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("plate_0", CubeListBuilder.create().texOffs(0,0).addBox(-3.000F,-10.500F,-2.000F,6.000F,1.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("plate_1", CubeListBuilder.create().texOffs(16,0).addBox(-5.000F,-9.500F,-2.000F,10.000F,1.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("plate_2", CubeListBuilder.create().texOffs(40,0).addBox(-6.000F,-8.500F,-2.000F,12.000F,1.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("plate_3", CubeListBuilder.create().texOffs(68,0).addBox(-7.000F,-7.500F,-2.000F,14.000F,2.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("plate_4", CubeListBuilder.create().texOffs(0,5).addBox(-8.000F,-5.500F,-2.000F,16.000F,6.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("plate_5", CubeListBuilder.create().texOffs(36,5).addBox(-7.000F,0.500F,-2.000F,14.000F,2.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("plate_6", CubeListBuilder.create().texOffs(68,5).addBox(-6.000F,2.500F,-2.000F,12.000F,1.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("plate_7", CubeListBuilder.create().texOffs(96,5).addBox(-5.000F,3.500F,-2.000F,10.000F,1.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("plate_8", CubeListBuilder.create().texOffs(0,14).addBox(-3.000F,4.500F,-2.000F,6.000F,1.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("handle", CubeListBuilder.create().texOffs(16,14).addBox(-1.000F,-3.000F,-1.000F,2.000F,6.000F,6.000F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }
}
