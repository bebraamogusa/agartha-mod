package com.agartha.client;

import com.agartha.Agartha;
import com.agartha.particle.BossParticles;
import com.agartha.particle.BossParticles.Kind;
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

/** Boss-specific ground sigils and rising impact motifs. Depth-tested; no flashes, no camera motion. */
@EventBusSubscriber(modid=Agartha.MODID,value=Dist.CLIENT)
public final class BossVfx {
    private static final RenderPipeline PIPELINE=RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(Agartha.MODID,"pipeline/boss_sigils"))
        .withFragmentShader(Identifier.fromNamespaceAndPath(Agartha.MODID,"core/boss_sigils"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL,false))
        .withCull(false).build();
    private static final RenderPipeline QUIET_PIPELINE=RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(Agartha.MODID,"pipeline/boss_sigils_quiet"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL,false))
        .withCull(false).build();
    private static final SingleQuadParticle.Layer LAYER=new SingleQuadParticle.Layer(true,TextureAtlas.LOCATION_PARTICLES,PIPELINE);
    private static final SingleQuadParticle.Layer QUIET_LAYER=new SingleQuadParticle.Layer(true,TextureAtlas.LOCATION_PARTICLES,QUIET_PIPELINE);
    private static final Optional<ParticleLimit> IMPACT_LIMIT=Optional.of(new ParticleLimit(48));
    private static final Optional<ParticleLimit> WARNING_LIMIT=Optional.of(new ParticleLimit(32));
    private static final Optional<ParticleLimit> EDGE_LIMIT=Optional.of(new ParticleLimit(192));
    private BossVfx(){}
    @SubscribeEvent public static void pipeline(RegisterRenderPipelinesEvent e){e.registerPipeline(PIPELINE);e.registerPipeline(QUIET_PIPELINE);}
    @SubscribeEvent public static void providers(RegisterParticleProvidersEvent e){
        for(Kind kind:Kind.values())e.registerSpriteSet(kind.type(),sprites->(options,level,x,y,z,xa,ya,za,random)->{
            Minecraft mc=Minecraft.getInstance();
            if(mc.level!=level||mc.player==null||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)
                ||mc.player.distanceToSqr(x,y,z)>33.0*33.0)return null;
            // Warning glyphs mark the authoritative sampled hit boundaries, even on quiet FX settings.
            if(!kind.warning()&&quiet(mc))return null;
            return new Sigil(level,sprites,kind,x,y,z,xa,ya,za);
        });
    }
    private static boolean quiet(Minecraft mc){return mc.options.particles().get()==ParticleStatus.MINIMAL||mc.options.screenEffectScale().get()==0;}
    private static boolean reduced(Minecraft mc){return quiet(mc)||mc.options.particles().get()==ParticleStatus.DECREASED||mc.options.screenEffectScale().get()<1;}
    private static final class Sigil extends SingleQuadParticle {
        private final SpriteSet frames;
        private final Kind kind;
        private final float yaw;
        private final Quaternionf attitude=new Quaternionf();
        Sigil(ClientLevel level,SpriteSet frames,Kind kind,double x,double y,double z,double dx,double remaining,double dz){
            super(level,x,y,z,frames.first());this.frames=frames;this.kind=kind;
            yaw=Double.isFinite(dx)&&Double.isFinite(dz)?(float)Mth.atan2(dx,dz):0;
            hasPhysics=false;gravity=0;xd=yd=zd=0;
            // End critical marks at (not long after) the current server warning. Old
            // packets carry zero, which retains a bounded 12-tick default.
            lifetime=kind.warning()?BossParticles.warningLifetime(remaining):16;
            setSize(2,2);setSpriteFromAge(frames);appearance();
        }
        @Override public Layer getLayer(){return reduced(Minecraft.getInstance())?QUIET_LAYER:LAYER;}
        @Override public Optional<ParticleLimit> getParticleLimit(){return kind.edge()?EDGE_LIMIT:kind.warning()?WARNING_LIMIT:IMPACT_LIMIT;}
        @Override protected int getLightCoords(float partial){return LightCoordsUtil.FULL_BRIGHT;}
        @Override public void tick(){
            if(kind.warning()&&age+1>=lifetime){remove();return;}
            if(!kind.warning()&&quiet(Minecraft.getInstance())){remove();return;}
            super.tick();if(!isAlive())return;
            appearance();setSpriteFromAge(frames);
        }
        private void appearance(){
            float t=Mth.clamp((float)age/lifetime,0F,1F);
            boolean low=reduced(Minecraft.getInstance());
            // Critical marks are narrow, high-contrast strips centered on the exact server
            // boundary sample. Keep them legible until expiry in every FX mode. Sprite Y
            // follows the tangent (rotationY(yaw).rotateX(HALF_PI)); do not paint sideways.
            // The center glyph is a location motif, not a second damage-radius indicator.
            alpha=kind.edge()?.98F:kind.warning()?.96F
                :(low?.45F:.82F)*Mth.clamp(t*10F+.35F,0,1)*Mth.clamp((1-t)*2.5F,0,1);
            quadSize=kind.edge()?1.03F:kind.warning()?1.42F:Mth.lerp(1-(1-t)*(1-t),.72F,1.58F);
        }
        @Override public void extract(QuadParticleRenderState state,Camera camera,float partial){
            if(kind.warning())attitude.rotationY(yaw).rotateX(Mth.HALF_PI);
            else attitude.set(camera.rotation());  // billboard retains visible impact when viewed end-on
            extractRotatedQuad(state,camera,attitude,partial);
        }
    }
}
