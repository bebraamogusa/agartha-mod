package com.agartha.client;

import com.agartha.sun.SunBoss;
import com.agartha.sun.SunEcho;
import com.agartha.sun.SunRegistries;
import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Three original silhouettes, articulated joints and attack-specific poses; no gameplay hitbox changes. */
public final class SunBossRenderers {
    private SunBossRenderers(){}
    private static ModelLayerLocation layer(String id){return new ModelLayerLocation(Identifier.fromNamespaceAndPath("agartha",id),"main");}
    private static Identifier texture(String id,boolean active){return Identifier.fromNamespaceAndPath("agartha","textures/entity/"+id+(active?"_active":"")+".png");}
    private static Identifier glow(String id,boolean active){return Identifier.fromNamespaceAndPath("agartha","textures/entity/"+id+(active?"_active":"")+"_glow.png");}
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
        boolean active(){return telegraph>0||phase>=2||core;}
        boolean windup(){return telegraph>0&&!attack.equals("IDLE");}
    }
    private static final class BossRenderer extends MobRenderer<SunBoss,State,BossModel>{
        private final String id;
        BossRenderer(EntityRendererProvider.Context c,String id){
            super(c,new BossModel(c.bakeLayer(layer(id)),id),id.equals("skald")?1.35F:id.equals("helion")?1.15F:.65F);
            this.id=id;
            // Sparse authored masks: only eyes, selected gems and core, not the entire model glowing.
            addLayer(new RenderLayer<State,BossModel>(this){
                @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,State state,float yRot,float xRot){
                    if(state.isInvisible)return;
                    collector.order(1).submitModel(getParentModel(),state,pose,RenderTypes.eyes(glow(id,state.active())),LightCoordsUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY,state.outlineColor,null);
                }
            });
        }
        @Override public State createRenderState(){return new State();}
        @Override public Identifier getTextureLocation(State state){return texture(id,state.active());}
        @Override public void extractRenderState(SunBoss boss,State state,float partial){
            super.extractRenderState(boss,state,partial);state.phase=boss.phase();state.telegraph=boss.telegraphTicks();state.nodeMask=boss.nodeMask();state.core=boss.coreOpen();state.attack=boss.attack().name();
        }
        @Override protected AABB getBoundingBoxForCulling(SunBoss e){return e.getBoundingBox().inflate(id.equals("skald")?9D:2.5D,2D,id.equals("skald")?9D:2.5D);}
        @Override protected int getBlockLightLevel(SunBoss e,BlockPos p){return Math.max(id.equals("helion")?10:id.equals("skald")?7:6,super.getBlockLightLevel(e,p));}
    }
    private static final class EchoRenderer extends HumanoidMobRenderer<SunEcho,HumanoidRenderState,HumanoidModel<HumanoidRenderState>>{
        EchoRenderer(EntityRendererProvider.Context c){super(c,new HumanoidModel<HumanoidRenderState>(c.bakeLayer(layer("sun_echo"))),.3F);}
        @Override public HumanoidRenderState createRenderState(){return new HumanoidRenderState();}
        @Override public Identifier getTextureLocation(HumanoidRenderState s){return texture("sun_echo",false);}
    }
    private static final class BossModel extends EntityModel<State>{
        private final String id;
        private final ModelPart head,body,leftArm,rightArm,leftLeg,rightLeg;
        private final ModelPart halo,leftPlate,rightPlate,core,cape,jaw,weapon,crown;
        private final ModelPart leftFore,rightFore,leftShin,rightShin,leftRobe,rightRobe;
        private final ModelPart[] segments;
        BossModel(ModelPart root,String id){
            super(root);this.id=id;head=root.getChild("head");
            if(id.equals("skald")){
                jaw=head.getChild("jaw");
                body=leftArm=rightArm=leftLeg=rightLeg=halo=leftPlate=rightPlate=core=cape=weapon=crown=null;
                leftFore=rightFore=leftShin=rightShin=leftRobe=rightRobe=null;
                segments=new ModelPart[9];ModelPart parent=root;
                for(int i=0;i<segments.length;i++){segments[i]=parent.getChild("segment"+i);parent=segments[i];}
            }else{
                segments=null;jaw=null;body=root.getChild("body");leftArm=root.getChild("left_arm");rightArm=root.getChild("right_arm");leftLeg=root.getChild("left_leg");rightLeg=root.getChild("right_leg");
                if(id.equals("helion")){
                    halo=head.getChild("halo");leftPlate=body.getChild("left_plate");rightPlate=body.getChild("right_plate");core=body.getChild("core");
                    leftFore=leftArm.getChild("fore");rightFore=rightArm.getChild("fore");leftShin=leftLeg.getChild("shin");rightShin=rightLeg.getChild("shin");
                    cape=weapon=crown=leftRobe=rightRobe=null;
                }else{
                    halo=leftPlate=rightPlate=core=leftFore=rightFore=leftShin=rightShin=null;
                    cape=root.getChild("cape");weapon=rightArm.getChild("weapon");crown=head.getChild("crown");leftRobe=root.getChild("left_robe");rightRobe=root.getChild("right_robe");
                }
            }
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s); // resets previous-frame pose; no accumulating segment offsets
            head.xRot=Mth.clamp(s.xRot,-35F,35F)*Mth.DEG_TO_RAD;
            head.yRot=Mth.clamp(s.yRot,-50F,50F)*Mth.DEG_TO_RAD;
            float walk=Mth.cos(s.walkAnimationPos*.45F)*Mth.clamp(s.walkAnimationSpeed,0F,1F);
            float t=s.ageInTicks,wind=s.windup()?(.44F+.56F*Mth.clamp((34F-s.telegraph)/18F,0,1)):0;
            if(segments!=null){
                // Low-amplitude angles propagate along an unbroken jointed spine. Tail bends rather than floating apart.
                float wave=t*.11F;
                float amp=s.phase>1?.115F:.075F;
                if(s.attack.equals("SKALD_FROST_WAKE"))amp*=1.8F;
                if(s.attack.equals("SKALD_ICE_WALL"))amp*=.65F;
                for(int i=0;i<segments.length;i++){
                    ModelPart seg=segments[i];float f=(i+1F)/segments.length;
                    seg.yRot+=Mth.sin(wave-i*.72F)*amp*(.3F+.7F*f);
                    seg.xRot+=Mth.sin(wave*.65F-i*.66F)*.018F*f;
                }
                head.yRot+=.07F*Mth.sin(wave+.35F);
                jaw.xRot=.06F+.025F*Mth.sin(t*.16F);
                switch(s.attack){
                    case "BURROW" -> {head.xRot+=.33F*wind;jaw.xRot+=.1F*wind;segments[0].xRot-=.12F*wind;}
                    case "SKALD_ICE_WALL", "BLIZZARD" -> {head.xRot-=.32F*wind;jaw.xRot+=.68F*wind;segments[0].xRot-=.1F*wind;}
                    case "SKALD_FROST_WAKE" -> {head.xRot-=.1F*wind;jaw.xRot+=.48F*wind;}
                    case "SLAM" -> {head.xRot+=.26F*wind;jaw.xRot+=.28F*wind;}
                    default -> {}
                }
                return;
            }
            leftLeg.xRot=walk*.38F;rightLeg.xRot=-walk*.38F;leftArm.xRot=-walk*.32F;rightArm.xRot=walk*.32F;
            if(id.equals("helion")){
                leftShin.xRot=Mth.clamp(-walk*.23F,0,.22F);rightShin.xRot=Mth.clamp(walk*.23F,0,.22F);
                halo.zRot=t*(s.phase>=2?.028F:.009F);halo.yRot=.12F*Mth.sin(t*.055F);
                float open=s.core?7F:s.phase>=2?3F:0F;
                if(s.attack.equals("HELION_FLARE")||s.attack.equals("RAY"))open=Math.max(open,wind*4F);
                leftPlate.x+=open;rightPlate.x-=open;leftPlate.zRot-=open*.034F;rightPlate.zRot+=open*.034F;
                core.zRot+=.06F*Mth.sin(t*.07F);core.xScale=core.yScale=1F+(s.core?.075F:.025F)*Mth.sin(t*.20F);
                switch(s.attack){
                    case "HELION_SOLAR_CROSS" -> {leftArm.zRot-=.92F*wind;rightArm.zRot+=.92F*wind;leftArm.xRot-=.55F*wind;rightArm.xRot-=.55F*wind;leftFore.xRot-=.32F*wind;rightFore.xRot-=.32F*wind;}
                    case "HELION_FLARE", "RING" -> {leftArm.xRot-=1.00F*wind;rightArm.xRot-=1.00F*wind;leftArm.zRot-=.45F*wind;rightArm.zRot+=.45F*wind;leftFore.xRot-=.40F*wind;rightFore.xRot-=.40F*wind;}
                    case "RAY" -> {rightArm.xRot-=1.30F*wind;leftArm.xRot-=.65F*wind;rightFore.xRot-=.2F*wind;leftFore.xRot-=.4F*wind;}
                    case "SLAM" -> {leftArm.xRot-=1.8F*wind;rightArm.xRot-=1.8F*wind;leftFore.xRot-=.3F*wind;rightFore.xRot-=.3F*wind;}
                    default -> {}
                }
            }else{
                leftRobe.xRot=walk*.15F;rightRobe.xRot=-walk*.15F;
                cape.xRot+=.10F+.14F*Mth.sin(t*.10F)+.15F*Mth.clamp(s.walkAnimationSpeed,0F,1F);cape.yRot+=.07F*Mth.sin(t*.08F);
                crown.yRot+=.025F*Mth.sin(t*.09F);
                switch(s.attack){
                    case "NAMELESS_SCYTHE" -> {rightArm.zRot+=.85F*wind;rightArm.xRot-=.8F*wind;weapon.yRot+=.45F*wind;weapon.zRot-=.44F*wind;leftArm.xRot-=.3F*wind;cape.yRot+=.26F*wind;}
                    case "NAMELESS_ECLIPSE", "NULL_FIELD" -> {leftArm.xRot-=1.35F*wind;rightArm.xRot-=.75F*wind;rightArm.zRot+=.28F*wind;cape.xRot+=.24F*wind;cape.yRot+=.20F*wind;head.zRot=.06F*wind;}
                    case "MIRROR" -> {leftArm.zRot-=.72F*wind;rightArm.zRot+=.65F*wind;leftArm.xRot-=.7F*wind;rightArm.xRot-=.7F*wind;}
                    case "RAY", "SLAM", "RING" -> {rightArm.xRot-=1.15F*wind;leftArm.xRot-=.6F*wind;rightArm.zRot+=.22F*wind;}
                    default -> {}
                }
            }
        }
    }


    private static LayerDefinition mesh_helion() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        // head: solar_helmet, solar_face, solar_gold, solar_joint, solar_crystal
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(65,0).addBox(-7,-12,-6,14,13,12).texOffs(90,118).addBox(-6,-9.2F,-7,12,10,2).texOffs(199,101).addBox(-8,-12.3F,-5,16,3,10).texOffs(108,101).addBox(-4,1,-4,8,7,8).texOffs(119,118).addBox(-2,-17,-3,4,5,6).texOffs(131,132).addBox(-1,-19,-2,2,2,4),PartPose.offset(0,-40,0));
        // halo: pivot
        PartDefinition p_head_halo=p_head.addOrReplaceChild("halo",CubeListBuilder.create(),PartPose.offset(0,-6,7));
        // arc0: solar_halo, solar_crystal
        PartDefinition p_head_halo_arc0=p_head_halo.addOrReplaceChild("arc0",CubeListBuilder.create().texOffs(144,132).addBox(-5,-1,-1.5F,10,2,3).texOffs(179,118).addBox(-1,-2,-2,2,4,4),PartPose.offset(0F,-13.2F,0));
        // arc1: solar_halo, solar_crystal
        PartDefinition p_head_halo_arc1=p_head_halo.addOrReplaceChild("arc1",CubeListBuilder.create().texOffs(171,132).addBox(-5,-1,-1.5F,10,2,3).texOffs(192,118).addBox(-1,-2,-2,2,4,4),PartPose.offsetAndRotation(9.33381F,-9.33381F,0,0,0,0.785398F));
        // arc2: solar_halo, solar_crystal
        PartDefinition p_head_halo_arc2=p_head_halo.addOrReplaceChild("arc2",CubeListBuilder.create().texOffs(198,132).addBox(-5,-1,-1.5F,10,2,3).texOffs(205,118).addBox(-1,-2,-2,2,4,4),PartPose.offsetAndRotation(13.2F,-8.08267e-16F,0,0,0,1.5708F));
        // arc3: solar_halo, solar_crystal
        PartDefinition p_head_halo_arc3=p_head_halo.addOrReplaceChild("arc3",CubeListBuilder.create().texOffs(225,132).addBox(-5,-1,-1.5F,10,2,3).texOffs(218,118).addBox(-1,-2,-2,2,4,4),PartPose.offsetAndRotation(9.33381F,9.33381F,0,0,0,2.35619F));
        // arc4: solar_halo, solar_crystal
        PartDefinition p_head_halo_arc4=p_head_halo.addOrReplaceChild("arc4",CubeListBuilder.create().texOffs(0,141).addBox(-5,-1,-1.5F,10,2,3).texOffs(231,118).addBox(-1,-2,-2,2,4,4),PartPose.offsetAndRotation(1.61653e-15F,13.2F,0,0,0,3.14159F));
        // arc5: solar_halo, solar_crystal
        PartDefinition p_head_halo_arc5=p_head_halo.addOrReplaceChild("arc5",CubeListBuilder.create().texOffs(27,141).addBox(-5,-1,-1.5F,10,2,3).texOffs(0,132).addBox(-1,-2,-2,2,4,4),PartPose.offsetAndRotation(-9.33381F,9.33381F,0,0,0,3.92699F));
        // arc6: solar_halo, solar_crystal
        PartDefinition p_head_halo_arc6=p_head_halo.addOrReplaceChild("arc6",CubeListBuilder.create().texOffs(54,141).addBox(-5,-1,-1.5F,10,2,3).texOffs(13,132).addBox(-1,-2,-2,2,4,4),PartPose.offsetAndRotation(-13.2F,2.4248e-15F,0,0,0,4.71239F));
        // arc7: solar_halo, solar_crystal
        PartDefinition p_head_halo_arc7=p_head_halo.addOrReplaceChild("arc7",CubeListBuilder.create().texOffs(81,141).addBox(-5,-1,-1.5F,10,2,3).texOffs(26,132).addBox(-1,-2,-2,2,4,4),PartPose.offsetAndRotation(-9.33381F,-9.33381F,0,0,0,5.49779F));
        // body: solar_armor, solar_joint, solar_gold, solar_belt, solar_crystal
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,0).addBox(-10,0,-6,20,27,12).texOffs(66,62).addBox(-7,24,-5,14,8,10).texOffs(39,101).addBox(-12,1,-5,24,5,10).texOffs(140,118).addBox(-8,23,-7,16,5,3).texOffs(150,141).addBox(-3,24,-8,6,3,2),PartPose.offset(0,-32,0));
        // housing: solar_frame
        PartDefinition p_body_housing=p_body.addOrReplaceChild("housing",CubeListBuilder.create().texOffs(192,0).addBox(-8,-9,-1,16,18,3),PartPose.offset(0,12,-7));
        // core: solar_core
        PartDefinition p_body_core=p_body.addOrReplaceChild("core",CubeListBuilder.create().texOffs(161,82).addBox(-5,-7,-1,10,14,3),PartPose.offset(0,12,-9));
        // left_plate: solar_shutter, solar_gold
        PartDefinition p_body_left_plate=p_body.addOrReplaceChild("left_plate",CubeListBuilder.create().texOffs(107,82).addBox(-5,-8,-1,10,15,3).texOffs(108,141).addBox(-4,7,-0.5F,8,3,2),PartPose.offset(6,11,-11));
        // right_plate: solar_shutter, solar_gold
        PartDefinition p_body_right_plate=p_body.addOrReplaceChild("right_plate",CubeListBuilder.create().texOffs(134,82).addBox(-5,-8,-1,10,15,3).texOffs(129,141).addBox(-4,7,-0.5F,8,3,2),PartPose.offset(-6,11,-11));
        // left_arm: solar_shoulder, solar_joint, solar_armor
        PartDefinition p_left_arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(74,40).addBox(-6,-4,-5.5F,12,8,11).texOffs(118,0).addBox(-5,3,-4,10,14,8).texOffs(141,101).addBox(-5.5F,4,-5.2F,11,11,3),PartPose.offsetAndRotation(15,-28,0,0,0,-0.1F));
        // fore: solar_gold, solar_armor, solar_gauntlet, solar_crystal
        PartDefinition p_left_arm_fore=p_left_arm.addOrReplaceChild("fore",CubeListBuilder.create().texOffs(188,82).addBox(-4.5F,-2,-5,9,6,10).texOffs(41,82).addBox(-4,4,-4,8,10,8).texOffs(209,62).addBox(-5,14,-5,10,8,10).texOffs(97,132).addBox(-3,15,-6,6,4,2),PartPose.offset(0,17,0));
        // left_leg: solar_joint, solar_armor
        PartDefinition p_left_leg=root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(0,62).addBox(-4,0,-4,8,11,8).texOffs(168,40).addBox(-5,3,-5,10,9,10),PartPose.offset(6,-2,0));
        // shin: solar_armor, solar_gold, solar_boot
        PartDefinition p_left_leg_shin=p_left_leg.addOrReplaceChild("shin",CubeListBuilder.create().texOffs(0,40).addBox(-4.5F,-2,-4.5F,9,12,9).texOffs(39,132).addBox(-5.5F,-2.35F,-6,11,4,3).texOffs(115,62).addBox(-5,10,-7,10,5,13).texOffs(0,118).addBox(-5.5F,9,-6.7F,11,2,11),PartPose.offset(0,11,0));
        // right_arm: solar_shoulder, solar_joint, solar_armor
        PartDefinition p_right_arm=root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(121,40).addBox(-6,-4,-5.5F,12,8,11).texOffs(155,0).addBox(-5,3,-4,10,14,8).texOffs(170,101).addBox(-5.5F,4,-5.2F,11,11,3),PartPose.offsetAndRotation(-15,-28,0,0,0,0.1F));
        // fore: solar_gold, solar_armor, solar_gauntlet, solar_crystal
        PartDefinition p_right_arm_fore=p_right_arm.addOrReplaceChild("fore",CubeListBuilder.create().texOffs(0,101).addBox(-4.5F,-2,-5,9,6,10).texOffs(74,82).addBox(-4,4,-4,8,10,8).texOffs(0,82).addBox(-5,14,-5,10,8,10).texOffs(114,132).addBox(-3,15,-6,6,4,2),PartPose.offset(0,17,0));
        // right_leg: solar_joint, solar_armor
        PartDefinition p_right_leg=root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(33,62).addBox(-4,0,-4,8,11,8).texOffs(209,40).addBox(-5,3,-5,10,9,10),PartPose.offset(-6,-2,0));
        // shin: solar_armor, solar_gold, solar_boot
        PartDefinition p_right_leg_shin=p_right_leg.addOrReplaceChild("shin",CubeListBuilder.create().texOffs(37,40).addBox(-4.5F,-2,-4.5F,9,12,9).texOffs(68,132).addBox(-5.5F,-2.35F,-6,11,4,3).texOffs(162,62).addBox(-5,10,-7,10,5,13).texOffs(45,118).addBox(-5.5F,9,-6.7F,11,2,11),PartPose.offset(0,11,0));
        return LayerDefinition.create(mesh,256,256);
    }

    private static LayerDefinition mesh_skald() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        // head: ice_skull, ice_muzzle, ice_eye, ice_crystal, ice_neck, frost_fang
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(144,34).addBox(-8,-10,-6,16,14,13).texOffs(0,90).addBox(-6,-7.2F,-17,12,9,12).texOffs(211,148).addBox(-4.5F,-4,-21,9,6,5).texOffs(85,148).addBox(6,-7,-12,3,3,9).texOffs(95,174).addBox(5.5F,-8.5F,-13.4F,3,2,2).texOffs(110,148).addBox(-9,-7,-12,3,3,9).texOffs(106,174).addBox(-8.5F,-8.5F,-13.4F,3,2,2).texOffs(50,162).addBox(-2,-14,0,4,5,6).texOffs(49,90).addBox(-4,-2,1,8,11,10).texOffs(13,174).addBox(-5,1,-17.5F,2,3,2).texOffs(67,174).addBox(-5.8F,0.4F,-20.3F,1,3,2).texOffs(22,174).addBox(3,1,-17.5F,2,3,2).texOffs(74,174).addBox(4.6F,0.4F,-20.3F,1,3,2),PartPose.offset(0,-3,-9));
        // left_eye_brow: ice_armor
        PartDefinition p_head_left_eye_brow=p_head.addOrReplaceChild("left_eye_brow",CubeListBuilder.create().texOffs(0,162).addBox(-2,-1,-1.5F,4,3,8),PartPose.offsetAndRotation(7,-9,-12,0,0,-0.3F));
        // left_horn: ice_crystal
        PartDefinition p_head_left_horn=p_head.addOrReplaceChild("left_horn",CubeListBuilder.create().texOffs(160,148).addBox(-2,-8,-1,4,8,4).texOffs(234,162).addBox(-1.5F,-12,-0.5F,3,4,3).texOffs(31,174).addBox(-1,-15,0,2,3,2),PartPose.offsetAndRotation(7,-8,1,-0.28F,0.2F,0.33F));
        // left_frill: ice_frill
        PartDefinition p_head_left_frill=p_head.addOrReplaceChild("left_frill",CubeListBuilder.create().texOffs(86,112).addBox(-1,-6,-3,2,10,8),PartPose.offsetAndRotation(7,-1,3,0,0,0.35F));
        // right_eye_brow: ice_armor
        PartDefinition p_head_right_eye_brow=p_head.addOrReplaceChild("right_eye_brow",CubeListBuilder.create().texOffs(25,162).addBox(-2,-1,-1.5F,4,3,8),PartPose.offsetAndRotation(-7,-9,-12,0,0,0.3F));
        // right_horn: ice_crystal
        PartDefinition p_head_right_horn=p_head.addOrReplaceChild("right_horn",CubeListBuilder.create().texOffs(177,148).addBox(-2,-8,-1,4,8,4).texOffs(0,174).addBox(-1.5F,-12,-0.5F,3,4,3).texOffs(40,174).addBox(-1,-15,0,2,3,2),PartPose.offsetAndRotation(-7,-8,1,-0.28F,-0.2F,-0.33F));
        // right_frill: ice_frill
        PartDefinition p_head_right_frill=p_head.addOrReplaceChild("right_frill",CubeListBuilder.create().texOffs(107,112).addBox(-1,-6,-3,2,10,8),PartPose.offsetAndRotation(-7,-1,3,0,0,-0.35F));
        // jaw: ice_jaw, frost_fang
        PartDefinition p_head_jaw=p_head.addOrReplaceChild("jaw",CubeListBuilder.create().texOffs(176,90).addBox(-5.5F,-1,-15,11,4,14).texOffs(209,162).addBox(-4,-0.8F,-18,8,3,4).texOffs(81,174).addBox(-4.7F,-2.9F,-14.5F,1,3,2).texOffs(49,174).addBox(-4.8F,-2.8F,-8.5F,2,3,2).texOffs(88,174).addBox(3.3F,-2.9F,-14.5F,1,3,2).texOffs(58,174).addBox(3.2F,-2.8F,-8.5F,2,3,2),PartPose.offset(0,3,-5));
        // segment0: ice_scale, ice_armor, ice_crystal
        PartDefinition p_segment0=root.addOrReplaceChild("segment0",CubeListBuilder.create().texOffs(132,0).addBox(-7F,-7.5F,-8F,14,15,16).texOffs(0,63).addBox(-9F,-5.5F,-7.75F,18,11,15).texOffs(171,112).addBox(-2.5F,-9.5F,-7F,5,3,14).texOffs(101,131).addBox(-1.5F,-14.85F,-6F,3,9,5),PartPose.offset(0,8,4));
        // rfin: ice_frill
        PartDefinition p_segment0_rfin=p_segment0.addOrReplaceChild("rfin",CubeListBuilder.create().texOffs(178,131).addBox(-1,-2,-3,2,7,6),PartPose.offsetAndRotation(-9F,-1,1,0,0,-0.3F));
        // lfin: ice_frill
        PartDefinition p_segment0_lfin=p_segment0.addOrReplaceChild("lfin",CubeListBuilder.create().texOffs(195,131).addBox(-1,-2,-3,2,7,6),PartPose.offsetAndRotation(9F,-1,1,0,0,0.3F));
        // segment1: ice_scale, ice_armor, ice_crystal
        PartDefinition p_segment0_segment1=p_segment0.addOrReplaceChild("segment1",CubeListBuilder.create().texOffs(0,0).addBox(-8F,-8F,-8.5F,16,16,17).texOffs(0,34).addBox(-10F,-6F,-8.25F,20,12,16).texOffs(0,112).addBox(-3F,-10F,-7.5F,6,3,15).texOffs(212,131).addBox(-1.5F,-14.35F,-6.5F,3,8,5),PartPose.offset(0,0.55F,14));
        // rfin: ice_frill
        PartDefinition p_segment0_segment1_rfin=p_segment0_segment1.addOrReplaceChild("rfin",CubeListBuilder.create().texOffs(229,131).addBox(-1,-2,-3,2,7,6),PartPose.offsetAndRotation(-10F,-1,1,0,0,-0.3F));
        // lfin: ice_frill
        PartDefinition p_segment0_segment1_lfin=p_segment0_segment1.addOrReplaceChild("lfin",CubeListBuilder.create().texOffs(0,148).addBox(-1,-2,-3,2,7,6),PartPose.offsetAndRotation(10F,-1,1,0,0,0.3F));
        // segment2: ice_scale, ice_armor, ice_crystal
        PartDefinition p_segment0_segment1_segment2=p_segment0_segment1.addOrReplaceChild("segment2",CubeListBuilder.create().texOffs(67,0).addBox(-7.5F,-7.5F,-8.5F,15,15,17).texOffs(73,34).addBox(-9.5F,-5.5F,-8.25F,19,11,16).texOffs(43,112).addBox(-3F,-9.5F,-7.5F,6,3,15).texOffs(194,148).addBox(-1.5F,-12.85F,-6.5F,3,7,5),PartPose.offset(0,0.55F,15));
        // rfin: ice_frill
        PartDefinition p_segment0_segment1_segment2_rfin=p_segment0_segment1_segment2.addOrReplaceChild("rfin",CubeListBuilder.create().texOffs(17,148).addBox(-1,-2,-3,2,7,6),PartPose.offsetAndRotation(-9.5F,-1,1,0,0,-0.3F));
        // lfin: ice_frill
        PartDefinition p_segment0_segment1_segment2_lfin=p_segment0_segment1_segment2.addOrReplaceChild("lfin",CubeListBuilder.create().texOffs(34,148).addBox(-1,-2,-3,2,7,6),PartPose.offsetAndRotation(9.5F,-1,1,0,0,0.3F));
        // segment3: ice_scale, ice_armor, ice_crystal
        PartDefinition p_segment0_segment1_segment2_segment3=p_segment0_segment1_segment2.addOrReplaceChild("segment3",CubeListBuilder.create().texOffs(193,0).addBox(-6.5F,-7F,-8F,13,14,16).texOffs(67,63).addBox(-8.5F,-5F,-7.75F,17,10,15).texOffs(210,112).addBox(-2.5F,-9F,-7F,5,3,14).texOffs(92,162).addBox(-1.5F,-11.35F,-6F,3,6,5),PartPose.offset(0,0.55F,15));
        // rfin: ice_frill
        PartDefinition p_segment0_segment1_segment2_segment3_rfin=p_segment0_segment1_segment2_segment3.addOrReplaceChild("rfin",CubeListBuilder.create().texOffs(51,148).addBox(-1,-2,-3,2,7,6),PartPose.offsetAndRotation(-8.5F,-1,1,0,0,-0.3F));
        // lfin: ice_frill
        PartDefinition p_segment0_segment1_segment2_segment3_lfin=p_segment0_segment1_segment2_segment3.addOrReplaceChild("lfin",CubeListBuilder.create().texOffs(68,148).addBox(-1,-2,-3,2,7,6),PartPose.offsetAndRotation(8.5F,-1,1,0,0,0.3F));
        // segment4: ice_scale, ice_armor, ice_crystal
        PartDefinition p_segment0_segment1_segment2_segment3_segment4=p_segment0_segment1_segment2_segment3.addOrReplaceChild("segment4",CubeListBuilder.create().texOffs(203,34).addBox(-5.5F,-6F,-7.5F,11,12,15).texOffs(179,63).addBox(-7.5F,-4F,-7.25F,15,8,14).texOffs(0,131).addBox(-2.5F,-8F,-6.5F,5,3,13).texOffs(109,162).addBox(-1.5F,-9.35F,-5.5F,3,5,5),PartPose.offset(0,0.55F,14));
        // segment5: ice_scale, ice_armor, ice_crystal
        PartDefinition p_segment0_segment1_segment2_segment3_segment4_segment5=p_segment0_segment1_segment2_segment3_segment4.addOrReplaceChild("segment5",CubeListBuilder.create().texOffs(132,63).addBox(-4.5F,-5F,-7F,9,10,14).texOffs(123,90).addBox(-6.5F,-3F,-6.75F,13,6,13).texOffs(68,131).addBox(-2F,-7F,-6F,4,3,12).texOffs(181,162).addBox(-1.5F,-7.35F,-5F,3,4,4),PartPose.offset(0,0.7F,13));
        // segment6: ice_scale, ice_armor, ice_crystal
        PartDefinition p_segment0_segment1_segment2_segment3_segment4_segment5_segment6=p_segment0_segment1_segment2_segment3_segment4_segment5.addOrReplaceChild("segment6",CubeListBuilder.create().texOffs(86,90).addBox(-3F,-4F,-6F,6,8,12).texOffs(128,112).addBox(-5F,-3F,-5.75F,10,6,11).texOffs(151,131).addBox(-1.5F,-6F,-5F,3,3,10).texOffs(196,162).addBox(-1F,-6.35F,-4F,2,4,4),PartPose.offset(0,0.7F,12));
        // segment7: ice_scale, ice_armor
        PartDefinition p_segment0_segment1_segment2_segment3_segment4_segment5_segment6_segment7=p_segment0_segment1_segment2_segment3_segment4_segment5_segment6.addOrReplaceChild("segment7",CubeListBuilder.create().texOffs(37,131).addBox(-2.5F,-3F,-5F,5,6,10).texOffs(118,131).addBox(-3.5F,-2F,-4.75F,7,4,9).texOffs(71,162).addBox(-1F,-5F,-4F,2,3,8),PartPose.offset(0,0.7F,10));
        // segment8: ice_scale, ice_armor
        PartDefinition p_segment0_segment1_segment2_segment3_segment4_segment5_segment6_segment7_segment8=p_segment0_segment1_segment2_segment3_segment4_segment5_segment6_segment7.addOrReplaceChild("segment8",CubeListBuilder.create().texOffs(135,148).addBox(-2F,-2F,-4F,4,4,8).texOffs(139,162).addBox(-1F,-4F,-3F,2,3,6),PartPose.offset(0,0.7F,8));
        // tail_fluke: ice_frill, ice_crystal
        PartDefinition p_segment0_segment1_segment2_segment3_segment4_segment5_segment6_segment7_segment8_tail_fluke=p_segment0_segment1_segment2_segment3_segment4_segment5_segment6_segment7_segment8.addOrReplaceChild("tail_fluke",CubeListBuilder.create().texOffs(156,162).addBox(-3,-1,-1,6,2,6).texOffs(126,162).addBox(-1,-3,2,2,6,4),PartPose.offset(0,0,4));
        return LayerDefinition.create(mesh,256,256);
    }

    private static LayerDefinition mesh_nameless() {
        MeshDefinition mesh=new MeshDefinition();
        PartDefinition root=mesh.getRoot();
        // head: void_hood, void_mask, void_trim
        PartDefinition p_head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(97,0).addBox(-5.5F,-10,-3.8F,11,11,9).texOffs(62,62).addBox(-5,-8,-6,10,8,3).texOffs(193,43).addBox(-6.5F,-12.4F,-4.4F,13,3,10).texOffs(224,0).addBox(-7,-10.3F,-4.6F,2,9,9).texOffs(0,43).addBox(5,-10.3F,-4.6F,2,9,9),PartPose.offset(0,-20,0));
        // crown: pivot
        PartDefinition p_head_crown=p_head.addOrReplaceChild("crown",CubeListBuilder.create(),PartPose.offset(0,-5,7));
        // arc0: void_halo, void_gold
        PartDefinition p_head_crown_arc0=p_head_crown.addOrReplaceChild("arc0",CubeListBuilder.create().texOffs(24,87).addBox(-3,-2,-1.5F,6,3,3).texOffs(158,87).addBox(-2,-3,-0.8F,4,1,2),PartPose.offsetAndRotation(-7.80116F,6.87764F,0,0,0,-2.29336F));
        // arc1: void_halo, void_gold
        PartDefinition p_head_crown_arc1=p_head_crown.addOrReplaceChild("arc1",CubeListBuilder.create().texOffs(43,87).addBox(-3,-2,-1.5F,6,3,3).texOffs(171,87).addBox(-2,-3,-0.8F,4,1,2),PartPose.offsetAndRotation(-10.3795F,-0.653021F,0,0,0,-1.50796F));
        // arc2: void_halo, void_gold
        PartDefinition p_head_crown_arc2=p_head_crown.addOrReplaceChild("arc2",CubeListBuilder.create().texOffs(62,87).addBox(-3,-2,-1.5F,6,3,3).texOffs(184,87).addBox(-2,-3,-0.8F,4,1,2),PartPose.offsetAndRotation(-6.87764F,-7.80116F,0,0,0,-0.722566F));
        // arc3: void_halo, void_gold
        PartDefinition p_head_crown_arc3=p_head_crown.addOrReplaceChild("arc3",CubeListBuilder.create().texOffs(81,87).addBox(-3,-2,-1.5F,6,3,3).texOffs(197,87).addBox(-2,-3,-0.8F,4,1,2),PartPose.offset(0F,-10.4F,0));
        // arc4: void_halo, void_gold
        PartDefinition p_head_crown_arc4=p_head_crown.addOrReplaceChild("arc4",CubeListBuilder.create().texOffs(100,87).addBox(-3,-2,-1.5F,6,3,3).texOffs(210,87).addBox(-2,-3,-0.8F,4,1,2),PartPose.offsetAndRotation(6.62921F,-8.01334F,0,0,0,0.69115F));
        // arc5: void_halo, void_gold
        PartDefinition p_head_crown_arc5=p_head_crown.addOrReplaceChild("arc5",CubeListBuilder.create().texOffs(119,87).addBox(-3,-2,-1.5F,6,3,3).texOffs(223,87).addBox(-2,-3,-0.8F,4,1,2),PartPose.offsetAndRotation(10.1495F,-2.26869F,0,0,0,1.35088F));
        // fracture: void_gem
        PartDefinition p_head_crown_fracture=p_head_crown.addOrReplaceChild("fracture",CubeListBuilder.create().texOffs(0,87).addBox(-1,-2,-1,3,4,3),PartPose.offsetAndRotation(10.5F,7,0,0,0,0.4F));
        // body: void_cloth, void_mantle, void_chest, void_belt
        PartDefinition p_body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(9,0).addBox(-5,0,-3,10,21,6).texOffs(152,43).addBox(-6,-1,-4,12,6,8).texOffs(0,62).addBox(-4,5,-4,8,11,2).texOffs(21,62).addBox(-6,16,-4,12,4,8),PartPose.offset(0,-17,0));
        // left_arm: void_mantle, void_cloth, void_gauntlet, void_trim
        PartDefinition p_left_arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(98,43).addBox(-3,-3,-3.3F,6,8,7).texOffs(36,43).addBox(-2,4,-2,4,13,4).texOffs(50,76).addBox(-2.5F,17.4F,-2.5F,5,5,5).texOffs(0,76).addBox(-3,14,-3.2F,6,4,6).texOffs(194,62).addBox(-4,-5,-3.6F,8,3,7),PartPose.offsetAndRotation(8,-14,0,0,0,-0.1F));
        // fractured_mantle: void_mantle, void_blade, void_gold, void_robe
        PartDefinition p_left_arm_fractured_mantle=p_left_arm.addOrReplaceChild("fractured_mantle",CubeListBuilder.create().texOffs(89,62).addBox(-1,-1,-3.1F,7,5,6).texOffs(135,76).addBox(1,-5,-2,4,5,4).texOffs(138,87).addBox(3,-9,-1,2,4,2).texOffs(170,62).addBox(4,3.2F,0.25F,3,8,3),PartPose.offsetAndRotation(3,-4,0,0,0,-0.28F));
        // left_leg: void_cloth, void_boot
        PartDefinition p_left_leg=root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(42,0).addBox(-2.5F,0,-2.5F,5,18,5).texOffs(116,62).addBox(-3,17,-3.5F,6,4,7),PartPose.offset(3,3,0));
        // left_robe: void_robe
        PartDefinition p_left_robe=root.addOrReplaceChild("left_robe",CubeListBuilder.create().texOffs(186,0).addBox(-3,0,-1.5F,6,16,3).texOffs(221,76).addBox(-3.3F,16,-1.7F,4,4,3),PartPose.offset(3.25F,2,-3));
        // right_arm: void_mantle, void_cloth, void_gauntlet, void_trim
        PartDefinition p_right_arm=root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(125,43).addBox(-3,-3,-3.3F,6,8,7).texOffs(53,43).addBox(-2,4,-2,4,13,4).texOffs(71,76).addBox(-2.5F,17.4F,-2.5F,5,5,5).texOffs(25,76).addBox(-3,14,-3.2F,6,4,6).texOffs(225,62).addBox(-4,-5,-3.6F,8,3,7),PartPose.offsetAndRotation(-8,-14,0,0,0,0.1F));
        // weapon: void_staff, void_gold, void_blade, void_gem
        PartDefinition p_right_arm_weapon=p_right_arm.addOrReplaceChild("weapon",CubeListBuilder.create().texOffs(0,0).addBox(-1,-27,-1,2,40,2).texOffs(152,76).addBox(-2,-26,-2,4,5,4).texOffs(195,76).addBox(-2,9.3F,-2,4,4,4).texOffs(92,76).addBox(-4,-30,-1.5F,4,7,3).texOffs(107,76).addBox(-8,-32,-1.5F,4,7,3).texOffs(169,76).addBox(-12,-31,-1.5F,4,6,3).texOffs(122,76).addBox(-15,-28,-1.5F,3,7,3).texOffs(183,62).addBox(-17,-24,-1.5F,2,8,3).texOffs(212,76).addBox(-18,-19,-1.5F,1,5,3).texOffs(147,87).addBox(-3.1F,-29,-3,3,3,2),PartPose.offsetAndRotation(0,20,-1.25F,0,0,-0.23F));
        // right_leg: void_cloth, void_boot
        PartDefinition p_right_leg=root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(63,0).addBox(-2.5F,0,-2.5F,5,18,5).texOffs(143,62).addBox(-3,17,-3.5F,6,4,7),PartPose.offset(-3,3,0));
        // right_robe: void_robe
        PartDefinition p_right_robe=root.addOrReplaceChild("right_robe",CubeListBuilder.create().texOffs(205,0).addBox(-3,0,-1.5F,6,16,3).texOffs(236,76).addBox(-3.3F,16,-1.7F,4,4,3),PartPose.offset(-3.25F,2,-3));
        // cape: void_cape
        PartDefinition p_cape=root.addOrReplaceChild("cape",CubeListBuilder.create().texOffs(138,0).addBox(-8,0,-1,16,18,2),PartPose.offsetAndRotation(0,-15,4,0.1F,0,0));
        // left_wing: void_cape
        PartDefinition p_cape_left_wing=p_cape.addOrReplaceChild("left_wing",CubeListBuilder.create().texOffs(84,0).addBox(-3,0,-1,4,19,2).texOffs(13,87).addBox(-3,19,-1,3,5,2),PartPose.offsetAndRotation(-7,1,0.4F,0,0.2F,-0.18F));
        // right_wing: void_cape
        PartDefinition p_cape_right_wing=p_cape.addOrReplaceChild("right_wing",CubeListBuilder.create().texOffs(70,43).addBox(-1,0,-1,5,15,2).texOffs(184,76).addBox(1,15,-1,3,7,2),PartPose.offsetAndRotation(7,0,0.4F,0,-0.25F,0.25F));
        // left_tail: void_cape
        PartDefinition p_cape_left_tail=p_cape.addOrReplaceChild("left_tail",CubeListBuilder.create().texOffs(23,43).addBox(-2,0,-1,4,16,2),PartPose.offsetAndRotation(-5,18,0.15F,0,0,-0.06F));
        // center_tail: void_cape
        PartDefinition p_cape_center_tail=p_cape.addOrReplaceChild("center_tail",CubeListBuilder.create().texOffs(175,0).addBox(-1.5F,0,-1,3,18,2),PartPose.offset(0,18,0));
        // right_tail: void_cape
        PartDefinition p_cape_right_tail=p_cape.addOrReplaceChild("right_tail",CubeListBuilder.create().texOffs(85,43).addBox(-1.5F,0,-1,4,14,2),PartPose.offsetAndRotation(5,18,-0.15F,0,0,0.06F));
        return LayerDefinition.create(mesh,256,128);
    }
}
