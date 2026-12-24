package com.agartha.worldgen;

import com.agartha.Agartha;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.DecorBlocks;
import com.agartha.registry.FrontierBlocks;
import com.agartha.teleport.AgarthaTeleport;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Frontier deposits, trail caches and natural clusters. No tick hook, no save mutation
 * outside a fresh feature placement. Geometry never crosses a chunk boundary. */
public final class WildDiscoveries extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<NoiseGeneratorSettings> FRONTIER=ResourceKey.create(
        Registries.NOISE_SETTINGS,Identifier.fromNamespaceAndPath(Agartha.MODID,"frontier"));
    private static final long SURVEY=0x5ca7e31e43fa122bL,SCENERY=0x157cab42a80de611L;
    private static final int CANDIDATES=6;
    public WildDiscoveries(){super(NoneFeatureConfiguration.CODEC);}

    static long mix(long n){
        n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;
        n=(n^(n>>>27))*0x94d049bb133111ebL;
        return n^(n>>>31);
    }
    static long key(long seed,int x,int z,long salt){
        return mix(seed^salt^((long)x*0x9e3779b97f4a7c15L)^((long)z*0xc2b2ae3d27d4eb4fL));
    }
    private static long abs(int n){return Math.abs((long)n);}
    private static boolean near(int x,int z,int cx,int cz,int r){
        return Math.abs((long)x-cx)<=r&&Math.abs((long)z-cz)<=r;
    }
    public static boolean reserved(int x,int z){
        long r=Math.max(abs(x),abs(z));
        // Early RC2 progression and all Echo-site cells are within this boundary.
        // Leave the original southern approach clear as far as its marked road extends.
        return r<1200||(r<=1600&&Math.min(abs(x),abs(z))<34)
            ||near(x,z,8,1288,96)||near(x,z,68,1288,96)||near(x,z,136,1432,40)
            ||FrontierSlice.nearTrail(x,z,5);
    }
    public static boolean surveyCandidate(long seed,int cx,int cz){
        if(reserved(cx*16+8,cz*16+8))return false;
        long value=key(seed,cx,cz,SURVEY);
        // Local maxima, NOT one randomly chosen cell per grid square.
        // Min Chebyshev distance >2 chunks, no owning lattice and no neighbor reads.
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            if(dx==0&&dz==0)continue;
            long other=key(seed,cx+dx,cz+dz,SURVEY);
            int cmp=Long.compareUnsigned(other,value);
            if(cmp>0||(cmp==0&&(dx<0||dx==0&&dz<0)))return false;
        }
        return true;
    }
    public static boolean sceneryCandidate(long seed,int cx,int cz){
        return !reserved(cx*16+8,cz*16+8)
            && !surveyCandidate(seed,cx,cz)
            && Long.remainderUnsigned(key(seed,cx,cz,SCENERY),4)==0;
    }
    private static int local(long key,int bits){return 5+(int)Long.remainderUnsigned(key>>>bits,6);}
    private static Direction facing(long key){
        return switch((int)((key>>>20)&3)){
            case 0 -> Direction.NORTH;
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            default -> Direction.WEST;
        };
    }
    private static long trial(long seed,int cx,int cz,int attempt){
        return mix(key(seed,cx,cz,SURVEY)^((long)attempt*0x9e3779b97f4a7c15L));
    }
    private static BlockState marker(FrontierRegion r){
        return switch(r){
            case SILVER_FOREST -> DecorBlocks.AURORA_MOSAIC.get().defaultBlockState();
            case CRYSTAL_CAVES -> Blocks.AMETHYST_BLOCK.defaultBlockState();
            case FROZEN_LAKE -> DecorBlocks.MOON_MOSAIC.get().defaultBlockState();
            case SOLAR_FIELDS -> DecorBlocks.SUN_MOSAIC.get().defaultBlockState();
            case FLOATING_ISLANDS -> AgarthaBlocks.STAR_MOSAIC.get().defaultBlockState();
            default -> Blocks.AIR.defaultBlockState();
        };
    }
    private static BlockState lantern(FrontierRegion r){
        return (r==FrontierRegion.SOLAR_FIELDS?DecorBlocks.SUN_CAGE_LANTERN:DecorBlocks.AURORA_CAGE_LANTERN)
            .get().defaultBlockState();
    }
    private static boolean validFoot(FrontierSlice s,BlockPos p,FrontierRegion r){
        return p!=null && s.inside(p.above())&&!reserved(p.getX(),p.getZ())
            && p.getY()>=72&&p.getY()<=236
            && (r!=FrontierRegion.FLOATING_ISLANDS||p.getY()>=155)
            && FrontierRegion.fromBiome(s.level.getBiome(p))==r
            && s.fullNatural(p.below());
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        if(!c.level().getLevel().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            ||!(c.chunkGenerator() instanceof NoiseBasedChunkGenerator n)||!n.stable(FRONTIER))return false;
        FrontierSlice s=new FrontierSlice(c.level(),c.origin());
        int cx=s.minX>>4,cz=s.minZ>>4;
        long seed=s.level.getSeed();
        boolean survey=surveyCandidate(seed,cx,cz);
        if(!survey&&!sceneryCandidate(seed,cx,cz))return false;
        for(int i=0;i<CANDIDATES;i++){
            long h=trial(seed,cx,cz,i);
            BlockPos foot=s.surface(s.minX+local(h,0),s.minZ+local(h,12));
            if(foot==null)continue;
            FrontierRegion r=FrontierRegion.fromBiome(s.level.getBiome(foot));
            if(r==FrontierRegion.CITY||!validFoot(s,foot,r))continue;
            Direction face=facing(h);
            if(survey?cache(s,r,foot,face,h):natural(s,r,new Plan(s,r),foot,face,h))return true;
        }
        return false;
    }

    /** Evidence of a genuine generated landmark for the independent optional lore journal.
     * Checks only the clicked chest's loaded chunk; the lore gives no material reward.
     * Intended to remain discoverable for all visitors after shared chest loot unpacks. */
    public static FrontierRegion discoverAt(ServerLevel level,BlockPos p){
        if(!level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            ||level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)==null
            ||reserved(p.getX(),p.getZ()))return FrontierRegion.CITY;
        int cx=p.getX()>>4,cz=p.getZ()>>4;
        if(!surveyCandidate(level.getSeed(),cx,cz))return FrontierRegion.CITY;
        BlockState chest=level.getBlockState(p);
        if(!chest.is(Blocks.CHEST)||!level.getBlockState(p.below()).is(AgarthaBlocks.RUNIC_TILE.get()))
            return FrontierRegion.CITY;
        FrontierRegion r=FrontierRegion.fromBiome(level.getBiome(p));
        if(r==FrontierRegion.CITY)return r;
        for(int i=0;i<CANDIDATES;i++){
            long h=trial(level.getSeed(),cx,cz,i);
            if(p.getX()!=cx*16+local(h,0)||p.getZ()!=cz*16+local(h,12)
                ||chest.getValue(ChestBlock.FACING)!=facing(h))continue;
            BlockPos behind=p.relative(facing(h).getOpposite());
            if((behind.getX()>>4)==cx&&(behind.getZ()>>4)==cz&&
                level.getBlockState(behind).is(marker(r).getBlock())&&
                level.getBlockState(behind.above()).is(lantern(r).getBlock()))return r;
        }
        return FrontierRegion.CITY;
    }

    private static final class Plan {
        final FrontierSlice s;final FrontierRegion r;
        final Map<BlockPos,BlockState> cells=new LinkedHashMap<>();
        Plan(FrontierSlice s,FrontierRegion r){this.s=s;this.r=r;}
        boolean can(BlockPos p){
            return s.inside(p)&&!reserved(p.getX(),p.getZ())&&
                FrontierRegion.fromBiome(s.level.getBiome(p))==r&&!cells.containsKey(p)&&cells.size()<128;
        }
        boolean put(BlockPos p,BlockState state){
            if(!can(p)||!FrontierSlice.clear(s.state(p)))return false;
            cells.put(p,state);return true;
        }
        boolean floor(BlockPos p,BlockState state){
            if(!can(p)||!s.fullNatural(p))return false;
            cells.put(p,state);return true;
        }
        boolean tower(BlockPos p,BlockState... blocks){
            if(!validFoot(s,p,r)||cells.size()+blocks.length>128)return false;
            for(int i=0;i<blocks.length;i++)if(!can(p.above(i))||!FrontierSlice.clear(s.state(p.above(i))))return false;
            for(int i=0;i<blocks.length;i++)cells.put(p.above(i),blocks[i]);
            return true;
        }
        BlockPos at(BlockPos p,int dx,int dz){return s.surface(p.getX()+dx,p.getZ()+dz);}
        boolean commit(){return s.apply(cells);}
    }
    private static boolean cache(FrontierSlice s,FrontierRegion r,BlockPos p,Direction front,long h){
        // Players must be able to open the chest and stand at its front without excavation.
        BlockPos approach=p.relative(front),behind=p.relative(front.getOpposite());
        if(!s.inside(approach.above())||!s.fullNatural(approach.below())
            ||!FrontierSlice.clear(s.state(approach))||!FrontierSlice.clear(s.state(approach.above()))
            ||!s.fullNatural(behind.below())||!FrontierSlice.clear(s.state(p.above())))return false;
        for(Direction side:Direction.Plane.HORIZONTAL)if(s.state(p.relative(side)).is(Blocks.CHEST))return false;
        Plan plan=new Plan(s,r);
        if(!plan.floor(p.below(),AgarthaBlocks.RUNIC_TILE.get().defaultBlockState())
            ||!plan.put(p,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,front))
            ||!plan.tower(behind,marker(r),lantern(r)))return false;
        // A recognisable local silhouette, assembled from independently safe fragments.
        // Leave the central approach, top of the chest and marker witness unobstructed.
        Direction left=front.getCounterClockWise();
        int flip=(h&1)==0?1:-1;
        int[][] points={{-2,-1},{2,-1},{-3,-2},{2,-2},{3,0},{-2,2}};
        for(int i=0;i<points.length;i++){
            int side=points[i][0]*flip, fore=points[i][1];
            BlockPos at=plan.at(p,left.getStepX()*side+front.getStepX()*fore,
                left.getStepZ()*side+front.getStepZ()*fore);
            cacheDetail(plan,r,at,i,front);
        }
        if(!plan.commit())return false;
        if(s.level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity chest){
            chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,Identifier.fromNamespaceAndPath(
                Agartha.MODID,"chests/wild_"+r.name().toLowerCase(Locale.ROOT))));
            chest.setLootTableSeed(p.asLong()^s.level.getSeed()^SURVEY);
        }
        return true;
    }
    private static BlockState frost(){return FrontierBlocks.ETERNAL_ICE.get().defaultBlockState();}
    private static BlockState amethyst(){return Blocks.AMETHYST_BLOCK.defaultBlockState();}
    private static BlockState crystal(){return FrontierBlocks.CRYSTAL_CLUSTER.get().defaultBlockState();}
    private static BlockState cloud(){return FrontierBlocks.CLOUD_STONE.get().defaultBlockState();}
    private static BlockState wood(Direction d){
        return FrontierBlocks.SILVER_SPRUCE_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,d.getAxis());
    }
    private static void cacheDetail(Plan p,FrontierRegion r,BlockPos at,int part,Direction d){
        if(at==null)return;
        var calcite=AgarthaBlocks.POLISHED_MARBLE.get().defaultBlockState();
        var stone=DecorBlocks.LUNAR_BASALT.get().defaultBlockState();
        var pillar=FrontierBlocks.SILVER_SPRUCE_LOG.get().defaultBlockState();
        var marble=DecorBlocks.SOLAR_MARBLE.full().get().defaultBlockState();
        var frieze=DecorBlocks.CARVED_FRIEZE.get().defaultBlockState();
        switch(r){
            case SILVER_FOREST -> {
                // Two weathered camp uprights, a low timber fragment and rock remains.
                switch(part){
                    case 0 -> p.tower(at,stone,pillar,pillar);
                    case 1 -> p.tower(at,pillar,pillar);
                    case 2 -> p.tower(at,wood(d));
                    case 3 -> p.tower(at,DecorBlocks.DEEP_BRICKS.full().get().defaultBlockState());
                    case 4 -> p.tower(at,wood(d.getClockWise()));
                    default -> p.tower(at,stone);
                }
            }
            case CRYSTAL_CAVES -> {
                switch(part){
                    case 0 -> p.tower(at,DecorBlocks.DEEP_BRICKS.full().get().defaultBlockState(),amethyst(),amethyst(),crystal());
                    case 1 -> p.tower(at,calcite,amethyst(),crystal());
                    case 2 -> p.tower(at,calcite,crystal());
                    case 3 -> p.tower(at,amethyst(),amethyst());
                    case 4 -> p.tower(at,calcite);
                    default -> p.tower(at,DecorBlocks.DEEP_BRICKS.full().get().defaultBlockState(),crystal());
                }
            }
            case FROZEN_LAKE -> {
                // A broken cairn with wind-scoured outer ice ribs.
                switch(part){
                    case 0 -> p.tower(at,calcite,DecorBlocks.FROSTED_MARBLE.full().get().defaultBlockState(),frost());
                    case 1 -> p.tower(at,AgarthaBlocks.POLAR_GLASS.get().defaultBlockState(),frost(),frost());
                    case 2 -> p.tower(at,DecorBlocks.FROSTED_MARBLE.full().get().defaultBlockState(),frost());
                    case 3 -> p.tower(at,AgarthaBlocks.POLAR_GLASS.get().defaultBlockState());
                    case 4 -> p.tower(at,frost());
                    default -> p.tower(at,DecorBlocks.FROSTED_MARBLE.full().get().defaultBlockState());
                }
            }
            case SOLAR_FIELDS -> {
                // Broken sundial: a pale raised gnomon and low radial masonry fragments.
                switch(part){
                    case 0 -> p.tower(at,marble,frieze,marble,AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState());
                    case 1 -> p.tower(at,marble,frieze);
                    case 2,3 -> p.tower(at,marble);
                    case 4 -> p.tower(at,calcite);
                    default -> p.tower(at,marble);
                }
            }
            case FLOATING_ISLANDS -> {
                // Remnants of a compact observatory, grounded on solid cloud-stone.
                switch(part){
                    case 0 -> p.tower(at,cloud(),frieze,calcite,calcite);
                    case 1 -> p.tower(at,cloud(),frieze,calcite);
                    case 2 -> p.tower(at,cloud(),calcite);
                    case 3 -> p.tower(at,cloud(),amethyst(),crystal());
                    case 4 -> p.tower(at,cloud());
                    default -> p.tower(at,calcite);
                }
            }
            default -> {}
        }
    }
    // Local geometry grammar. Optional stacks fail independently and never replace plants,
    // paths, pre-existing structures or another feature. No new resource/ore vein.
    private static boolean accent(Plan p,FrontierRegion r,BlockPos at,int variant,Direction d){
        if(at==null)return false;
        return switch(r){
            case SILVER_FOREST -> switch(variant){
                case 0 -> p.tower(at,wood(d));
                case 1 -> p.tower(at,FrontierBlocks.SILVER_SPRUCE_LOG.get().defaultBlockState());
                case 2 -> p.tower(at,Blocks.COBBLESTONE.defaultBlockState(),Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                default -> p.tower(at,Blocks.CALCITE.defaultBlockState());
            };
            case CRYSTAL_CAVES -> switch(variant){
                case 0 -> p.tower(at,Blocks.CALCITE.defaultBlockState(),amethyst(),crystal());
                case 1 -> p.tower(at,Blocks.TUFF.defaultBlockState(),amethyst(),amethyst(),crystal());
                case 2 -> p.tower(at,Blocks.CALCITE.defaultBlockState(),crystal());
                default -> p.tower(at,Blocks.TUFF.defaultBlockState(),amethyst());
            };
            case FROZEN_LAKE -> switch(variant){
                case 0 -> p.tower(at,Blocks.PACKED_ICE.defaultBlockState(),frost(),Blocks.BLUE_ICE.defaultBlockState(),frost());
                case 1 -> p.tower(at,Blocks.BLUE_ICE.defaultBlockState(),frost());
                case 2 -> p.tower(at,Blocks.PACKED_ICE.defaultBlockState());
                default -> p.tower(at,Blocks.PACKED_ICE.defaultBlockState(),frost(),frost());
            };
            case SOLAR_FIELDS -> switch(variant){
                case 0 -> p.tower(at,DecorBlocks.SOLAR_MARBLE.full().get().defaultBlockState());
                case 1 -> p.tower(at,DecorBlocks.CARVED_FRIEZE.get().defaultBlockState(),
                    AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState());
                case 2 -> p.tower(at,Blocks.CALCITE.defaultBlockState());
                default -> p.tower(at,Blocks.SANDSTONE.defaultBlockState(),Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            };
            case FLOATING_ISLANDS -> switch(variant){
                case 0 -> p.tower(at,cloud(),Blocks.CALCITE.defaultBlockState());
                case 1 -> p.tower(at,cloud(),cloud(),Blocks.CALCITE.defaultBlockState());
                case 2 -> p.tower(at,cloud());
                default -> p.tower(at,cloud(),Blocks.AMETHYST_BLOCK.defaultBlockState(),crystal());
            };
            default -> false;
        };
    }
    private static boolean natural(FrontierSlice s,FrontierRegion r,Plan plan,BlockPos f,Direction face,long h){
        if(!accent(plan,r,f,(int)(h&3),face))return false;
        // A compact irregular group around the dominant formation; never a repeated square.
        for(int j=0;j<5;j++){
            long bit=mix(h+j*0x9e3779b97f4a7c15L);
            int dx=(int)((bit>>>2)%7)-3,dz=(int)((bit>>>13)%7)-3;
            if(dx==0&&dz==0)continue;
            accent(plan,r,plan.at(f,dx,dz),(int)((bit>>>32)&3),face);
        }
        return plan.commit();
    }
}
