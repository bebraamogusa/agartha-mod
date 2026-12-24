package com.agartha.lower;

import com.agartha.registry.FrontierBlocks;
import com.agartha.Agartha;
import com.agartha.energy.AgarthaMachines;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.DecorBlocks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** An enclosed, fully traversable authored lower city. Each call writes only the origin chunk. */
public final class LowerDungeon extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,Agartha.MODID);
    public static final Supplier<Feature<NoneFeatureConfiguration>> DUNGEON=FEATURES.register("lower_dungeon",LowerDungeon::new);
    public static final int FLOOR=35, FEET=36;
    private static final int VAULT_TOP=49;
    public static final BlockPos ENTRY=new BlockPos(0,FEET,112), EXIT_PANEL=new BlockPos(0,FEET,116);
    public static final BlockPos RECORD_RUINS=new BlockPos(-18,FEET,82), RECORD_CRYPT=new BlockPos(18,FEET,62);
    public static final BlockPos RECORD_ARCHIVE=new BlockPos(-20,FEET,35), RESTORE_PANEL=new BlockPos(-9,FEET,47);
    public static final BlockPos FORGE=new BlockPos(0,FEET,0), CORE_PANEL=new BlockPos(0,FEET,-5);
    public static final BlockPos[] CACHE_POSITIONS={new BlockPos(-17,FEET,91),new BlockPos(17,FEET,70)};
    public static final BlockPos[] ENCOUNTERS={
        new BlockPos(-12,FEET,86),new BlockPos(12,FEET,65),new BlockPos(-15,FEET,43),
        new BlockPos(15,FEET,68),new BlockPos(-14,FEET,92),new BlockPos(-15,FEET,33)
    };
    public LowerDungeon(){super(NoneFeatureConfiguration.CODEC);}
    static void register(IEventBus bus){FEATURES.register(bus);}
    public enum Area { NONE, LOBBY, RUINS, CRYPT, ARCHIVE, FORGE, CORRIDOR }
    private static boolean rect(int x,int z,int x1,int x2,int z1,int z2){return x>=x1&&x<=x2&&z>=z1&&z<=z2;}
    public static Area area(int x,int z){
        if(rect(x,z,-6,6,102,118))return Area.LOBBY;
        if(rect(x,z,-20,-5,77,95))return Area.RUINS;
        if(rect(x,z,5,20,57,73))return Area.CRYPT;
        if(rect(x,z,-22,-5,30,51))return Area.ARCHIVE;
        if(rect(x,z,-10,10,-9,15))return Area.FORGE;
        if(rect(x,z,-2,2,13,105)||rect(x,z,-4,-3,85,88)||rect(x,z,3,4,63,66)||rect(x,z,-4,-3,39,42))
            return Area.CORRIDOR;
        return Area.NONE;
    }
    private static boolean wallEdge(int x,int z){
        return area(x-1,z)==Area.NONE||area(x+1,z)==Area.NONE||area(x,z-1)==Area.NONE||area(x,z+1)==Area.NONE;
    }
    private static boolean outerEdge(int x,int z){
        if(area(x,z)!=Area.NONE)return false;
        return area(x-1,z)!=Area.NONE||area(x+1,z)!=Area.NONE||area(x,z-1)!=Area.NONE||area(x,z+1)!=Area.NONE;
    }
    private static BlockState oldFloor(Area area,int x,int z){
        if(area==Area.LOBBY)return (x==0||z==112?AgarthaBlocks.GILDED_MARBLE:AgarthaBlocks.POLISHED_MARBLE).get().defaultBlockState();
        if(area==Area.FORGE)return (Math.abs(x)%5==0||Math.floorMod(z,5)==0?AgarthaBlocks.GILDED_MARBLE:AgarthaBlocks.POLISHED_MARBLE).get().defaultBlockState();
        if(area==Area.ARCHIVE)return (Math.floorMod(x+z,5)==0?AgarthaBlocks.ANCIENT_BRONZE.get():Blocks.DEEPSLATE_TILES).defaultBlockState();
        if(area==Area.CRYPT)return (Math.floorMod(x+z,7)==0?Blocks.PACKED_ICE:Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        if(area==Area.RUINS)return (Math.floorMod(x*31+z*13,12)<3?Blocks.CRACKED_DEEPSLATE_BRICKS:AgarthaBlocks.BRICKS.get()).defaultBlockState();
        if(x==0&&Math.floorMod(z,8)==0)return AgarthaBlocks.STAR_MOSAIC.get().defaultBlockState();
        return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    }
    /** Accept the exact legacy immutable room floor as well as this new material at the same encounter coordinate.
     * A player-modified unrelated floor still cannot establish a fresh encounter. */
    public static boolean matchesEncounterFloor(BlockPos feet,BlockState actual){
        Area a=area(feet.getX(),feet.getZ());
        if(a==Area.NONE)return false;
        int x=feet.getX(),z=feet.getZ();
        return actual.equals(oldFloor(a,x,z))||actual.equals(culturalFloor(a,x,z));
    }
    private static BlockState culturalFloor(Area a,int x,int z){
        return cultural(oldFloor(a,x,z),a,35);
    }
    private static BlockState cultural(BlockState state,Area a,int y){
        if(state==null)return null;
        var b=state.getBlock();
        if(b==Blocks.SEA_LANTERN)return DecorBlocks.GLACIAL_LIGHT.get().defaultBlockState();
        if(b==Blocks.OCHRE_FROGLIGHT)return (a==Area.ARCHIVE?DecorBlocks.LUNAR_LIGHT:DecorBlocks.SOLAR_LIGHT).get().defaultBlockState();
        if(b==Blocks.CRACKED_DEEPSLATE_BRICKS)return DecorBlocks.LUNAR_BASALT.get().defaultBlockState();
        if(b==Blocks.DEEPSLATE_TILES||b==Blocks.DEEPSLATE_BRICKS)return DecorBlocks.DEEP_BRICKS.full().get().defaultBlockState();
        if(b==Blocks.POLISHED_DEEPSLATE)return (a==Area.CRYPT?DecorBlocks.FROSTED_MARBLE.full().get():DecorBlocks.LUNAR_BASALT.get()).defaultBlockState();
        if(b==Blocks.PACKED_ICE)return (y==FLOOR?FrontierBlocks.ETERNAL_ICE.get():DecorBlocks.FROSTED_MARBLE.full().get()).defaultBlockState();
        if(b==Blocks.BLUE_ICE)return FrontierBlocks.ETERNAL_ICE.get().defaultBlockState();
        if(b==Blocks.AMETHYST_BLOCK)return AgarthaBlocks.AURORITE.get().defaultBlockState();
        return state;
    }
    private static BlockState special(BlockPos p){
        if(p.equals(EXIT_PANEL)||p.equals(CORE_PANEL))return Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
        if(p.equals(RECORD_RUINS))return Blocks.CARTOGRAPHY_TABLE.defaultBlockState();
        if(p.equals(RECORD_CRYPT))return Blocks.NOTE_BLOCK.defaultBlockState();
        if(p.equals(RECORD_ARCHIVE))return Blocks.CHISELED_BOOKSHELF.defaultBlockState();
        if(p.equals(RESTORE_PANEL))return Blocks.LODESTONE.defaultBlockState();
        if(p.equals(FORGE))return AgarthaMachines.SUN_FORGE.get().defaultBlockState();
        if(p.equals(FORGE.east())||p.equals(FORGE.west()))return AgarthaMachines.RESONATOR.get().defaultBlockState();
        for(BlockPos record:new BlockPos[]{EXIT_PANEL,RECORD_RUINS,RECORD_CRYPT,RECORD_ARCHIVE,RESTORE_PANEL,FORGE,CORE_PANEL}){
            if(p.equals(record.below()))return AgarthaBlocks.ANCIENT_BRONZE.get().defaultBlockState();
            if(p.equals(record.above())&&!record.equals(FORGE))return AgarthaBlocks.LANTERN.get().defaultBlockState();
        }
        for(BlockPos cache:CACHE_POSITIONS)if(p.equals(cache))return Blocks.CHEST.defaultBlockState();
        return null;
    }
    /** Distinct chamber vaults, fully within the surrounding deepslate.
     * The old floor/record/cache/spawn coordinates and corridor width are unchanged. */
    private static int vault(Area area,int x,int z){
        int w;
        return switch(area){
            case CORRIDOR -> 41;
            case LOBBY -> 46-Math.abs(x)/2;
            case RUINS -> 46-Math.abs(x+13)/3;
            case CRYPT -> 48-Math.abs(x-12)/2;
            case ARCHIVE -> {w=Math.max(Math.abs(x+13),Math.abs(z-40));yield 48-w/3;}
            case FORGE -> 49-Math.abs(x)/2;
            case NONE -> 43;
        };
    }
    private static BlockState vaultMaterial(Area area,int x,int y,int z,int ceiling){
        if(y==ceiling && Math.floorMod(z,6)==0){
            if(Math.floorMod(x,5)==0)return (area==Area.CRYPT?Blocks.SEA_LANTERN:Blocks.OCHRE_FROGLIGHT).defaultBlockState();
            return (area==Area.FORGE?AgarthaBlocks.GILDED_MARBLE.get():
                area==Area.CRYPT?Blocks.PACKED_ICE:AgarthaBlocks.ANCIENT_BRONZE.get()).defaultBlockState();
        }
        return (switch(area){
            case LOBBY->AgarthaBlocks.POLISHED_MARBLE.get();
            case RUINS->Blocks.CRACKED_DEEPSLATE_BRICKS;
            case CRYPT->Blocks.BLUE_ICE;
            case ARCHIVE->DecorBlocks.DEEP_BRICKS.full().get();
            case FORGE->AgarthaBlocks.ROOF_TILES.get();
            default->Blocks.DEEPSLATE_TILES;
        }).defaultBlockState();
    }
    /** Returns null for untouched natural rock. Every original record/cache
     * and escape lift is still accessible; decorative vaults never occupy
     * the walkable portion of the old floor plan. */
    public static BlockState planned(int x,int y,int z){
        // Exact special marker types are deliberately not among cultural() substitutions.
        BlockState state=legacyPlanned(x,y,z);
        return state==null||state.isAir()?state:cultural(state,area(x,z),y);
    }
    private static BlockState legacyPlanned(int x,int y,int z){
        if(y<FLOOR||y>VAULT_TOP)return null;
        Area area=area(x,z);
        if(area==Area.NONE){
            if(outerEdge(x,z) && y>=36&&y<=46)
                return (Math.floorMod(x+z,4)==0?AgarthaBlocks.ANCIENT_BRONZE.get():Blocks.DEEPSLATE_BRICKS).defaultBlockState();
            return null;
        }
        BlockState exact=special(new BlockPos(x,y,z));if(exact!=null)return exact;
        if(y==FLOOR)return oldFloor(area,x,z);
        int ceiling=vault(area,x,z);
        if(y>=ceiling)return vaultMaterial(area,x,y,z,ceiling);
        // Lit overhead ribs repeat along corridors instead of floor obstructions.
        // Leave at least four full open blocks above the walking surface.
        if(area==Area.CORRIDOR && y==40 && Math.floorMod(z,7)==0)
            return (x==0?Blocks.SEA_LANTERN:AgarthaBlocks.ANCIENT_BRONZE.get()).defaultBlockState();
        if(area!=Area.CORRIDOR && y==ceiling-1 && Math.floorMod(z,6)==0)
            return (Math.floorMod(x,5)==0?Blocks.OCHRE_FROGLIGHT:
                area==Area.CRYPT?Blocks.PACKED_ICE:DecorBlocks.CARVED_FRIEZE.get()).defaultBlockState();
        // Upper wall friezes and suspended archive/crystal light, not extra
        // ground-level collision around any encounter, record or narrow branch.
        if(area!=Area.CORRIDOR&&wallEdge(x,z)&&y>=42&&y<=43 && Math.floorMod(x+z,5)==0)
            return (switch(area){
                case LOBBY->DecorBlocks.CARVED_FRIEZE.get();
                case RUINS->Blocks.CRACKED_DEEPSLATE_BRICKS;
                case CRYPT->Blocks.AMETHYST_BLOCK;
                case ARCHIVE->Blocks.SEA_LANTERN;
                case FORGE->AgarthaBlocks.GILDED_MARBLE.get();
                default->Blocks.DEEPSLATE_TILES;
            }).defaultBlockState();
        // Sparse edge pillars and floor-supported light; never close any 2-wide branch.
        if(area!=Area.CORRIDOR&&wallEdge(x,z)&&Math.floorMod(x+2*z,9)==0){
            if(y==36)return AgarthaBlocks.SOLAR_COLUMN_BASE.get().defaultBlockState();
            if(y==37||y==38)return AgarthaBlocks.SOLAR_COLUMN.get().defaultBlockState();
            if(y==39)return AgarthaBlocks.SOLAR_COLUMN_CAPITAL.get().defaultBlockState();
        }
        if(area==Area.CORRIDOR && x==-2 && Math.floorMod(z,12)==0 && y==36)
            return AgarthaBlocks.LANTERN.get().defaultBlockState();
        if(area!=Area.CORRIDOR&&wallEdge(x,z)&&Math.floorMod(x+z,8)==0&&y==36)
            return AgarthaBlocks.LANTERN.get().defaultBlockState();
        if(area==Area.CRYPT&&wallEdge(x,z)&&Math.floorMod(x+z,6)==1 && y<=38)
            return AgarthaBlocks.AURORITE.get().defaultBlockState();
        if(area==Area.RUINS&&wallEdge(x,z)&&Math.floorMod(x+z,7)==0 && y==36)
            return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        return Blocks.AIR.defaultBlockState();
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        WorldGenLevel level=c.level();if(!level.getLevel().dimension().equals(LowerAgartha.LOWER_LEVEL))return false;
        int minX=Math.floorDiv(c.origin().getX(),16)*16,minZ=Math.floorDiv(c.origin().getZ(),16)*16;
        if(minX>23||minX+15<-23||minZ>119||minZ+15<-10)return false;
        boolean changed=false;
        for(int x=minX;x<minX+16;x++)for(int z=minZ;z<minZ+16;z++)for(int y=FLOOR;y<=VAULT_TOP;y++){
            BlockState state=planned(x,y,z); if(state==null)continue;
            BlockPos p=new BlockPos(x,y,z);
            if(!level.ensureCanWrite(p))return false;
            changed|=level.setBlock(p,state,2);
        }
        for(BlockPos p:CACHE_POSITIONS)if(p.getX()>=minX&&p.getX()<minX+16&&p.getZ()>=minZ&&p.getZ()<minZ+16 &&
            level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity chest){
            chest.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("agartha","chests/lower_cache")));
            chest.setLootTableSeed(p.asLong()^level.getSeed()^0x4c6f776572L);
        }
        return changed;
    }
}
