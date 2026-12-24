package com.agartha.client;

import com.agartha.Agartha;
import com.agartha.particle.CombatParticles.Kind;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import java.util.Optional;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A bounded, gear-specific translucent particle layer. Direction comes from successful server actions. */
@EventBusSubscriber(modid=Agartha.MODID,value=Dist.CLIENT)
public final class CombatVfx {
    private static final RenderPipeline LUMINOUS=RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(Agartha.MODID,"pipeline/combat_vfx"))
        .withFragmentShader(Identifier.fromNamespaceAndPath(Agartha.MODID,"core/combat_vfx"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL,false))
        .withCull(false).build();
    private static final SingleQuadParticle.Layer LAYER=new SingleQuadParticle.Layer(true,TextureAtlas.LOCATION_PARTICLES,LUMINOUS);
    // One engine-wide shared group limit, not a counter retained across world unloads.
    private static final Optional<ParticleLimit> LIMIT=Optional.of(new ParticleLimit(72));
    private enum Pose { FLOOR, WALL, AIM, BILLBOARD }
    private record Style(Pose pose,float size,int life,float r,float g,float b,float opacity,float grow) {}
    private CombatVfx(){}

    @SubscribeEvent public static void registerPipeline(RegisterRenderPipelinesEvent event){event.registerPipeline(LUMINOUS);}
    @SubscribeEvent public static void providers(RegisterParticleProvidersEvent event){
        for(Kind kind:Kind.values()){
            event.registerSpriteSet(kind.type(),sprites->(options,level,x,y,z,xa,ya,za,random)->{
                Minecraft mc=Minecraft.getInstance();
                if(!enabled(mc,level)||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)
                    ||mc.player.distanceToSqr(x,y,z)>33.0*33.0)return null;
                return new Glyph(level,sprites,kind,x,y,z,xa,ya,za);
            });
        }
    }
    private static boolean enabled(Minecraft mc,ClientLevel level){
        return mc.level==level&&mc.player!=null&&mc.options.particles().get()!=ParticleStatus.MINIMAL
            &&mc.options.screenEffectScale().get()>0;
    }
    private static boolean reduced(Minecraft mc){
        return mc.options.particles().get()==ParticleStatus.DECREASED||mc.options.screenEffectScale().get()<1;
    }
    private static Style style(Kind kind,boolean trail){
        return switch(kind){
            case DAWN_SWEEP -> new Style(Pose.FLOOR,2.0F,14,1F,.69F,.23F,.83F,1.30F);
            case SPEAR_LAUNCH -> trail?new Style(Pose.AIM,.26F,7,.37F,.79F,1F,.66F,.92F):new Style(Pose.AIM,.62F,11,.37F,.79F,1F,.84F,1.18F);
            case SPEAR_IMPACT -> new Style(Pose.WALL,.83F,13,.30F,.73F,1F,.85F,1.45F);
            case BOW_SPLIT -> new Style(Pose.AIM,.92F,12,.49F,1F,.80F,.80F,1.31F);
            case HAMMER_RING -> new Style(Pose.FLOOR,2.30F,18,1F,.57F,.23F,.78F,1.50F);
            case STAFF_PLATFORM -> new Style(Pose.FLOOR,.83F,18,.47F,.89F,1F,.72F,1.20F);
            case DAGGER_DASH -> new Style(Pose.FLOOR,1.16F,11,.66F,.35F,.99F,.76F,1.35F);
            case SHIELD_REFLECT -> new Style(Pose.WALL,.75F,13,1F,.75F,.23F,.83F,1.20F);
            case POLAR_FROST -> new Style(Pose.FLOOR,.50F,12,.52F,.82F,1F,.67F,1.22F);
            case SOLAR_GUARD -> new Style(Pose.WALL,.72F,13,1F,.58F,.21F,.77F,1.20F);
            case AURORA_JUMP -> new Style(Pose.BILLBOARD,.75F,14,.32F,1F,.79F,.71F,1.35F);
            case GUARDIAN_WARD -> new Style(Pose.WALL,.71F,15,.71F,.93F,1F,.78F,1.20F);
            case ASTRAL_HOVER -> new Style(Pose.FLOOR,.58F,12,.73F,.47F,1F,.62F,1.14F);
        };
    }
    private static final class Glyph extends SingleQuadParticle {
        final SpriteSet frames;
        final Style style;
        final Vector3f direction;
        final float yaw;
        final Quaternionf attitude=new Quaternionf();
        final Vector3f local=new Vector3f();
        Glyph(ClientLevel level,SpriteSet frames,Kind kind,double x,double y,double z,double dx,double dy,double dz){
            super(level,x,y,z,frames.first());
            this.frames=frames;
            // Count-zero server particle packets encode orientation as the three auxiliary fields.
            // Never interpret that direction as velocity (would teleport a visual through walls).
            double n=Double.isFinite(dx)&&Double.isFinite(dy)&&Double.isFinite(dz)?dx*dx+dy*dy+dz*dz:0;
            boolean valid=Double.isFinite(n)&&n>=1.0E-8;
            this.direction=valid?new Vector3f((float)(dx/Math.sqrt(n)),(float)(dy/Math.sqrt(n)),(float)(dz/Math.sqrt(n))):new Vector3f(0,0,1);
            this.yaw=(float)Mth.atan2(direction.x,direction.z);
            this.style=style(kind,valid&&n<.25);
            this.hasPhysics=false;this.gravity=0;this.xd=this.yd=this.zd=0;
            this.lifetime=style.life;this.rCol=style.r;this.gCol=style.g;this.bCol=style.b;
            this.alpha=0;this.setSize(style.size*2,style.size*2);this.setSpriteFromAge(frames);
            updateAppearance();
        }
        @Override public Layer getLayer(){return LAYER;}
        @Override public Optional<ParticleLimit> getParticleLimit(){return LIMIT;}
        @Override protected int getLightCoords(float partial){return LightCoordsUtil.FULL_BRIGHT;}
        @Override public void tick(){
            if(!enabled(Minecraft.getInstance(),level)){remove();return;}
            super.tick();if(!isAlive())return;
            updateAppearance();setSpriteFromAge(frames);
        }
        private void updateAppearance(){
            boolean quiet=reduced(Minecraft.getInstance());
            float t=Mth.clamp((float)age/lifetime,0F,1F);
            float envelope=Mth.clamp(t*5F,0F,1F)*Mth.clamp((1F-t)*2.5F,0F,1F);
            // Smooth single pulse; no strobe, camera flash, or visibility override.
            alpha=style.opacity*envelope*(quiet?.55F:1F);
            float ease=1F-(1F-t)*(1F-t);
            quadSize=style.size*Mth.lerp(ease,.73F,style.grow)*(quiet?.78F:1F);
        }
        @Override public void extract(QuadParticleRenderState state,Camera camera,float partial){
            if(!enabled(Minecraft.getInstance(),level))return;
            switch(style.pose){
                case FLOOR -> attitude.rotationY(yaw).rotateX(Mth.HALF_PI);
                case WALL -> {
                    if(Math.abs(direction.x)+Math.abs(direction.z)<1.0E-4F)attitude.set(camera.rotation());
                    else attitude.rotationY(yaw);
                }
                case AIM -> {
                    // Project world direction into the camera plane; avoids edge-on invisible streaks.
                    local.set(direction);attitude.set(camera.rotation()).conjugate().transform(local);
                    float angle=local.x*local.x+local.y*local.y<.0001F?0F:(float)Mth.atan2(-local.x,local.y);
                    attitude.set(camera.rotation()).rotateZ(angle);
                }
                case BILLBOARD -> attitude.set(camera.rotation());
            }
            extractRotatedQuad(state,camera,attitude,partial);
        }
    }
}
