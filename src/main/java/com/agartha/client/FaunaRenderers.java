package com.agartha.client;

import com.agartha.ecosystem.AgarthaFauna;
import com.agartha.ecosystem.AuroraDeer;
import com.agartha.ecosystem.CloudWhale;
import com.agartha.ecosystem.PolarFox;
import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Original box-model geometry. Layer dimensions must match the generated PNGs in FaunaArt.py. */
public final class FaunaRenderers {
    private static final ModelLayerLocation FOX = layer("polar_fox");
    private static final ModelLayerLocation DEER = layer("aurora_deer");
    private static final ModelLayerLocation WHALE = layer("cloud_whale");

    private FaunaRenderers() {}

    private static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath("agartha", id), "main");
    }

    private static Identifier texture(String id) {
        return Identifier.fromNamespaceAndPath("agartha", "textures/entity/" + id + ".png");
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FOX, FoxModel::createLayer);
        event.registerLayerDefinition(DEER, DeerModel::createLayer);
        event.registerLayerDefinition(WHALE, WhaleModel::createLayer);
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AgarthaFauna.POLAR_FOX.get(), FoxRenderer::new);
        event.registerEntityRenderer(AgarthaFauna.AURORA_DEER.get(), DeerRenderer::new);
        event.registerEntityRenderer(AgarthaFauna.CLOUD_WHALE.get(), WhaleRenderer::new);
    }

    private abstract static class FaunaRenderer<T extends Mob, M extends EntityModel<LivingEntityRenderState>>
            extends MobRenderer<T, LivingEntityRenderState, M> {
        private final Identifier texture;

        FaunaRenderer(EntityRendererProvider.Context context, M model, float shadow, String id) {
            super(context, model, shadow);
            this.texture = texture(id);
        }

        @Override public LivingEntityRenderState createRenderState() { return new LivingEntityRenderState(); }
        @Override public Identifier getTextureLocation(LivingEntityRenderState state) { return texture; }
    }

    private static final class FoxRenderer extends FaunaRenderer<PolarFox, FoxModel> {
        FoxRenderer(EntityRendererProvider.Context c) { super(c, new FoxModel(c.bakeLayer(FOX)), .3F, "polar_fox"); }
    }

    private static final class DeerRenderer extends FaunaRenderer<AuroraDeer, DeerModel> {
        DeerRenderer(EntityRendererProvider.Context c) { super(c, new DeerModel(c.bakeLayer(DEER)), .55F, "aurora_deer"); }
    }

    private static final class WhaleRenderer extends FaunaRenderer<CloudWhale, WhaleModel> {
        WhaleRenderer(EntityRendererProvider.Context c) { super(c, new WhaleModel(c.bakeLayer(WHALE)), 0F, "cloud_whale"); }

        // Its elongated visible silhouette extends outside the collision width; use a larger visual culling bound.
        @Override protected AABB getBoundingBoxForCulling(CloudWhale entity) {
            return entity.getBoundingBox().inflate(6.5D, 1.5D, 6.5D);
        }

        @Override protected void scale(LivingEntityRenderState state, PoseStack stack) {
            stack.scale(4F, 4F, 4F);
        }

        // Readable ventral markings in the polar twilight; this is render lighting, not world emission.
        @Override protected int getBlockLightLevel(CloudWhale entity, BlockPos pos) {
            return Math.max(10, super.getBlockLightLevel(entity, pos));
        }
    }

    private abstract static class WalkingModel extends EntityModel<LivingEntityRenderState> {
        final ModelPart head, rf, lf, rh, lh;
        WalkingModel(ModelPart root) {
            super(root);
            head = root.getChild("head");
            rf = root.getChild("right_front_leg");
            lf = root.getChild("left_front_leg");
            rh = root.getChild("right_hind_leg");
            lh = root.getChild("left_hind_leg");
        }
        void walk(LivingEntityRenderState s, float stride, float speed) {
            float motion = Mth.cos(s.walkAnimationPos * speed) * stride * Mth.clamp(s.walkAnimationSpeed, 0F, 1F);
            rf.xRot = -motion;
            lf.xRot = motion;
            rh.xRot = motion;
            lh.xRot = -motion;
            head.xRot = Mth.clamp(s.xRot, -35F, 35F) * ((float)Math.PI / 180F);
            head.yRot = Mth.clamp(s.yRot, -55F, 55F) * ((float)Math.PI / 180F);
        }
    }

    private static final class FoxModel extends WalkingModel {
        private final ModelPart tail, tip;
        FoxModel(ModelPart root) {
            super(root);
            tail = root.getChild("tail");
            tip = tail.getChild("tail_tip");
        }
        static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0,0)
                .addBox(-4,-4.5F,-5.5F,8,6,6)
                .texOffs(32,0).addBox(-2,-.8F,-8.2F,4,3,3), PartPose.offset(0,15,-4.7F));
            head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(48,0).addBox(-1.5F,-3.6F,-1,3,4,2),
                PartPose.offsetAndRotation(-2.6F,-4F,-1.2F,0,0,-.17F));
            head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(48,0).mirror().addBox(-1.5F,-3.6F,-1,3,4,2),
                PartPose.offsetAndRotation(2.6F,-4F,-1.2F,0,0,.17F));
            root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0,16).addBox(-3.5F,-3,-5,7,6,11),
                PartPose.offset(0,15,0));
            leg(root,"right_front_leg",-2.2F,18,-3.8F);
            leg(root,"left_front_leg",2.2F,18,-3.8F);
            leg(root,"right_hind_leg",-2.2F,18,5F);
            leg(root,"left_hind_leg",2.2F,18,5F);
            PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(14,38).addBox(-2,-2,0,4,4,9,new CubeDeformation(.45F,.45F,0)),
                PartPose.offsetAndRotation(0,16,5.6F,.25F,0,0));
            tail.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(44,38).addBox(-1.5F,-1.5F,0,3,3,4,new CubeDeformation(.14F,.14F,0)), PartPose.offset(0,0,8.5F));
            return LayerDefinition.create(mesh,64,64);
        }
        private static void leg(PartDefinition root, String id, float x, float y, float z) {
            root.addOrReplaceChild(id,CubeListBuilder.create().texOffs(0,38).addBox(-1.5F,0,-1.5F,3,6,3,new CubeDeformation(-.39F,0,-.39F)),PartPose.offset(x,y,z));
        }
        @Override public void setupAnim(LivingEntityRenderState s) {
            super.setupAnim(s);
            walk(s,1.05F,.85F);
            tail.xRot += .06F * Mth.cos(s.ageInTicks * .11F);
            tail.yRot = (.12F + .15F * s.walkAnimationSpeed) * Mth.sin(s.ageInTicks * .16F);
            tip.yRot = .10F * Mth.sin(s.ageInTicks * .16F - .8F);
        }
    }

    private static final class DeerModel extends WalkingModel {
        private final ModelPart tail;
        DeerModel(ModelPart root) { super(root); tail = root.getChild("tail"); }
        static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0,0).addBox(-5,-5,-9,10,10,18),PartPose.offset(0,8,1));
            root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(62,0).addBox(-2.5F,-8,-3,5,10,6),PartPose.offsetAndRotation(0,5,-8,-.25F,0,0));
            PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(90,0)
                .addBox(-3.5F,-4,-7,7,6,9)
                .texOffs(90,16).addBox(-2.5F,-.4F,-10.5F,5,3,4), PartPose.offset(0,-1,-11));
            head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(110,16).addBox(-1,-4,-2,2,5,4),
                PartPose.offsetAndRotation(-3,-2,0,0,0,-.60F));
            head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(110,16).mirror().addBox(-1,-4,-2,2,5,4),
                PartPose.offsetAndRotation(3,-2,0,0,0,.60F));
            horn(head,"right_horn",-1);
            horn(head,"left_horn",1);
            leg(root,"right_front_leg",-3.5F,10,-5.7F);
            leg(root,"left_front_leg",3.5F,10,-5.7F);
            leg(root,"right_hind_leg",-3.5F,10,7.8F);
            leg(root,"left_hind_leg",3.5F,10,7.8F);
            root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(44,30).addBox(-2,0,0,4,4,4),PartPose.offsetAndRotation(0,6,9,-.30F,0,0));
            return LayerDefinition.create(mesh,128,64);
        }
        private static void leg(PartDefinition root,String id,float x,float y,float z) {
            root.addOrReplaceChild(id,CubeListBuilder.create().texOffs(0,30).addBox(-1.5F,0,-1.5F,3,14,3),PartPose.offset(x,y,z));
        }
        private static void horn(PartDefinition head, String id,int side) {
            PartDefinition beam = head.addOrReplaceChild(id,
                CubeListBuilder.create().texOffs(18,30).addBox(-1,-8,-1,2,8,2,new CubeDeformation(-.20F,0,-.20F)),
                PartPose.offsetAndRotation(side*2.35F,-3.8F,-.4F,.18F,0,side*.34F));
            beam.addOrReplaceChild("outer_tine",CubeListBuilder.create().texOffs(28,30).addBox(-.5F,-5,-.5F,1,5,1),
                PartPose.offsetAndRotation(0,-4,0,-.4F,0,side*.72F));
            beam.addOrReplaceChild("front_tine",CubeListBuilder.create().texOffs(34,30).addBox(-1,-4,-1,2,4,2,new CubeDeformation(-.28F,0,-.28F)),
                PartPose.offsetAndRotation(0,-6,0,-.53F,0,-side*.28F));
        }
        @Override public void setupAnim(LivingEntityRenderState s) {
            super.setupAnim(s);
            walk(s,.82F,.67F);
            tail.yRot = .11F * Mth.sin(s.ageInTicks*.14F);
        }
    }

    private static final class WhaleModel extends EntityModel<LivingEntityRenderState> {
        private final ModelPart body, tail, fluke, rf, lf;
        WhaleModel(ModelPart root) {
            super(root);
            body = root.getChild("body");
            tail = body.getChild("tail");
            fluke = tail.getChild("fluke");
            rf = body.getChild("right_fin");
            lf = body.getChild("left_fin");
        }
        static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition body = mesh.getRoot().addOrReplaceChild("body",CubeListBuilder.create()
                // Rounded stepped cross-section: wide middle with narrower crown and pale belly.
                .texOffs(0,0).addBox(-11,-13,-22,22,10,40)
                .texOffs(0,72).addBox(-9,-16,-20,18,3,36)
                .texOffs(116,72).addBox(-9,-3,-20,18,3,36)
                // Broad, sloping head with jaw and brow tiers; no painted-on square snout.
                .texOffs(128,0).addBox(-10,-12,-33,20,10,12)
                .texOffs(132,56).addBox(-8,-15,-32,16,3,11)
                .texOffs(188,56).addBox(-7,-2,-32,14,2,11)
                .texOffs(192,0).addBox(-7,-10,-38,14,8,6)
                .texOffs(236,0).addBox(-1.5F,-18.5F,1,3,3,7),
                PartPose.offset(0,24,0));
            PartDefinition tail = body.addOrReplaceChild("tail",CubeListBuilder.create()
                .texOffs(0,114).addBox(-9,-10,0,18,9,4)
                .texOffs(128,25).addBox(-7,-10,3,14,8,10)
                .texOffs(178,25).addBox(-4,-7,12,8,6,12),PartPose.offset(0,-1,17));
            PartDefinition fluke = tail.addOrReplaceChild("fluke",CubeListBuilder.create(),PartPose.offset(0,-3,23));
            PartDefinition rightFluke = fluke.addOrReplaceChild("right_fluke",CubeListBuilder.create().texOffs(0,56).addBox(-10,-1,0,10,2,7),
                PartPose.offsetAndRotation(0,0,0,0,.15F,0));
            rightFluke.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(46,114).addBox(-6,-.5F,0,6,1,5),
                PartPose.offsetAndRotation(-9,0,1.3F,0,.28F,0));
            PartDefinition leftFluke = fluke.addOrReplaceChild("left_fluke",CubeListBuilder.create().texOffs(0,56).mirror().addBox(0,-1,0,10,2,7),
                PartPose.offsetAndRotation(0,0,0,0,-.15F,0));
            leftFluke.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(46,114).mirror().addBox(0,-.5F,0,6,1,5),
                PartPose.offsetAndRotation(9,0,1.3F,0,-.28F,0));
            // Natural backward-swept pectoral flippers, tapering to a smaller outer segment.
            PartDefinition rightFin = body.addOrReplaceChild("right_fin",CubeListBuilder.create().texOffs(48,56).addBox(-10,-1,-4,10,2,12),
                PartPose.offsetAndRotation(-9,-5,-9,0,.48F,-.10F));
            rightFin.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(102,56).addBox(-6,-.5F,-1,6,1,8),
                PartPose.offsetAndRotation(-9,0,2F,0,.28F,0));
            PartDefinition leftFin = body.addOrReplaceChild("left_fin",CubeListBuilder.create().texOffs(48,56).mirror().addBox(0,-1,-4,10,2,12),
                PartPose.offsetAndRotation(9,-5,-9,0,-.48F,.10F));
            leftFin.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(102,56).mirror().addBox(0,-.5F,-1,6,1,8),
                PartPose.offsetAndRotation(9,0,2F,0,-.28F,0));
            return LayerDefinition.create(mesh,256,128);
        }
        @Override public void setupAnim(LivingEntityRenderState s) {
            super.setupAnim(s);
            float wave = s.ageInTicks * .055F;
            body.y += .45F * Mth.sin(wave);
            body.xRot = .028F * Mth.cos(wave);
            tail.xRot = .15F * Mth.sin(wave);
            fluke.xRot = .12F * Mth.sin(wave - .7F);
            rf.zRot += .10F * Mth.cos(wave);
            lf.zRot -= .10F * Mth.cos(wave);
        }
    }
}
