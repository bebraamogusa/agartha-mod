package com.agartha.client;

import com.agartha.Agartha;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Optional real equipped geometry. Base armor, vanilla UVs, trims and visibility are not replaced. */
@EventBusSubscriber(modid=Agartha.MODID,value=Dist.CLIENT)
public final class ArmorAccents {
    private record Box(String style,String piece,String bone,float x,float y,float z,float w,float h,float d,int u,int v) {}
    private static final Box[] BOXES={
        new Box("astral", "head", "head", -4f, -10.0f, -3.5f, 8f, 1f, 7f, 1, 1),
        new Box("astral", "head", "head", -3f, -10.15f, -3.7f, 6f, 1f, 1f, 33, 1),
        new Box("astral", "head", "head", -5.45f, -8.7f, 1.3f, 1f, 6f, 4f, 49, 1),
        new Box("astral", "head", "head", 4.45f, -8.7f, 1.3f, 1f, 6f, 4f, 61, 1),
        new Box("astral", "head", "head", -4.1f, -7.0f, 5.0f, 8f, 4f, 1f, 73, 1),
        new Box("astral", "chest", "right_arm", -5.0f, -3.4f, -2.5f, 4f, 1f, 5f, 93, 1),
        new Box("astral", "chest", "right_arm", -5.1f, -2.4f, -2.5f, 1f, 3f, 5f, 113, 1),
        new Box("astral", "chest", "left_arm", 1.0f, -3.4f, -2.5f, 4f, 1f, 5f, 1, 12),
        new Box("astral", "chest", "left_arm", 4.1f, -2.4f, -2.5f, 1f, 3f, 5f, 21, 12),
        new Box("astral", "chest", "body", -1.5f, 2.4f, -3.5f, 3f, 3f, 1f, 35, 12),
        new Box("astral", "chest", "body", -0.5f, 3.0f, -4.05f, 1f, 2f, 1f, 45, 12),
        new Box("aurorite", "head", "head", -1.5f, -11f, -1.7f, 3f, 2f, 3f, 1, 1),
        new Box("aurorite", "head", "head", -0.5f, -12f, -0.7f, 1f, 1f, 1f, 15, 1),
        new Box("aurorite", "head", "head", -4.6f, -9.6f, 0.6f, 1f, 2f, 3f, 21, 1),
        new Box("aurorite", "head", "head", -4.6f, -10.3f, 1.6f, 1f, 1f, 1f, 31, 1),
        new Box("aurorite", "head", "head", 3.6f, -9.6f, 0.6f, 1f, 2f, 3f, 37, 1),
        new Box("aurorite", "head", "head", 3.6f, -10.3f, 1.6f, 1f, 1f, 1f, 47, 1),
        new Box("aurorite", "chest", "right_arm", -5.0f, -3.35f, -2.5f, 4f, 1f, 5f, 53, 1),
        new Box("aurorite", "chest", "right_arm", -4.75f, -4.7f, -1.6f, 2f, 2f, 3f, 73, 1),
        new Box("aurorite", "chest", "right_arm", -4.25f, -5.7f, -0.6f, 1f, 1f, 1f, 85, 1),
        new Box("aurorite", "chest", "left_arm", 1.0f, -3.35f, -2.5f, 4f, 1f, 5f, 91, 1),
        new Box("aurorite", "chest", "left_arm", 2.75f, -4.7f, -1.6f, 2f, 2f, 3f, 111, 1),
        new Box("aurorite", "chest", "left_arm", 3.25f, -5.7f, -0.6f, 1f, 1f, 1f, 1, 8),
        new Box("aurorite", "chest", "body", -1.5f, 3.0f, -3.6f, 3f, 3f, 1f, 7, 8),
        new Box("aurorite", "chest", "body", -0.5f, 3.5f, -4.15f, 1f, 2f, 1f, 17, 8),
    };
    private static Identifier texture(String style) {
        return Identifier.fromNamespaceAndPath(Agartha.MODID,"textures/entity/equipment/accents/"+style+".png");
    }
    private static ModelPart build(String style,String piece,boolean armorStand) {
        MeshDefinition mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0F);
        PartDefinition root=mesh.getRoot();
        root.clearRecursively(); // geometry ONLY: never redraw a base armor cube
        if(armorStand) root.addOrReplaceChild("head",CubeListBuilder.create(),PartPose.offset(0,1,0));
        int n=0;
        for(Box b:BOXES) {
            if(!style.equals(b.style)||!piece.equals(b.piece)) continue;
            root.getChild(b.bone).addOrReplaceChild("accent_"+(n++),CubeListBuilder.create().texOffs(b.u,b.v).addBox(b.x,b.y,b.z,b.w,b.h,b.d),PartPose.ZERO);
        }
        return LayerDefinition.create(mesh,128,64).bakeRoot();
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.AddLayers event) {
        for(var skin:event.getSkins()) {
            var player=event.getPlayerRenderer(skin);
            if(player!=null) player.addLayer(new Accents<AvatarRenderState,PlayerModel>(player,HumanoidModel::new,false));
            var mannequin=event.getMannequinRenderer(skin);
            if(mannequin!=null) mannequin.addLayer(new Accents<AvatarRenderState,PlayerModel>(mannequin,HumanoidModel::new,false));
        }
        ArmorStandRenderer stand=event.getRenderer(EntityType.ARMOR_STAND);
        if(stand!=null) stand.addLayer(new Accents<ArmorStandRenderState,ArmorStandArmorModel>(stand,ArmorStandArmorModel::new,true));
    }
    private record Piece<S extends HumanoidRenderState>(Identifier item,Identifier texture,HumanoidModel<S> model,boolean head) {}
    private static final class Accents<S extends HumanoidRenderState,M extends HumanoidModel<S>> extends RenderLayer<S,M> {
        private final List<Piece<S>> pieces;
        Accents(RenderLayerParent<S,M> parent,Function<ModelPart,HumanoidModel<S>> factory,boolean armorStand) {
            super(parent);
            List<Piece<S>> list=new ArrayList<>(4);
            for(String style:List.of("astral","aurorite")) for(String slot:List.of("head","chest")) {
                boolean head=slot.equals("head");
                list.add(new Piece<>(Identifier.fromNamespaceAndPath(Agartha.MODID,style+(head?"_helmet":"_chestplate")),texture(style),factory.apply(build(style,slot,armorStand)),head));
            }
            pieces=List.copyOf(list);
        }
        @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,S state,float yaw,float pitch) {
            // No custom scaling for small stands/babies, do not draw in spectator mode.
            if(state.isBaby||state instanceof ArmorStandRenderState stand&&stand.isSmall||state instanceof AvatarRenderState avatar&&avatar.isSpectator) return;
            for(var p:pieces) {
                ItemStack worn=p.head?state.headEquipment:state.chestEquipment;
                if(worn.isEmpty()||!p.item.equals(BuiltInRegistries.ITEM.getKey(worn.getItem()))) continue;
                // The independent humanoid model runs setupAnim at submit; head/body/arm pivots
                // and vanilla poses match the equipped model. No effects or dynamic light.
                collector.order(5).submitModel(p.model,state,pose,RenderTypes.armorCutoutNoCull(p.texture),light,OverlayTexture.NO_OVERLAY,-1,null,state.outlineColor,null);
                if(worn.hasFoil()) collector.order(6).submitModel(p.model,state,pose,RenderTypes.armorEntityGlint(),light,OverlayTexture.NO_OVERLAY,-1,null,state.outlineColor,null);
            }
        }
    }
    private ArmorAccents() {}
}
