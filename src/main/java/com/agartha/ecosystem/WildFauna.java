package com.agartha.ecosystem;

import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.FrontierRegion;
import com.agartha.worldgen.WildDiscoveries;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A sparse, one-time population in new remote chunks. Uses the same ProtoChunk
 * entity serialization as vanilla structures, never a tick spawn loop, no global
 * save ledger, no forced chunk load, and no existing-world retro-generation. */
public final class WildFauna extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<NoiseGeneratorSettings> FRONTIER=ResourceKey.create(Registries.NOISE_SETTINGS,
        Identifier.fromNamespaceAndPath("agartha","frontier"));
    private static final long SALT=0x5e782cb4186a53f1L;
    public static final int GENERATION_SLOT=-2;
    private enum Kind { FOX, HARE, DEER, MOTH, FISH, RAY }
    private record Spot(Kind kind,BlockPos at){}
    public WildFauna(){super(NoneFeatureConfiguration.CODEC);}
    private static long mix(long n){
        n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;
        n=(n^(n>>>27))*0x94d049bb133111ebL;
        return n^(n>>>31);
    }
    private static long key(long seed,int x,int z){return mix(seed^SALT^((long)x*0x9e3779b97f4a7c15L)^((long)z*0xc2b2ae3d27d4eb4fL));}
    /** At most one selected origin per 5x5 local neighborhood, ~4% before exclusions. */
    public static boolean candidate(long seed,int cx,int cz){
        if(WildDiscoveries.reserved(cx*16+8,cz*16+8)||WildDiscoveries.surveyCandidate(seed,cx,cz))return false;
        long value=key(seed,cx,cz);
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            if(dx==0&&dz==0)continue;
            int cmp=Long.compareUnsigned(key(seed,cx+dx,cz+dz),value);
            if(cmp>0||(cmp==0&&(dx<0||dx==0&&dz<0)))return false;
        }
        return true;
    }
    public static UUID occupantId(long seed,int cx,int cz){
        return UUID.nameUUIDFromBytes(("agartha:wild_fauna/"+seed+"/"+cx+"/"+cz).getBytes(StandardCharsets.UTF_8));
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        if(!(c.level() instanceof WorldGenRegion region)||!region.getLevel().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            ||!(c.chunkGenerator() instanceof NoiseBasedChunkGenerator n)||!n.stable(FRONTIER)
            ||!region.getLevel().getGameRules().get(GameRules.SPAWN_MOBS))return false;
        int cx=c.origin().getX()>>4,cz=c.origin().getZ()>>4;
        if(!region.getCenter().equals(new ChunkPos(cx,cz)))return false;
        long seed=region.getSeed();
        if(!candidate(seed,cx,cz))return false;
        var center=region.getChunk(cx,cz);
        if(!(center instanceof ProtoChunk chunk)||chunk instanceof ImposterProtoChunk||chunk.isUpgrading())return false;
        UUID uuid=occupantId(seed,cx,cz);
        // Be idempotent even if the same decoration operation is invoked twice.
        for(var tag:chunk.getEntities())if(tag.getIntOr("agartha_habitat_slot",-1)==GENERATION_SLOT
            ||tag.read("UUID",UUIDUtil.CODEC).filter(uuid::equals).isPresent())return false;
        for(int attempt=0;attempt<6;attempt++){
            long h=mix(key(seed,cx,cz)^((long)attempt*0x9e3779b97f4a7c15L));
            int x=cx*16+5+(int)Long.remainderUnsigned(h,6),z=cz*16+5+(int)Long.remainderUnsigned(h>>>12,6);
            if(WildDiscoveries.reserved(x,z))continue;
            int top=chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x&15,z&15)+1;
            FrontierRegion biome=FrontierRegion.fromBiome(chunk.getNoiseBiome(x>>2,96>>2,z>>2));
            Spot spot=select(region,chunk,x,z,top,biome,h);
            if(spot==null||!region.getWorldBorder().isWithinBounds(spot.at)||!region.ensureCanWrite(spot.at))continue;
            EntityType<? extends FaunaMob> type=switch(spot.kind){
                case FOX -> AgarthaFauna.POLAR_FOX.get();case HARE -> AgarthaFauna.WINTER_HARE.get();
                case DEER -> AgarthaFauna.AURORA_DEER.get();case MOTH -> AgarthaFauna.CRYSTAL_MOTH.get();
                case FISH -> AgarthaFauna.GLASSFIN.get();case RAY -> AgarthaFauna.CLOUD_RAY.get();
            };
            // Vanilla structure generation also creates against the backing level
            // then serializes through WorldGenRegion.addFreshEntity. Never add to
            // ServerLevel directly, nor query its entity tick/load state here.
            FaunaMob mob=type.create(region.getLevel(),EntitySpawnReason.STRUCTURE);
            if(mob==null)return false;
            mob.setUUID(uuid);mob.assignHabitatSlot(GENERATION_SLOT);
            mob.setPos(spot.at.getX()+.5,spot.at.getY(),spot.at.getZ()+.5);
            mob.setYRot((float)((h>>>24)&255)*(360f/256));
            if(mob instanceof FrontierAnimal animal)animal.establishGeneratedRoost(spot.at);
            else mob.setHomeTo(spot.at,12);
            mob.finalizeSpawn(region,region.getCurrentDifficultyAt(spot.at),EntitySpawnReason.STRUCTURE,null);
            return region.addFreshEntity(mob);
        }
        return false;
    }
    private static Spot select(WorldGenRegion region,ProtoChunk chunk,int x,int z,int top,FrontierRegion biome,long h){
        if(top<30||top>238)return null;
        return switch(biome){
            case SILVER_FOREST -> land(region,chunk,x,z,top,(h&1)==0?Kind.FOX:Kind.HARE);
            case SOLAR_FIELDS -> land(region,chunk,x,z,top,Kind.DEER);
            case FROZEN_LAKE -> {
                Spot fish=fish(chunk,x,z,top);yield fish!=null?fish:land(region,chunk,x,z,top,Kind.HARE);
            }
            case CRYSTAL_CAVES -> moth(region,chunk,x,z,top);
            case FLOATING_ISLANDS -> {
                BlockPos at=new BlockPos(x,top+2,z);
                yield top>=156&&chunk.getBlockState(new BlockPos(x,150,z)).isAir()&&air(chunk,at,4,3)
                    ?new Spot(Kind.RAY,at):null;
            }
            default -> null;
        };
    }
    private static Spot land(WorldGenRegion region,ProtoChunk c,int x,int z,int top,Kind kind){
        for(int y=top;y>=top-14;y--){
            BlockPos p=new BlockPos(x,y,z);var floor=c.getBlockState(p.below());
            if(!floor.is(BlockTags.LEAVES)&&floor.getFluidState().isEmpty()&&floor.isFaceSturdy(region,p.below(),Direction.UP)
                &&air(c,p,0,2))return new Spot(kind,p);
        }
        return null;
    }
    private static Spot moth(WorldGenRegion region,ProtoChunk c,int x,int z,int top){
        // Prefer a genuine cavern. Surface fall-back among crystal uplands is
        // allowed only when there is a small clear flight volume and solid floor.
        for(int y=top-7;y>=Math.max(25,top-58);y--){
            BlockPos p=new BlockPos(x,y,z);var floor=c.getBlockState(p.below());
            if(floor.getFluidState().isEmpty()&&floor.isFaceSturdy(region,p.below(),Direction.UP)&&air(c,p,1,3))
                return new Spot(Kind.MOTH,p.above());
        }
        Spot land=land(region,c,x,z,top,Kind.MOTH);
        return land!=null&&air(c,land.at,1,3)?new Spot(Kind.MOTH,land.at.above()):null;
    }
    private static Spot fish(ProtoChunk c,int x,int z,int top){
        for(int y=top-1;y>=top-6;y--){
            boolean water=true;BlockPos p=new BlockPos(x,y,z);
            for(int dx=-1;dx<=1&&water;dx++)for(int dz=-1;dz<=1;dz++){
                BlockState state=c.getBlockState(p.offset(dx,0,dz));
                if(!state.getFluidState().is(FluidTags.WATER)||!state.getFluidState().isSource()
                    ||!state.is(net.minecraft.world.level.block.Blocks.WATER)){water=false;break;}
            }
            if(water)return new Spot(Kind.FISH,p);
        }
        return null;
    }
    private static boolean air(ProtoChunk c,BlockPos p,int radius,int height){
        if(p.getY()<c.getMinY()||p.getY()+height>c.getMinY()+c.getHeight())return false;
        var pos=c.getPos();
        for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++)for(int dy=0;dy<height;dy++){
            var q=p.offset(dx,dy,dz);
            if((q.getX()>>4)!=pos.x()||(q.getZ()>>4)!=pos.z()||!c.getBlockState(q).isAir())return false;
        }
        return true;
    }
}
