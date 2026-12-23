package com.agartha.client;

import com.agartha.ecosystem.AgarthaFauna;
import com.agartha.ecosystem.PolarOwl;
import com.agartha.ecosystem.AuroraFirefly;
import com.agartha.ecosystem.SnowSpirit;
import net.minecraft.client.model.EntityModel;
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
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Additional original peaceful fauna visuals; separate layer registrations from the first fauna slice. */
public final class ExtraFaunaRenderers {
    private static final ModelLayerLocation OWL = layer("polar_owl");
    private static final ModelLayerLocation FIREFLY = layer("aurora_firefly");
    private static final ModelLayerLocation SPIRIT = layer("snow_spirit");

    private ExtraFaunaRenderers() {}

    private static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath("agartha",id),"main");
    }

    private static Identifier texture(String id) {
        return Identifier.fromNamespaceAndPath("agartha","textures/entity/"+id+".png");
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(OWL,OwlModel::createLayer);
        event.registerLayerDefinition(FIREFLY,FireflyModel::createLayer);
        event.registerLayerDefinition(SPIRIT,SpiritModel::createLayer);
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AgarthaFauna.POLAR_OWL.get(),OwlRenderer::new);
        event.registerEntityRenderer(AgarthaFauna.AURORA_FIREFLY.get(),FireflyRenderer::new);
        event.registerEntityRenderer(AgarthaFauna.SNOW_SPIRIT.get(),SpiritRenderer::new);
    }

    private static final class OwlState extends LivingEntityRenderState {
        boolean flying;
    }

    private static final class OwlRenderer extends MobRenderer<PolarOwl,OwlState,OwlModel> {
        OwlRenderer(EntityRendererProvider.Context c) { super(c,new OwlModel(c.bakeLayer(OWL)),.3F); }
        @Override public OwlState createRenderState() {return new OwlState();}
        @Override public Identifier getTextureLocation(OwlState s) {return texture("polar_owl");}
        @Override public void extractRenderState(PolarOwl entity,OwlState state,float partialTick) {
            super.extractRenderState(entity,state,partialTick);
            state.flying = entity.isFlying();
        }
        @Override protected AABB getBoundingBoxForCulling(PolarOwl owl) {
            return owl.getBoundingBox().inflate(.85D,.3D,.65D);
        }
    }

    private static final class FireflyRenderer extends MobRenderer<AuroraFirefly,LivingEntityRenderState,FireflyModel> {
        FireflyRenderer(EntityRendererProvider.Context c) {super(c,new FireflyModel(c.bakeLayer(FIREFLY)),0F);}
        @Override public LivingEntityRenderState createRenderState() {return new LivingEntityRenderState();}
        @Override public Identifier getTextureLocation(LivingEntityRenderState s) {return texture("aurora_firefly");}
        @Override protected int getBlockLightLevel(AuroraFirefly fly, BlockPos pos) {
            return Math.max(11,super.getBlockLightLevel(fly,pos));
        }
    }

    private static final class SpiritRenderer extends MobRenderer<SnowSpirit,LivingEntityRenderState,SpiritModel> {
        SpiritRenderer(EntityRendererProvider.Context c) {super(c,new SpiritModel(c.bakeLayer(SPIRIT)),0F);}
        @Override public LivingEntityRenderState createRenderState() {return new LivingEntityRenderState();}
        @Override public Identifier getTextureLocation(LivingEntityRenderState s) {return texture("snow_spirit");}
    }

    private static final class OwlModel extends EntityModel<OwlState> {
        private final ModelPart body,head,leftWing,rightWing,leftTip,rightTip,tail;
        OwlModel(ModelPart root) {
            super(root);
            body=root.getChild("body");
            head=body.getChild("head");
            leftWing=body.getChild("left_wing");rightWing=body.getChild("right_wing");
            leftTip=leftWing.getChild("tip");rightTip=rightWing.getChild("tip");
            tail=body.getChild("tail");
        }
        static LayerDefinition createLayer() {
            MeshDefinition mesh=new MeshDefinition();
            PartDefinition root=mesh.getRoot();
            PartDefinition body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,16).addBox(-4,-9,-3,8,9,6),PartPose.offset(0,22,0));
            body.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-6,-3.9F,8,7,7)
                .texOffs(32,0).addBox(-5,-4.9F,-3.1F,10,5,5)
                .texOffs(10,46).addBox(-4,-5.5F,-4.7F,8,6,1)
                .texOffs(0,46).addBox(-1,-1.7F,-6.4F,2,2,2),PartPose.offset(0,-8,-.4F));
            PartDefinition left=body.addOrReplaceChild("left_wing",CubeListBuilder.create().texOffs(30,16)
                .addBox(0,-1,-2,8,2,5),PartPose.offset(3.6F,-6,.3F));
            PartDefinition right=body.addOrReplaceChild("right_wing",CubeListBuilder.create().texOffs(30,16).mirror()
                .addBox(-8,-1,-2,8,2,5),PartPose.offset(-3.6F,-6,.3F));
            left.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(30,24).addBox(0,-.5F,-1,5,1,4),PartPose.offset(7.5F,0,.4F));
            right.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(30,24).mirror().addBox(-5,-.5F,-1,5,1,4),PartPose.offset(-7.5F,0,.4F));
            body.addOrReplaceChild("tail",CubeListBuilder.create().texOffs(0,33).addBox(-3,-1,0,6,2,5),PartPose.offsetAndRotation(0,-1.8F,2.4F,-.15F,0,0));
            root.addOrReplaceChild("left_talon",CubeListBuilder.create().texOffs(24,33).addBox(-1,0,-1.5F,2,2,2),PartPose.offset(2,22,-.8F));
            root.addOrReplaceChild("right_talon",CubeListBuilder.create().texOffs(24,33).mirror().addBox(-1,0,-1.5F,2,2,2),PartPose.offset(-2,22,-.8F));
            return LayerDefinition.create(mesh,64,64);
        }
        @Override public void setupAnim(OwlState state) {
            super.setupAnim(state);
            head.xRot=Mth.clamp(state.xRot,-40F,40F)*((float)Math.PI/180F);
            head.yRot=Mth.clamp(state.yRot,-75F,75F)*((float)Math.PI/180F);
            if(state.flying) {
                float flap=Mth.cos(state.ageInTicks*.55F)*.68F;
                leftWing.zRot=.15F+flap;rightWing.zRot=-.15F-flap;
                leftTip.zRot=.15F+Mth.cos(state.ageInTicks*.55F-.6F)*.22F;
                rightTip.zRot=-leftTip.zRot;
                tail.xRot+=.12F*Mth.sin(state.ageInTicks*.36F);
                body.xRot=.06F*Mth.cos(state.ageInTicks*.3F);
            } else {
                // Compact perched profile; feathers fold beside the torso. No ground wing-flapping.
                leftWing.zRot=.72F;rightWing.zRot=-.72F;
                leftWing.yRot=-1.28F;rightWing.yRot=1.28F;
                leftTip.zRot=.35F;rightTip.zRot=-.35F;
                leftTip.yRot=-.25F;rightTip.yRot=.25F;
                tail.xRot-=.18F;
            }
        }
    }

    private static final class FireflyModel extends EntityModel<LivingEntityRenderState> {
        private final ModelPart body,leftWing,rightWing;
        FireflyModel(ModelPart root) {
            super(root, RenderTypes::entityTranslucent); body=root.getChild("body");
            leftWing=body.getChild("left_wing"); rightWing=body.getChild("right_wing");
        }
        static LayerDefinition createLayer() {
            MeshDefinition mesh=new MeshDefinition();
            PartDefinition body=mesh.getRoot().addOrReplaceChild("body",CubeListBuilder.create()
                .texOffs(0,0).addBox(-1.5F,-3.2F,-2.5F,3,3,4)
                .texOffs(16,0).addBox(-2,-3.4F,1,4,3,4)
                .texOffs(18,10).addBox(-1.1F,-4,-1.8F,1,1,1,new CubeDeformation(-.26F,0,-.26F))
                .texOffs(18,10).addBox(.1F,-4,-1.8F,1,1,1,new CubeDeformation(-.26F,0,-.26F)),PartPose.offset(0,24,0));
            PartDefinition left = body.addOrReplaceChild("left_wing",CubeListBuilder.create().texOffs(0,10).addBox(0,-.5F,-1.5F,4,1,3,new CubeDeformation(0,-.31F,0)),
                PartPose.offset(1.25F,-2.7F,-.1F));
            left.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(0,15).addBox(0,-.5F,-1,2,1,2,new CubeDeformation(0,-.31F,0)),
                PartPose.offsetAndRotation(3.8F,0,.2F,0,-.22F,0));
            PartDefinition right = body.addOrReplaceChild("right_wing",CubeListBuilder.create().texOffs(0,10).mirror().addBox(-4,-.5F,-1.5F,4,1,3,new CubeDeformation(0,-.31F,0)),
                PartPose.offset(-1.25F,-2.7F,-.1F));
            right.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(0,15).mirror().addBox(-2,-.5F,-1,2,1,2,new CubeDeformation(0,-.31F,0)),
                PartPose.offsetAndRotation(-3.8F,0,.2F,0,.22F,0));
            return LayerDefinition.create(mesh,32,32);
        }
        @Override public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            float flap=.18F+.70F*Mth.sin(state.ageInTicks*1.05F);
            leftWing.zRot=flap;rightWing.zRot=-flap;
            body.y+=.32F*Mth.sin(state.ageInTicks*.17F);
        }
    }

    private static final class SpiritModel extends EntityModel<LivingEntityRenderState> {
        private final ModelPart body,wisp;
        SpiritModel(ModelPart root) {
            super(root); body=root.getChild("body");wisp=body.getChild("wisp");
        }
        static LayerDefinition createLayer() {
            MeshDefinition mesh=new MeshDefinition();
            PartDefinition body=mesh.getRoot().addOrReplaceChild("body",CubeListBuilder.create()
                .texOffs(0,0).addBox(-3.5F,-7,-3.5F,7,7,7)
                .texOffs(34,0).addBox(-4.6F,-5.8F,-1.9F,2,4,4)
                .texOffs(34,0).mirror().addBox(2.6F,-6,-1.6F,2,4,4)
                .mirror(false).texOffs(48,0).addBox(-1.7F,-9.3F,-1.3F,3,3,3)
                .texOffs(48,0).addBox(.5F,-8.4F,0,3,3,3)
                .texOffs(0,18).addBox(-2.5F,-5.9F,-4.15F,5,4,1),PartPose.offset(0,24,0));
            body.addOrReplaceChild("wisp",CubeListBuilder.create().texOffs(16,18).addBox(-2,-1.5F,0,4,3,4),
                PartPose.offsetAndRotation(0,-3.4F,3.8F,-.25F,0,0));
            return LayerDefinition.create(mesh,64,64);
        }
        @Override public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            body.y+=.7F*Mth.sin(state.ageInTicks*.105F);
            body.zRot=.05F*Mth.cos(state.ageInTicks*.09F);
            wisp.xRot+=.12F*Mth.sin(state.ageInTicks*.105F-.9F);
        }
    }
}
