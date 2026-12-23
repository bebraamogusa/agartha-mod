package com.agartha.client;

import com.agartha.sun.SunBoss;
import com.agartha.sun.SunEcho;
import com.agartha.sun.SunRegistries;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Three unique world-scale boss models and a rendered item-wielding mirrored humanoid. */
public final class SunBossRenderers {
    private SunBossRenderers() {}
    private static ModelLayerLocation layer(String id){return new ModelLayerLocation(Identifier.fromNamespaceAndPath("agartha",id),"main");}
    private static Identifier texture(String id,boolean active){return Identifier.fromNamespaceAndPath("agartha","textures/entity/"+id+(active?"_active":"")+".png");}
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event){
        event.registerLayerDefinition(layer("helion"),SunBossRenderers::mesh_helion);
        event.registerLayerDefinition(layer("skald"),SunBossRenderers::mesh_skald);
        event.registerLayerDefinition(layer("nameless"),SunBossRenderers::mesh_nameless);
        event.registerLayerDefinition(layer("sun_echo"),()->LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,32));
    }
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(SunRegistries.HELION.get(),c->new BossRenderer(c,"helion"));
        event.registerEntityRenderer(SunRegistries.SKALD.get(),c->new BossRenderer(c,"skald"));
        event.registerEntityRenderer(SunRegistries.NAMELESS.get(),c->new BossRenderer(c,"nameless"));
        event.registerEntityRenderer(SunRegistries.SUN_ECHO.get(),EchoRenderer::new);
    }
    private static final class State extends LivingEntityRenderState{
        int phase,telegraph,nodeMask;boolean core;String attack="IDLE";
        boolean active(){return phase>=2||telegraph>0||core;}
    }
    private static final class BossRenderer extends MobRenderer<SunBoss,State,BossModel>{
        private final String id;
        BossRenderer(EntityRendererProvider.Context c,String id){super(c,new BossModel(c.bakeLayer(layer(id)),id),id.equals("skald")?1.5F:1F);this.id=id;}
        @Override public State createRenderState(){return new State();}
        @Override public Identifier getTextureLocation(State state){return texture(id,state.active());}
        @Override public void extractRenderState(SunBoss boss,State state,float partial){
            super.extractRenderState(boss,state,partial);state.phase=boss.phase();state.telegraph=boss.telegraphTicks();state.nodeMask=boss.nodeMask();state.core=boss.coreOpen();state.attack=boss.attack().name();
        }
        @Override protected AABB getBoundingBoxForCulling(SunBoss e){return e.getBoundingBox().inflate(id.equals("skald")?8D:2D,1.5D,id.equals("skald")?8D:2D);}
        @Override protected int getBlockLightLevel(SunBoss e,BlockPos p){return Math.max(id.equals("helion")?10:id.equals("skald")?6:3,super.getBlockLightLevel(e,p));}
    }
    private static final class EchoRenderer extends HumanoidMobRenderer<SunEcho,HumanoidRenderState,HumanoidModel<HumanoidRenderState>>{
        EchoRenderer(EntityRendererProvider.Context c){super(c,new HumanoidModel<HumanoidRenderState>(c.bakeLayer(layer("sun_echo"))),.3F);}
        @Override public HumanoidRenderState createRenderState(){return new HumanoidRenderState();}
        @Override public Identifier getTextureLocation(HumanoidRenderState s){return texture("sun_echo",false);}
    }
    private static final class BossModel extends EntityModel<State>{
        private final String id;
        private final ModelPart head,body,leftArm,rightArm,leftLeg,rightLeg;
        private final ModelPart halo,leftPlate,rightPlate,core,cape;
        private final ModelPart[] segments;
        BossModel(ModelPart root,String id){
            super(root);this.id=id;head=root.getChild("head");
            if(id.equals("skald")){
                body=leftArm=rightArm=leftLeg=rightLeg=halo=leftPlate=rightPlate=core=cape=null;
                segments=new ModelPart[9];for(int i=0;i<9;i++)segments[i]=root.getChild("segment"+i);
            }else{
                segments=null;body=root.getChild("body");leftArm=root.getChild("left_arm");rightArm=root.getChild("right_arm");leftLeg=root.getChild("left_leg");rightLeg=root.getChild("right_leg");
                if(id.equals("helion")){halo=head.getChild("halo");leftPlate=body.getChild("left_plate");rightPlate=body.getChild("right_plate");core=body.getChild("core");cape=null;}
                else{halo=leftPlate=rightPlate=core=null;cape=root.getChild("cape");}
            }
        }
        @Override public void setupAnim(State state){
            super.setupAnim(state);
            head.xRot=Mth.clamp(state.xRot,-35F,35F)*((float)Math.PI/180F);
            head.yRot=Mth.clamp(state.yRot,-50F,50F)*((float)Math.PI/180F);
            float walk=Mth.cos(state.walkAnimationPos*.45F)*Mth.clamp(state.walkAnimationSpeed,0F,1F);
            if(segments!=null){
                float phase=state.ageInTicks*.11F;
                float amp=state.phase>1?4.5F:2.5F;
                for(int i=0;i<segments.length;i++){
                    ModelPart seg=segments[i];float t=phase-i*.43F,tail=(i+1F)/segments.length;
                    seg.x+=Mth.sin(t)*amp*tail;seg.y+=Mth.sin(t+.5F)*tail*1.1F;seg.yRot+=Mth.cos(t)*.18F*tail;
                }
                head.yRot+=.12F*Mth.sin(phase+.35F);head.xRot+=state.attack.equals("BURROW")?.28F:state.telegraph>0?-.22F:0;
                return;
            }
            leftLeg.xRot=walk*.55F;rightLeg.xRot=-walk*.55F;leftArm.xRot=-walk*.4F;rightArm.xRot=walk*.4F;
            if(id.equals("helion")){
                halo.yRot+=state.ageInTicks*(state.phase>=2?.045F:.012F);halo.zRot+=.09F*Mth.sin(state.ageInTicks*.06F);
                if(state.phase>=2){
                    float open=state.core?10F:5F;
                    leftPlate.x+=open;rightPlate.x-=open;
                    leftPlate.zRot+=.24F;rightPlate.zRot-=.24F;
                    float bob=1.5F*Mth.sin(state.ageInTicks*.10F);leftPlate.y+=bob;rightPlate.y-=bob;
                    leftPlate.yRot+=.12F*Mth.sin(state.ageInTicks*.09F);rightPlate.yRot-=.12F*Mth.sin(state.ageInTicks*.09F);
                    core.zRot+=.15F*Mth.sin(state.ageInTicks*.07F);
                }
                if(state.telegraph>0){leftArm.xRot=-1.05F;rightArm.xRot=-1.05F;leftArm.zRot+=.2F;rightArm.zRot-=.2F;}
                else if(state.attack.equals("SLAM")){leftArm.xRot=-1.5F;rightArm.xRot=-1.5F;}
            }else{
                cape.xRot+=.10F+.14F*Mth.sin(state.ageInTicks*.1F)+.12F*Mth.clamp(state.walkAnimationSpeed,0F,1F);
                cape.yRot+=.10F*Mth.sin(state.ageInTicks*.08F);
                if(state.telegraph>0){leftArm.xRot=-1F;rightArm.xRot=-1.3F;head.zRot=.13F;}
                if(state.attack.equals("MIRROR")){leftArm.zRot+=.35F;rightArm.zRot-=.35F;}
            }
        }
    }
    private static LayerDefinition mesh_helion() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-8,-12,-6,16,16,12).texOffs(57,0).addBox(-11,-9,-5,22,10,10).texOffs(122,0).addBox(-5,-15,-5,10,22,10),PartPose.offset(0,-42,0));
        PartDefinition p_halo=p_head.addOrReplaceChild("halo",CubeListBuilder.create().texOffs(163,0).addBox(-16,-2,-2,6,4,4).texOffs(184,0).addBox(10,-2,-2,6,4,4).texOffs(205,0).addBox(-2,-2,-16,4,4,6).texOffs(226,0).addBox(-2,-2,10,4,4,6).texOffs(0,33).addBox(-2,-16,-2,4,6,4).texOffs(17,33).addBox(-2,10,-2,4,6,4).texOffs(34,33).addBox(-11,-12,-2,3,7,3).texOffs(47,33).addBox(8,-12,-2,3,7,3),PartPose.offset(0,-4,0));
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(60,33).addBox(-10,1,-6,20,29,12).texOffs(125,33).addBox(-12,1,-5,24,7,10).texOffs(194,33).addBox(-9,19,-6,18,6,12).texOffs(0,75).addBox(-10,26,-6,20,5,12),PartPose.offset(0,-32,0));
        PartDefinition p_core=p_body.addOrReplaceChild("core",CubeListBuilder.create().texOffs(65,75).addBox(-5,-7,-3,10,14,6).texOffs(98,75).addBox(-7,-5,-2,14,10,4),PartPose.offset(0,13,-8.2F));
        PartDefinition p_left_plate=p_body.addOrReplaceChild("left_plate",CubeListBuilder.create().texOffs(135,75).addBox(-5,-8,-4,10,15,8).texOffs(172,75).addBox(-5,5,-4,10,4,7),PartPose.offset(7,10,-5.5F));
        PartDefinition p_left_arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(207,75).addBox(-6,-4,-6,12,7,12).texOffs(0,99).addBox(-6,2,-5.5F,12,6,11).texOffs(47,99).addBox(-4,8,-4,8,7,8).texOffs(80,99).addBox(-4,15,-4,8,11,8).texOffs(113,99).addBox(-5,26,-5,10,11,10),PartPose.offsetAndRotation(18,-28,0,0,0,0.08F));
        PartDefinition p_left_leg=root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(154,99).addBox(-5,0,-5,10,10,10).texOffs(195,99).addBox(-5,9,-5,10,8,10).texOffs(0,121).addBox(-6,11,-6,12,7,12).texOffs(49,121).addBox(-5,17,-6,10,7,12).texOffs(94,121).addBox(-6,23,-7,12,5,14),PartPose.offset(6.3F,-4,0));
        PartDefinition p_right_plate=p_body.addOrReplaceChild("right_plate",CubeListBuilder.create().texOffs(147,121).addBox(-5,-8,-4,10,15,8).texOffs(184,121).addBox(-5,5,-4,10,4,7),PartPose.offset(-7,10,-5.5F));
        PartDefinition p_right_arm=root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(0,145).addBox(-6,-4,-6,12,7,12).texOffs(49,145).addBox(-6,2,-5.5F,12,6,11).texOffs(96,145).addBox(-4,8,-4,8,7,8).texOffs(129,145).addBox(-4,15,-4,8,11,8).texOffs(162,145).addBox(-5,26,-5,10,11,10),PartPose.offsetAndRotation(-18,-28,0,0,0,-0.08F));
        PartDefinition p_right_leg=root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(203,145).addBox(-5,0,-5,10,10,10).texOffs(0,167).addBox(-5,9,-5,10,8,10).texOffs(41,167).addBox(-6,11,-6,12,7,12).texOffs(90,167).addBox(-5,17,-6,10,7,12).texOffs(135,167).addBox(-6,23,-7,12,5,14),PartPose.offset(-6.3F,-4,0));
        return LayerDefinition.create(mesh,256,256);
    }
    private static LayerDefinition mesh_skald() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-8,-12,-7,16,14,17).texOffs(67,0).addBox(-6,-8,-15,12,8,12).texOffs(116,0).addBox(-4,-6,-22,8,5,9).texOffs(151,0).addBox(-5,-1,-18,10,4,14).texOffs(200,0).addBox(-3,-0.5F,-22,6,3,7).texOffs(227,0).addBox(-8,-17,1,3,9,6).texOffs(0,32).addBox(-9,-20,4,3,7,5).texOffs(17,32).addBox(5,-16,1,3,8,6).texOffs(36,32).addBox(6,-19,4,3,7,5).texOffs(53,32).addBox(-2,-17,-1,4,6,5).texOffs(72,32).addBox(-9,-8,-2,3,6,10).texOffs(99,32).addBox(6,-8,-2,3,6,10).texOffs(126,32).addBox(-5,-2,-19,2,5,2).texOffs(135,32).addBox(3,-2,-19,2,5,2).texOffs(144,32).addBox(-3,0,-21,1,3,2).texOffs(151,32).addBox(2,0,-21,1,3,2),PartPose.offset(0,2,-12));
        PartDefinition p_segment0=root.addOrReplaceChild("segment0",CubeListBuilder.create().texOffs(158,32).addBox(-8.0F,-10.0F,-10.0F,16,20,20).texOffs(231,32).addBox(-2,-16.0F,-4.0F,5,8,6).texOffs(0,73).addBox(-2,-15.0F,4.0F,5,5,5),PartPose.offset(0,3.0F,7));
        PartDefinition p_segment1=root.addOrReplaceChild("segment1",CubeListBuilder.create().texOffs(21,73).addBox(-10.0F,-9.0F,-10.0F,20,18,20).texOffs(102,73).addBox(-2,-15.0F,-4.0F,6,8,6).texOffs(127,73).addBox(-3,-13.0F,4.0F,6,4,5),PartPose.offset(0,6.3F,24));
        PartDefinition p_segment2=root.addOrReplaceChild("segment2",CubeListBuilder.create().texOffs(150,73).addBox(-10.0F,-8.5F,-10.0F,20,17,20).texOffs(231,73).addBox(-2,-13.5F,-4.0F,6,7,6).texOffs(0,112).addBox(-3,-12.5F,4.0F,6,4,5),PartPose.offset(0,9.35F,41));
        PartDefinition p_segment3=root.addOrReplaceChild("segment3",CubeListBuilder.create().texOffs(23,112).addBox(-9.0F,-7.5F,-9.5F,18,15,19).texOffs(98,112).addBox(-2,-12.5F,-3.8F,6,7,6).texOffs(123,112).addBox(-3,-10.5F,3.8F,6,3,4),PartPose.offset(0,10.65F,57));
        PartDefinition p_segment4=root.addOrReplaceChild("segment4",CubeListBuilder.create().texOffs(144,112).addBox(-8.0F,-6.5F,-9.0F,16,13,18).texOffs(213,112).addBox(-2,-10.5F,-3.6F,5,6,6).texOffs(236,112).addBox(-2,-9.5F,3.6F,5,3,4),PartPose.offset(0,11.95F,73));
        PartDefinition p_segment5=root.addOrReplaceChild("segment5",CubeListBuilder.create().texOffs(0,147).addBox(-6.5F,-5.5F,-8.0F,13,11,16).texOffs(59,147).addBox(-1,-8.5F,-3.2F,4,5,5).texOffs(78,147).addBox(-2,-7.5F,3.2F,4,3,4),PartPose.offset(0,13.25F,87));
        PartDefinition p_segment6=root.addOrReplaceChild("segment6",CubeListBuilder.create().texOffs(95,147).addBox(-5.0F,-4.5F,-7.0F,10,9,14).texOffs(144,147).addBox(-1,-7.5F,-2.8F,3,5,4),PartPose.offset(0,13.75F,99));
        PartDefinition p_segment7=root.addOrReplaceChild("segment7",CubeListBuilder.create().texOffs(159,147).addBox(-3.5F,-3.5F,-6.0F,7,7,12).texOffs(198,147).addBox(-1,-6.5F,-2.4F,2,5,4),PartPose.offset(0,14.25F,109));
        PartDefinition p_segment8=root.addOrReplaceChild("segment8",CubeListBuilder.create().texOffs(211,147).addBox(-2.0F,-2.5F,-6.0F,4,5,12).texOffs(0,175).addBox(-1,-5.5F,-2.4F,2,5,4),PartPose.offset(0,14.75F,119));
        return LayerDefinition.create(mesh,256,256);
    }
    private static LayerDefinition mesh_nameless() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-5,-9,-4.5F,10,10,9).texOffs(39,0).addBox(-4,-7.5F,-5.0F,8,7,1).texOffs(58,0).addBox(-5,-13,-3,3,7,6).texOffs(77,0).addBox(-5,-16,-1,2,4,3).texOffs(88,0).addBox(2,-12,-2,3,6,5).texOffs(105,0).addBox(3,-13,0,2,3,3),PartPose.offset(0,-20,-0.5F));
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,20).addBox(-5,0,-3.5F,10,21,7).texOffs(35,20).addBox(-6,0,-3,12,6,6).texOffs(72,20).addBox(-5,5,-4,10,11,8).texOffs(0,49).addBox(-4,17,-4,8,5,8),PartPose.offset(0,-17,0));
        PartDefinition p_cape=root.addOrReplaceChild("cape",CubeListBuilder.create().texOffs(33,49).addBox(-8,1,0,16,18,3).texOffs(72,49).addBox(-9,13,0,5,15,3).texOffs(89,49).addBox(-4,17,0,4,14,3).texOffs(104,49).addBox(0,17,0,4,16,3).texOffs(0,71).addBox(4,17,0,5,10,3).texOffs(17,71).addBox(-9,4,-1,2,17,5).texOffs(32,71).addBox(7,4,-1,2,14,5),PartPose.offsetAndRotation(0,-16,3,0.1F,0,0));
        PartDefinition p_left_arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(47,71).addBox(-3,-1,-3,6,6,6).texOffs(72,71).addBox(-3,4,-3,6,3,6).texOffs(97,71).addBox(-2,7,-2,4,12,4).texOffs(0,94).addBox(-2,19,-2,4,6,4),PartPose.offsetAndRotation(7,-15,0,0,0,0.08F));
        PartDefinition p_left_leg=root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(17,94).addBox(-2.5F,0,-2.5F,5,13,5).texOffs(38,94).addBox(-3,10,-3,6,5,6).texOffs(63,94).addBox(-2.5F,14,-2.5F,5,5,5).texOffs(84,94).addBox(-3,17,-3,6,3,7),PartPose.offset(3,4,0));
        PartDefinition p_right_arm=root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(0,113).addBox(-3,-1,-3,6,6,6).texOffs(25,113).addBox(-3,4,-3,6,3,6).texOffs(50,113).addBox(-2,7,-2,4,12,4).texOffs(67,113).addBox(-2,19,-2,4,6,4),PartPose.offsetAndRotation(-7,-15,0,0,0,-0.08F));
        PartDefinition p_right_leg=root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(84,113).addBox(-2.5F,0,-2.5F,5,13,5).texOffs(0,132).addBox(-3,10,-3,6,5,6).texOffs(25,132).addBox(-2.5F,14,-2.5F,5,5,5).texOffs(46,132).addBox(-3,17,-3,6,3,7),PartPose.offset(-3,4,0));
        return LayerDefinition.create(mesh,128,256);
    }
}
