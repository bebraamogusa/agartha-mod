package com.agartha.client;

import net.minecraft.client.model.Model;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Unit;

/** Shared held/thrown single-point spear with crossed, cutout icy leaf edges; vanilla orientation and grip. */
public final class PolarSpearModel extends Model<Unit> {
    public PolarSpearModel(ModelPart root) { super(root, RenderTypes::entityCutoutCull); }
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("shaft", CubeListBuilder.create().texOffs(0,0).addBox(-0.500F,1.000F,-0.500F,1.000F,27.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(6,0).addBox(-1.000F,13.000F,-1.000F,2.000F,5.000F,2.000F), PartPose.ZERO);
        root.addOrReplaceChild("grip_band_top", CubeListBuilder.create().texOffs(16,0).addBox(-1.000F,12.000F,-1.000F,2.000F,1.000F,2.000F), PartPose.ZERO);
        root.addOrReplaceChild("grip_band_bottom", CubeListBuilder.create().texOffs(26,0).addBox(-1.000F,18.000F,-1.000F,2.000F,1.000F,2.000F), PartPose.ZERO);
        root.addOrReplaceChild("butt", CubeListBuilder.create().texOffs(36,0).addBox(-0.500F,27.000F,-0.500F,1.000F,2.000F,1.000F), PartPose.ZERO);
        root.addOrReplaceChild("socket", CubeListBuilder.create().texOffs(42,0).addBox(-1.000F,0.000F,-0.500F,2.000F,1.000F,1.000F), PartPose.ZERO);
        // A genuine thin pixel-card leaf, rather than a stack of blunt solid cuboids.
        // Two orthogonal double-sided cards keep the one point visible from every yaw.
        // Culling means front/back faces at the same plane do not compete; only their
        // centre lines intersect. The 1-unit blade texture is painted at the same
        // 2x physical atlas density as the neighbouring shaft.
        var bladeFaces = Set.of(Direction.NORTH, Direction.SOUTH);
        root.addOrReplaceChild("leaf_edge_a", CubeListBuilder.create().texOffs(64,32)
                .addBox(-2.500F,-9.000F,0.000F,5.000F,10.000F,0.000F,bladeFaces), PartPose.ZERO);
        root.addOrReplaceChild("leaf_edge_b", CubeListBuilder.create().texOffs(80,32)
                .addBox(-2.500F,-9.000F,0.000F,5.000F,10.000F,0.000F,bladeFaces), PartPose.rotation(0.0F,(float)Math.PI/2.0F,0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
