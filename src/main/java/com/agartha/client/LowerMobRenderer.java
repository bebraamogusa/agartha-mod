package com.agartha.client;

import com.agartha.lower.LowerMobs;
import com.agartha.lower.LowerMonster;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Six original animated Lower Agartha silhouettes. Art UVs generated from the same cube schema. */
public final class LowerMobRenderer {
    private LowerMobRenderer() {}
    private static ModelLayerLocation layer(String id) {return new ModelLayerLocation(Identifier.fromNamespaceAndPath("agartha",id),"main");}
    private static Identifier texture(String id,boolean active){return Identifier.fromNamespaceAndPath("agartha","textures/entity/"+id+(active?"_active":"")+".png");}
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(layer("corrupted_guardian"),LowerMobRenderer::mesh_corrupted_guardian);
        event.registerLayerDefinition(layer("ice_wraith"),LowerMobRenderer::mesh_ice_wraith);
        event.registerLayerDefinition(layer("light_eater"),LowerMobRenderer::mesh_light_eater);
        event.registerLayerDefinition(layer("crystal_spider"),LowerMobRenderer::mesh_crystal_spider);
        event.registerLayerDefinition(layer("forgotten_automaton"),LowerMobRenderer::mesh_forgotten_automaton);
        event.registerLayerDefinition(layer("agartha_shadow"),LowerMobRenderer::mesh_agartha_shadow);
    }
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(LowerMobs.CORRUPTED_GUARDIAN.get(),c->new Renderer<>(c,"corrupted_guardian"));
        event.registerEntityRenderer(LowerMobs.ICE_WRAITH.get(),c->new Renderer<>(c,"ice_wraith"));
        event.registerEntityRenderer(LowerMobs.LIGHT_EATER.get(),c->new Renderer<>(c,"light_eater"));
        event.registerEntityRenderer(LowerMobs.CRYSTAL_SPIDER.get(),c->new Renderer<>(c,"crystal_spider"));
        event.registerEntityRenderer(LowerMobs.FORGOTTEN_AUTOMATON.get(),c->new Renderer<>(c,"forgotten_automaton"));
        event.registerEntityRenderer(LowerMobs.AGARTHA_SHADOW.get(),c->new Renderer<>(c,"agartha_shadow"));
    }
    private static final class State extends LivingEntityRenderState {boolean active;}
    private static final class Renderer<T extends LowerMonster> extends MobRenderer<T,State,MobModel> {
        private final String id;
        Renderer(EntityRendererProvider.Context c,String id){super(c,new MobModel(c.bakeLayer(layer(id)),id),id.equals("crystal_spider")?.65F:.40F);this.id=id;}
        @Override public State createRenderState(){return new State();}
        @Override public Identifier getTextureLocation(State state){return texture(id,state.active);}
        @Override public void extractRenderState(T entity,State state,float partialTick){super.extractRenderState(entity,state,partialTick);state.active=entity.specialActive();}
        @Override protected AABB getBoundingBoxForCulling(T e){return e.getBoundingBox().inflate(id.equals("crystal_spider")?.8D:.35D,.45D,.4D);}
        @Override protected int getBlockLightLevel(T e,BlockPos pos){
            int min=id.equals("ice_wraith")||id.equals("crystal_spider")?7:e.specialActive()?5:0;
            return Math.max(min,super.getBlockLightLevel(e,pos));
        }
    }
    private static final class MobModel extends EntityModel<State> {
        private final String id;
        private final ModelPart body,head;
        private final ModelPart leftArm,rightArm,leftLeg,rightLeg;
        private final ModelPart[] spiderLegs;
        MobModel(ModelPart root,String id){
            super(root,(id.equals("ice_wraith")||id.equals("crystal_spider"))?RenderTypes::entityTranslucent:RenderTypes::entityCutout);
            this.id=id;body=root.getChild("body");head=root.getChild("head");
            if(id.equals("crystal_spider")){
                leftArm=rightArm=leftLeg=rightLeg=null;
                spiderLegs=new ModelPart[8];for(int i=0;i<8;i++)spiderLegs[i]=root.getChild("leg"+i);
            }else{
                leftArm=root.getChild("left_arm");rightArm=root.getChild("right_arm");leftLeg=root.getChild("left_leg");rightLeg=root.getChild("right_leg");spiderLegs=null;
            }
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            head.xRot=Mth.clamp(s.xRot,-45F,45F)*((float)Math.PI/180F);
            head.yRot=Mth.clamp(s.yRot,-60F,60F)*((float)Math.PI/180F);
            float mot=Mth.cos(s.walkAnimationPos*.66F)*Mth.clamp(s.walkAnimationSpeed,0F,1F);
            if(spiderLegs!=null){
                for(int i=0;i<8;i++){
                    float side=i<4?-1F:1F;
                    float p=s.walkAnimationPos*.8F+i*(float)Math.PI*.52F;
                    spiderLegs[i].yRot+=side*.24F*Mth.cos(p)*Mth.clamp(s.walkAnimationSpeed,0F,1F);
                    spiderLegs[i].zRot+=side*.20F*Mth.sin(p)*Mth.clamp(s.walkAnimationSpeed,0F,1F);
                }
                if(s.active){body.y-=.7F;head.xRot-=.18F;}
                return;
            }
            leftLeg.xRot=mot;rightLeg.xRot=-mot;leftArm.xRot=-mot*.72F;rightArm.xRot=mot*.72F;
            if(id.equals("ice_wraith")){
                float bob=Mth.sin(s.ageInTicks*.12F)*1.1F;body.y+=bob;head.y+=bob;
                leftArm.y+=bob;rightArm.y+=bob;leftLeg.y+=bob;rightLeg.y+=bob;
                leftArm.zRot+=.15F*Mth.sin(s.ageInTicks*.17F);rightArm.zRot-=.15F*Mth.sin(s.ageInTicks*.17F);
                leftLeg.xRot=.18F;rightLeg.xRot=-.18F;
            }else if(id.equals("corrupted_guardian")&&s.active){
                leftArm.xRot=-1.05F;leftArm.yRot=-.35F;leftArm.zRot=.28F;
                rightArm.xRot=-.30F;
            }else if(id.equals("forgotten_automaton")&&s.active){
                rightArm.xRot=-1.10F+.15F*Mth.sin(s.ageInTicks*.2F);head.xRot+=.12F;
            }else if(id.equals("light_eater")&&s.active){
                leftArm.xRot=-.75F;rightArm.xRot=-.75F;head.xRot+=.22F;
            }else if(id.equals("agartha_shadow")&&s.active){
                rightArm.xRot=-1.04F;head.zRot=.13F*Mth.sin(s.ageInTicks*.11F);
            }
        }
    }
    private static LayerDefinition mesh_corrupted_guardian() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-9,-4,8,9,8).texOffs(33,0).addBox(-5,-8,-3,2,7,6).texOffs(50,0).addBox(3,-9,-3,2,5,6).texOffs(67,0).addBox(-5,-11,-1,3,4,3).texOffs(80,0).addBox(2,-10,0,2,3,3),PartPose.offset(0,-12,0));
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(91,0).addBox(-5,0,-3,10,14,6).texOffs(0,21).addBox(-6,0,-4,12,9,8).texOffs(41,21).addBox(-5,9,-3.8F,10,3,7).texOffs(76,21).addBox(-4.5F,12,-3.5F,9,3,7).texOffs(27,77).addBox(-2F,-5.25F,-2F,4,6,4),PartPose.offset(0,-8,0));
        PartDefinition p_left_arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(109,21).addBox(-2,0,-2,4,18,4).texOffs(0,44).addBox(-3.5F,-2,-3,7,5,6).texOffs(27,44).addBox(-3,2,-3,6,4,6).texOffs(52,44).addBox(-2.5F,12,-2.5F,5,6,5),PartPose.offsetAndRotation(7,-7,0,0,0,0.09F));
        PartDefinition p_left_leg=root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(73,44).addBox(-2,0,-2,4,17,4).texOffs(90,44).addBox(-2.5F,7,-2.5F,5,5,5).texOffs(0,66).addBox(-3,15,-3,6,4,7),PartPose.offset(3,5,0));
        PartDefinition p_right_arm=root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(27,66).addBox(-2,0,-2,4,18,4).texOffs(44,66).addBox(-3.5F,-2,-3,7,5,6).texOffs(71,66).addBox(-3,2,-3,6,4,6).texOffs(96,66).addBox(-2.5F,12,-2.5F,5,6,5),PartPose.offsetAndRotation(-7,-7,0,0,0,-0.09F));
        PartDefinition p_right_leg=root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(0,89).addBox(-2,0,-2,4,17,4).texOffs(17,89).addBox(-2.5F,7,-2.5F,5,5,5).texOffs(38,89).addBox(-3,15,-3,6,4,7),PartPose.offset(-3,5,0));
        PartDefinition p_shield=p_left_arm.addOrReplaceChild("shield",CubeListBuilder.create().texOffs(65,89).addBox(-4,-2,-1,8,12,2),PartPose.offset(0,9,-2.6F));
        return LayerDefinition.create(mesh,128,128);
    }
    private static LayerDefinition mesh_ice_wraith() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-7,-3.5F,8,8,7).texOffs(31,0).addBox(-5,-6,-2.5F,10,5,5).texOffs(62,0).addBox(-4,-9,-2,3,4,4).texOffs(77,0).addBox(2,-8,-1,3,3,4).texOffs(92,0).addBox(-5,-1,-3,2,5,5).texOffs(107,0).addBox(3,-1,-3,2,4,5),PartPose.offset(0,-2,0));
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,16).addBox(-4,0,-3,8,12,6).texOffs(29,16).addBox(-3,11,-2.5F,6,4,5).texOffs(52,16).addBox(-1.5F,15,-1.5F,3,3,3).texOffs(65,16).addBox(-3,10,1,2,7,3).texOffs(76,16).addBox(1,11,1,2,5,3),PartPose.offset(0,0,0));
        PartDefinition p_core=p_body.addOrReplaceChild("core",CubeListBuilder.create().texOffs(87,16).addBox(-2,-3,-1,4,6,3),PartPose.offset(0,5,-3.3F));
        PartDefinition p_left_arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(102,16).addBox(-1.5F,0,-1.5F,3,11,3).texOffs(115,16).addBox(-1,10,-1,2,4,2).texOffs(0,35).addBox(-1,13,-1,1,3,2),PartPose.offsetAndRotation(4.8F,2,0,0.12F,0,-0.27F));
        PartDefinition p_left_leg=root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(7,35).addBox(-1.5F,0,-1,3,5,3).texOffs(20,35).addBox(-1,5,0,2,3,2),PartPose.offsetAndRotation(1.7F,13,0,0,0,0.22F));
        PartDefinition p_right_arm=root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(29,35).addBox(-1.5F,0,-1.5F,3,11,3).texOffs(42,35).addBox(-1,10,-1,2,4,2).texOffs(51,35).addBox(-1,13,-1,1,3,2),PartPose.offsetAndRotation(-4.8F,2,0,0.12F,0,0.27F));
        PartDefinition p_right_leg=root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(58,35).addBox(-1.5F,0,-1,3,5,3).texOffs(71,35).addBox(-1,5,0,2,3,2),PartPose.offsetAndRotation(-1.7F,13,0,0,0,-0.22F));
        return LayerDefinition.create(mesh,128,64);
    }
    private static LayerDefinition mesh_light_eater() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-3,-7,-3,6,7,6).texOffs(25,0).addBox(-3.5F,-6,-2,7,5,5).texOffs(50,0).addBox(-2.5F,-8,-1,5,2,4),PartPose.offset(0,-5,-1.5F));
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(69,0).addBox(-3,0,-2.5F,6,13,5).texOffs(92,0).addBox(-4,1,-2,8,6,4),PartPose.offset(0,-5,0));
        PartDefinition p_left_arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(0,19).addBox(-1.5F,0,-1.5F,3,16,3).texOffs(13,19).addBox(-1,15,-2,2,5,3).texOffs(24,19).addBox(-1.5F,19,-2,1,4,2).texOffs(31,19).addBox(0.5F,19,-1.5F,1,5,1),PartPose.offsetAndRotation(4.5F,-4,0,0,0,0.13F));
        PartDefinition p_left_leg=root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(36,19).addBox(-1.5F,0,-1.5F,3,15,3).texOffs(49,19).addBox(-1.5F,13,-2.5F,3,3,5),PartPose.offset(2,8,0));
        PartDefinition p_right_arm=root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(66,19).addBox(-1.5F,0,-1.5F,3,16,3).texOffs(79,19).addBox(-1,15,-2,2,5,3).texOffs(90,19).addBox(-1.5F,19,-2,1,4,2).texOffs(97,19).addBox(0.5F,19,-1.5F,1,5,1),PartPose.offsetAndRotation(-4.5F,-4,0,0,0,-0.13F));
        PartDefinition p_right_leg=root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(102,19).addBox(-1.5F,0,-1.5F,3,15,3).texOffs(0,39).addBox(-1.5F,13,-2.5F,3,3,5),PartPose.offset(-2,8,0));
        return LayerDefinition.create(mesh,128,64);
    }
    private static LayerDefinition mesh_crystal_spider() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,0).addBox(-5,-4,-5,10,7,12).texOffs(45,0).addBox(-4,-6,-2,8,4,9).texOffs(80,0).addBox(-3,-8,-1,6,4,6).texOffs(105,0).addBox(-4,-7,4,3,4,4).texOffs(0,20).addBox(1,-7,4,3,4,4).texOffs(15,20).addBox(-4,1,-3,8,3,9),PartPose.offset(0,17,4));
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(50,20).addBox(-3.5F,-3,-3,7,5,6).texOffs(77,20).addBox(-3,0,-5,2,2,3).texOffs(88,20).addBox(1,0,-5,2,2,3),PartPose.offset(0,18,-5));
        PartDefinition p_leg0=root.addOrReplaceChild("leg0",CubeListBuilder.create().texOffs(99,20).addBox(-7,-1,-1,7,2,2).texOffs(0,33).addBox(-7,-1.25F,-1.25F,4,3,3),PartPose.offsetAndRotation(-4.5F,17.5F,-4,0,1.0F,0.33F));
        PartDefinition p_tip0=p_leg0.addOrReplaceChild("tip0",CubeListBuilder.create().texOffs(15,33).addBox(-8,-1,-1,8,2,2).texOffs(36,33).addBox(-8,-0.5F,-1,2,1,2),PartPose.offsetAndRotation(-6.7F,0,0,0,0,-0.97F));
        PartDefinition p_leg1=root.addOrReplaceChild("leg1",CubeListBuilder.create().texOffs(45,33).addBox(-7,-1,-1,7,2,2).texOffs(64,33).addBox(-7,-1.25F,-1.25F,4,3,3),PartPose.offsetAndRotation(-4.5F,17.5F,-1,0,0.33999999999999997F,0.33F));
        PartDefinition p_tip1=p_leg1.addOrReplaceChild("tip1",CubeListBuilder.create().texOffs(79,33).addBox(-8,-1,-1,8,2,2).texOffs(100,33).addBox(-8,-0.5F,-1,2,1,2),PartPose.offsetAndRotation(-6.7F,0,0,0,0,-0.97F));
        PartDefinition p_leg2=root.addOrReplaceChild("leg2",CubeListBuilder.create().texOffs(109,33).addBox(-7,-1,-1,7,2,2).texOffs(0,40).addBox(-7,-1.25F,-1.25F,4,3,3),PartPose.offsetAndRotation(-4.5F,17.5F,2,0,-0.32000000000000006F,0.33F));
        PartDefinition p_tip2=p_leg2.addOrReplaceChild("tip2",CubeListBuilder.create().texOffs(15,40).addBox(-8,-1,-1,8,2,2).texOffs(36,40).addBox(-8,-0.5F,-1,2,1,2),PartPose.offsetAndRotation(-6.7F,0,0,0,0,-0.97F));
        PartDefinition p_leg3=root.addOrReplaceChild("leg3",CubeListBuilder.create().texOffs(45,40).addBox(-7,-1,-1,7,2,2).texOffs(64,40).addBox(-7,-1.25F,-1.25F,4,3,3),PartPose.offsetAndRotation(-4.5F,17.5F,5,0,-0.98F,0.33F));
        PartDefinition p_tip3=p_leg3.addOrReplaceChild("tip3",CubeListBuilder.create().texOffs(79,40).addBox(-8,-1,-1,8,2,2).texOffs(100,40).addBox(-8,-0.5F,-1,2,1,2),PartPose.offsetAndRotation(-6.7F,0,0,0,0,-0.97F));
        PartDefinition p_leg4=root.addOrReplaceChild("leg4",CubeListBuilder.create().texOffs(109,40).addBox(0,-1,-1,7,2,2).texOffs(0,47).addBox(3,-1.25F,-1.25F,4,3,3),PartPose.offsetAndRotation(4.5F,17.5F,-4,0,-1.0F,-0.33F));
        PartDefinition p_tip4=p_leg4.addOrReplaceChild("tip4",CubeListBuilder.create().texOffs(15,47).addBox(0,-1,-1,8,2,2).texOffs(36,47).addBox(6,-0.5F,-1,2,1,2),PartPose.offsetAndRotation(6.7F,0,0,0,0,0.97F));
        PartDefinition p_leg5=root.addOrReplaceChild("leg5",CubeListBuilder.create().texOffs(45,47).addBox(0,-1,-1,7,2,2).texOffs(64,47).addBox(3,-1.25F,-1.25F,4,3,3),PartPose.offsetAndRotation(4.5F,17.5F,-1,0,-0.33999999999999997F,-0.33F));
        PartDefinition p_tip5=p_leg5.addOrReplaceChild("tip5",CubeListBuilder.create().texOffs(79,47).addBox(0,-1,-1,8,2,2).texOffs(100,47).addBox(6,-0.5F,-1,2,1,2),PartPose.offsetAndRotation(6.7F,0,0,0,0,0.97F));
        PartDefinition p_leg6=root.addOrReplaceChild("leg6",CubeListBuilder.create().texOffs(109,47).addBox(0,-1,-1,7,2,2).texOffs(0,54).addBox(3,-1.25F,-1.25F,4,3,3),PartPose.offsetAndRotation(4.5F,17.5F,2,0,0.32000000000000006F,-0.33F));
        PartDefinition p_tip6=p_leg6.addOrReplaceChild("tip6",CubeListBuilder.create().texOffs(15,54).addBox(0,-1,-1,8,2,2).texOffs(36,54).addBox(6,-0.5F,-1,2,1,2),PartPose.offsetAndRotation(6.7F,0,0,0,0,0.97F));
        PartDefinition p_leg7=root.addOrReplaceChild("leg7",CubeListBuilder.create().texOffs(45,54).addBox(0,-1,-1,7,2,2).texOffs(64,54).addBox(3,-1.25F,-1.25F,4,3,3),PartPose.offsetAndRotation(4.5F,17.5F,5,0,0.98F,-0.33F));
        PartDefinition p_tip7=p_leg7.addOrReplaceChild("tip7",CubeListBuilder.create().texOffs(79,54).addBox(0,-1,-1,8,2,2).texOffs(100,54).addBox(6,-0.5F,-1,2,1,2),PartPose.offsetAndRotation(6.7F,0,0,0,0,0.97F));
        return LayerDefinition.create(mesh,128,64);
    }
    private static LayerDefinition mesh_forgotten_automaton() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-7,-4,8,8,8).texOffs(33,0).addBox(-5,-5,-3,2,4,6).texOffs(50,0).addBox(3,-5,-3,2,4,6).texOffs(67,0).addBox(-3,-10,-1,6,3,4),PartPose.offset(0,-12,0));
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,17).addBox(-6,0,-4,12,15,8).texOffs(41,17).addBox(-7,1,-3,14,5,6).texOffs(82,17).addBox(-4.5F,13,-3.5F,9,3,7).texOffs(54,41).addBox(-1.5F,-2.25F,-1.5F,3,3,3),PartPose.offset(0,-10,0));
        PartDefinition p_left_arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(0,41).addBox(-3,-1,-3,6,5,6).texOffs(25,41).addBox(-3.5F,3,-3.5F,7,3,7).texOffs(54,41).addBox(-1.5F,6,-1.5F,3,7,3).texOffs(67,41).addBox(-2.5F,12,-2.5F,5,7,5),PartPose.offsetAndRotation(8,-8,0,0,0,0.08F));
        PartDefinition p_left_leg=root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(88,41).addBox(-2.5F,0,-2.5F,5,12,5).texOffs(0,59).addBox(-3,10,-3,6,6,6).texOffs(25,59).addBox(-3.5F,15,-4,7,4,8),PartPose.offset(3.4F,5,0));
        PartDefinition p_right_arm=root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(56,59).addBox(-3,-1,-3,6,5,6).texOffs(81,59).addBox(-3.5F,3,-3.5F,7,3,7).texOffs(110,59).addBox(-1.5F,6,-1.5F,3,7,3).texOffs(0,72).addBox(-2.5F,12,-2.5F,5,7,5),PartPose.offsetAndRotation(-8,-8,0,0,0,-0.08F));
        PartDefinition p_right_leg=root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(21,72).addBox(-2.5F,0,-2.5F,5,12,5).texOffs(42,72).addBox(-3,10,-3,6,6,6).texOffs(67,72).addBox(-3.5F,15,-4,7,4,8),PartPose.offset(-3.4F,5,0));
        return LayerDefinition.create(mesh,128,128);
    }
    private static LayerDefinition mesh_agartha_shadow() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-7,-3.5F,8,8,7).texOffs(31,0).addBox(-3,-6.5F,-4.25F,6,7,1).texOffs(46,0).addBox(-4.2F,-4,-3.2F,2,6,5).texOffs(61,0).addBox(2.2F,-4,-3.2F,2,5,5),PartPose.offset(0,-3,-0.4F));
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(76,0).addBox(-3.5F,0,-2.5F,7,13,5).texOffs(101,0).addBox(-4,1,1,8,14,2).texOffs(0,19).addBox(-4.5F,10,1,3,10,2).texOffs(11,19).addBox(-1.5F,10,1,3,6,2).texOffs(22,19).addBox(1.5F,10,1,3,8,2),PartPose.offset(0,-3,0));
        PartDefinition p_left_arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(33,19).addBox(-1.5F,0,-1.5F,3,12,3).texOffs(46,19).addBox(-1,11,-1,2,3,2),PartPose.offsetAndRotation(4,-1,0,0,0,0.1F));
        PartDefinition p_left_leg=root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(55,19).addBox(-1.5F,0,-1.5F,3,13,3).texOffs(68,19).addBox(-1.5F,11,-2,3,3,4),PartPose.offset(1.8F,10,0));
        PartDefinition p_right_arm=root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(83,19).addBox(-1.5F,0,-1.5F,3,12,3).texOffs(96,19).addBox(-1,11,-1,2,3,2),PartPose.offsetAndRotation(-4,-1,0,0,0,-0.1F));
        PartDefinition p_right_leg=root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(105,19).addBox(-1.5F,0,-1.5F,3,13,3).texOffs(0,36).addBox(-1.5F,11,-2,3,3,4),PartPose.offset(-1.8F,10,0));
        return LayerDefinition.create(mesh,128,64);
    }
}
