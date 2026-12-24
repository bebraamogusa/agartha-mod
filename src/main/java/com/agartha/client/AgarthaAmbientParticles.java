package com.agartha.client;

import com.agartha.Agartha;
import com.agartha.lower.LowerAgartha;
import com.agartha.particle.AgarthaParticles;
import com.agartha.worldgen.FrontierRegion;
import com.agartha.registry.FrontierBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Small, non-gameplay local particles. No packets, server ticking, extra chunk tickets or global render modifications. */
@EventBusSubscriber(modid=Agartha.MODID,value=Dist.CLIENT)
public final class AgarthaAmbientParticles {
    private enum Kind {
        CRYSTAL,FROST,AURORA;
        SimpleParticleType type(){
            return switch(this){
                case CRYSTAL -> AgarthaParticles.CRYSTAL_MOTE.get();
                case FROST -> AgarthaParticles.FROST_SPARK.get();
                case AURORA -> AgarthaParticles.AURORA_WISP.get();
            };
        }
    }
    private AgarthaAmbientParticles(){}

    @SubscribeEvent
    public static void providers(RegisterParticleProvidersEvent event){
        event.registerSpriteSet(AgarthaParticles.CRYSTAL_MOTE.get(),sprites->provider(Kind.CRYSTAL,sprites));
        event.registerSpriteSet(AgarthaParticles.AURORA_WISP.get(),sprites->provider(Kind.AURORA,sprites));
        event.registerSpriteSet(AgarthaParticles.FROST_SPARK.get(),sprites->provider(Kind.FROST,sprites));
    }
    private static ParticleProvider<SimpleParticleType> provider(Kind kind,SpriteSet sprites){
        return (options,level,x,y,z,xa,ya,za,random)->{
            Minecraft mc=Minecraft.getInstance();
            if(mc.level!=level||!AgarthaParticles.inAmbientDimension(level.dimension())
                ||mc.options.particles().get()==ParticleStatus.MINIMAL)return null;
            return new AmbientMote(level,kind,sprites,x,y,z,xa,ya,za,random);
        };
    }

    private static Kind choose(boolean lower,FrontierRegion region,int pick){
        if(lower)return pick<75?Kind.CRYSTAL:Kind.FROST;
        return switch(region){
            case CRYSTAL_CAVES -> pick<78?Kind.CRYSTAL:Kind.FROST;
            case FROZEN_LAKE -> pick<72?Kind.FROST:Kind.AURORA;
            case SOLAR_FIELDS,FLOATING_ISLANDS -> pick<62?Kind.AURORA:pick<85?Kind.CRYSTAL:Kind.FROST;
            case SILVER_FOREST -> pick<48?Kind.FROST:pick<85?Kind.AURORA:Kind.CRYSTAL;
            case CITY -> pick<48?Kind.CRYSTAL:pick<78?Kind.FROST:Kind.AURORA;
        };
    }

