package com.agartha.client;

import com.agartha.ecosystem.AgarthaFauna;
import com.agartha.ecosystem.FrontierAnimal;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

final class FrontierRenderers {
    private static ModelLayerLocation layer(String id){
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath("agartha",id),"main");
    }
    static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event){
        event.registerLayerDefinition(layer("crystal_moth"),()->mesh("crystal_moth"));
        event.registerLayerDefinition(layer("glassfin"),()->mesh("glassfin"));
        event.registerLayerDefinition(layer("winter_hare"),()->mesh("winter_hare"));
        event.registerLayerDefinition(layer("cloud_ray"),()->mesh("cloud_ray"));
    }
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(AgarthaFauna.CRYSTAL_MOTH.get(),c->new Renderer<>(c,"crystal_moth"));
        event.registerEntityRenderer(AgarthaFauna.GLASSFIN.get(),c->new Renderer<>(c,"glassfin"));
        event.registerEntityRenderer(AgarthaFauna.WINTER_HARE.get(),c->new Renderer<>(c,"winter_hare"));
        event.registerEntityRenderer(AgarthaFauna.CLOUD_RAY.get(),c->new Renderer<>(c,"cloud_ray"));

    }
    private static final class Renderer<T extends FrontierAnimal> extends MobRenderer<T,LivingEntityRenderState,Model>{
        private final Identifier texture;
        Renderer(EntityRendererProvider.Context c,String id){
            super(c,new Model(c.bakeLayer(layer(id)),id),id.equals("winter_hare")?.32F:.1F);
            texture=Identifier.fromNamespaceAndPath("agartha","textures/entity/"+id+".png");
        }
        @Override public LivingEntityRenderState createRenderState(){return new LivingEntityRenderState();}
        @Override public Identifier getTextureLocation(LivingEntityRenderState state){return texture;}
    }
    private static final class Model extends EntityModel<LivingEntityRenderState>{
        final ModelPart left,right,body;
        final String id;
        Model(ModelPart root,String id){
            super(root);
            body=root.getChild("body");left=root.getChild("left");right=root.getChild("right");this.id=id;
        }
        @Override public void setupAnim(LivingEntityRenderState state){
            super.setupAnim(state);
            float t=state.ageInTicks;
            switch(id){
                case "glassfin" -> {left.yRot=Mth.sin(t*.43F)*.46F;right.yRot=-left.yRot*.25F;}
                case "winter_hare" -> {left.zRot=-.13F+.09F*Mth.cos(.13F*t);right.zRot=.17F;body.xRot=.02F*Mth.sin(.2F*t);}
                default -> {
                    boolean ray=id.equals("cloud_ray");
                    left.zRot=Mth.sin(t*(ray?.11F:.81F))*(ray?.29F:.86F);
                    right.zRot=-left.zRot;
                }
            }
        }
    }
    private static LayerDefinition mesh(String id){
        var mesh=new MeshDefinition();
        var root=mesh.getRoot();
        switch(id){
            case "crystal_moth" -> {
                root.addOrReplaceChild("body",CubeListBuilder.create()
                    .texOffs(0,0).addBox(-1F,-1F,-2F,2,2,4)
                    .texOffs(13,0).addBox(-1F,-1F,2F,2,2,1),PartPose.offset(0F,21F,0F));
                root.addOrReplaceChild("head",CubeListBuilder.create()
                    .texOffs(20,0).addBox(-1.5F,-1.5F,-2F,3,3,2)
                    .texOffs(31,0).addBox(-2F,-3F,-3F,1,2,1)
                    .texOffs(36,0).addBox(1F,-3F,-3F,1,2,1),PartPose.offset(0F,21F,-2F));
                root.addOrReplaceChild("left",CubeListBuilder.create()
                    .texOffs(41,0).addBox(-5F,0F,-4F,5,1,5)
                    .texOffs(62,0).addBox(-4F,0F,1F,4,1,3),PartPose.offset(-1F,20F,0F));
                root.addOrReplaceChild("right",CubeListBuilder.create()
                    .texOffs(77,0).addBox(0F,0F,-4F,5,1,5)
                    .texOffs(98,0).addBox(0F,0F,1F,4,1,3),PartPose.offset(1F,20F,0F));
            }
            case "glassfin" -> {
                root.addOrReplaceChild("body",CubeListBuilder.create()
                    .texOffs(0,0).addBox(-1.5F,-2F,-3F,3,4,6)
                    .texOffs(19,0).addBox(-0.5F,-4F,-1F,1,2,4),PartPose.offset(0F,21F,0F));
                root.addOrReplaceChild("head",CubeListBuilder.create()
                    .texOffs(30,0).addBox(-1.5F,-2F,-2F,3,4,2),PartPose.offset(0F,21F,-3F));
                root.addOrReplaceChild("left",CubeListBuilder.create()
                    .texOffs(41,0).addBox(-0.5F,-1F,0F,1,2,3)
                    .texOffs(50,0).addBox(-0.5F,-3F,2F,1,2,2)
                    .texOffs(57,0).addBox(-0.5F,1F,2F,1,2,2),PartPose.offset(0F,21F,3F));
                root.addOrReplaceChild("right",CubeListBuilder.create()
                    .texOffs(64,0).addBox(-3F,0F,-1F,6,1,2),PartPose.offset(0F,22F,0F));
            }
            case "winter_hare" -> {
                root.addOrReplaceChild("body",CubeListBuilder.create()
                    .texOffs(0,0).addBox(-3F,-3F,-3F,6,6,8)
                    .texOffs(29,0).addBox(-2F,0F,-4F,4,4,2)
                    .texOffs(42,0).addBox(-4F,0F,1F,3,4,5)
                    .texOffs(59,0).addBox(1F,0F,1F,3,4,5)
                    .texOffs(76,0).addBox(-1F,-3F,5F,2,2,2),PartPose.offset(0F,20F,0F));
                root.addOrReplaceChild("head",CubeListBuilder.create()
                    .texOffs(85,0).addBox(-3F,-2F,-3F,6,5,5),PartPose.offset(0F,16F,-4F));
                root.addOrReplaceChild("left",CubeListBuilder.create()
                    .texOffs(108,0).addBox(-1F,-6F,-1F,2,6,2)
                    .texOffs(117,0).addBox(-0.5F,-5F,-1.1F,1,4,1)
                    .texOffs(0,15).addBox(-1F,-7F,-1F,2,1,2),PartPose.offset(-2F,14F,-4F));
                root.addOrReplaceChild("right",CubeListBuilder.create()
                    .texOffs(9,15).addBox(-1F,-6F,-1F,2,6,2)
                    .texOffs(18,15).addBox(-0.5F,-5F,-1.1F,1,4,1)
                    .texOffs(23,15).addBox(-1F,-7F,-1F,2,1,2),PartPose.offset(2F,14F,-4F));
            }
            case "cloud_ray" -> {
                root.addOrReplaceChild("body",CubeListBuilder.create()
                    .texOffs(0,0).addBox(-4F,-2F,-6F,8,4,12)
                    .texOffs(41,0).addBox(-3F,2F,-5F,6,1,9)
                    .texOffs(72,0).addBox(-1F,-1F,6F,2,2,10)
                    .texOffs(97,0).addBox(-0.5F,-0.5F,16F,1,1,5),PartPose.offset(0F,20F,0F));
                root.addOrReplaceChild("head",CubeListBuilder.create()
                    .texOffs(0,17).addBox(-4F,-1.5F,-3F,8,3,3)
                    .texOffs(23,17).addBox(-4F,-1F,-6F,1,1,3)
                    .texOffs(32,17).addBox(3F,-1F,-6F,1,1,3),PartPose.offset(0F,20F,-6F));
                root.addOrReplaceChild("left",CubeListBuilder.create()
                    .texOffs(41,17).addBox(-6F,-1F,-5F,6,2,10)
                    .texOffs(74,17).addBox(-10F,-0.5F,-2F,4,1,6)
                    .texOffs(95,17).addBox(-12F,-0.5F,1F,2,1,3),PartPose.offset(-4F,20F,0F));
                root.addOrReplaceChild("right",CubeListBuilder.create()
                    .texOffs(0,30).addBox(0F,-1F,-5F,6,2,10)
                    .texOffs(33,30).addBox(6F,-0.5F,-2F,4,1,6)
                    .texOffs(54,30).addBox(10F,-0.5F,1F,2,1,3),PartPose.offset(4F,20F,0F));
            }
        }
        return LayerDefinition.create(mesh,128,128);
    }
}