    @SubscribeEvent
    public static void ambient(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();ClientLevel level=mc.level;
        var player=mc.player;
        if(level==null||player==null||!player.isAlive()||player.isSpectator()
            ||!AgarthaParticles.inAmbientDimension(level.dimension())||mc.isPaused()||mc.screen!=null)return;
        int budget=AgarthaParticles.spawnBudget(mc.options.particles().get(),player.tickCount);
        if(budget==0)return;
        final boolean lower=level.dimension().equals(LowerAgartha.LOWER_LEVEL);
        // A stored (possibly legacy) chunk biome is the authority for local
        // ambience, not the old cardinal coordinate wedge.
        if(level.getChunkSource().getChunk(player.getBlockX()>>4,player.getBlockZ()>>4,ChunkStatus.FULL,false)==null)return;
        FrontierRegion region=lower?FrontierRegion.CITY:FrontierRegion.fromBiome(level.getBiome(player.blockPosition()));
        RandomSource random=level.getRandom();
        // Cave particles are sampled closer to the path so narrow chambers still reveal them.
        boolean enclosed=lower||region==FrontierRegion.CRYSTAL_CAVES;
        for(int i=0;i<budget;i++){
            double angle=random.nextDouble()*Math.PI*2;
            double radius=(enclosed?2.5:4.5)+random.nextDouble()*(enclosed?4.5:8.0);
            double x=player.getX()+Math.cos(angle)*radius,z=player.getZ()+Math.sin(angle)*radius;
            Kind kind=choose(lower,region,random.nextInt(100));
            double y=switch(kind){
                case AURORA -> player.getEyeY()+.8+random.nextDouble()*4.1;
                case FROST -> player.getY()+.2+random.nextDouble()*3.0;
                case CRYSTAL -> player.getEyeY()+(random.nextDouble()-.45)*(enclosed?3.2:5.5);
            };
            BlockPos pos=BlockPos.containing(x,y,z);
            if(!level.isInWorldBounds(pos))continue;
            // ClientLevel.hasChunk() is always true in 26.1.2. A non-loading ClientChunkCache lookup is the real guard.
            var chunk=level.getChunkSource().getChunk(pos.getX()>>4,pos.getZ()>>4,ChunkStatus.FULL,false);
            if(chunk==null||!chunk.getBlockState(pos).isAir())continue;
            // Wisp is a sky/open-surface motif; enclosed terrain instead gets crystal motes.
            if(kind==Kind.AURORA&&(!chunk.hasPrimedHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES)
                ||pos.getY()<=chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,pos.getX()&15,pos.getZ()&15))){
                kind=Kind.CRYSTAL;
            }
            // A frost spark has a cold substrate nearby where practical. In the exposed lake/forest,
            // airborne frost also makes sense. No search beyond these two blocks in the already-loaded chunk.
            if(kind==Kind.FROST){
                boolean cold=coldSurface(chunk.getBlockState(pos.below()))||coldSurface(chunk.getBlockState(pos.below(2)));
                if(!cold&&(lower||region==FrontierRegion.CITY||region==FrontierRegion.CRYSTAL_CAVES||region==FrontierRegion.SOLAR_FIELDS))
                    kind=Kind.CRYSTAL;
            }
            double vx=(random.nextDouble()-.5)*.021,vz=(random.nextDouble()-.5)*.021;
            double vy=switch(kind){
                case FROST -> -.014-random.nextDouble()*.013;
                case CRYSTAL -> .004+random.nextDouble()*.009;
                case AURORA -> .009+random.nextDouble()*.010;
            };
            // Both the type and this overload respect the vanilla particle limiter.
            level.addParticle(kind.type(),x,y,z,vx,vy,vz);
        }
    }

    private static boolean coldSurface(BlockState state){
        return state.is(Blocks.SNOW)||state.is(Blocks.SNOW_BLOCK)||state.is(Blocks.ICE)
            ||state.is(Blocks.PACKED_ICE)||state.is(Blocks.BLUE_ICE)||state.is(FrontierBlocks.ETERNAL_ICE.get());
    }

    private static final class AmbientMote extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final Kind kind;
        private final float initialSize,opacity,spin,wavePhase;
        AmbientMote(ClientLevel level,Kind kind,SpriteSet sprites,double x,double y,double z,
                    double xa,double ya,double za,RandomSource random){
            super(level,x,y,z,sprites.first());
            this.kind=kind;this.sprites=sprites;
            this.hasPhysics=false;this.gravity=0;this.friction=.992F;
            this.xd=xa;this.yd=ya;this.zd=za;
            this.lifetime=switch(kind){
                case CRYSTAL -> 44+random.nextInt(20);
                case FROST -> 32+random.nextInt(16);
                case AURORA -> 54+random.nextInt(22);
            };
            this.initialSize=switch(kind){
                case CRYSTAL -> .075F+random.nextFloat()*.065F;
                case FROST -> .055F+random.nextFloat()*.05F;
                case AURORA -> .17F+random.nextFloat()*.09F;
            };
            this.opacity=kind==Kind.AURORA?.53F:kind==Kind.FROST?.79F:.85F;
            this.spin=(random.nextBoolean()?1:-1)*(kind==Kind.FROST?.038F:kind==Kind.CRYSTAL?.016F:.010F);
            this.wavePhase=random.nextFloat()*Mth.TWO_PI;
            this.roll=this.oRoll=(random.nextFloat()-.5F)*1.1F;
            this.quadSize=initialSize;this.alpha=0;
            if(level.dimension().equals(LowerAgartha.LOWER_LEVEL)){
                // Lower halls retain a quieter blue/violet hue; no dynamic block illumination.
                this.rCol=.80F;this.gCol=.87F;this.bCol=1F;
            }
            this.setSpriteFromAge(sprites);
        }
        @Override public Layer getLayer(){return Layer.TRANSLUCENT;}
        @Override protected int getLightCoords(float partial){return LightCoordsUtil.FULL_BRIGHT;}
        @Override public void tick(){
            Minecraft mc=Minecraft.getInstance();
            if(mc.level!=level||!AgarthaParticles.inAmbientDimension(level.dimension())
                ||mc.options.particles().get()==ParticleStatus.MINIMAL){remove();return;}
            if(kind==Kind.AURORA){
                this.xd+=Mth.sin(this.wavePhase+this.age*.12F)*.00032;
                this.zd+=Mth.cos(this.wavePhase+this.age*.12F)*.00032;
            }
            this.oRoll=this.roll;this.roll+=this.spin;
            super.tick();
            if(!isAlive())return;
            float t=(float)age/lifetime;
            this.alpha=opacity*Mth.clamp(Math.min(t*6F,(1F-t)*5F),0F,1F);
            this.quadSize=initialSize*(.86F+.14F*Mth.sin(t*(float)Math.PI));
            this.setSpriteFromAge(sprites);
        }
    }
}
