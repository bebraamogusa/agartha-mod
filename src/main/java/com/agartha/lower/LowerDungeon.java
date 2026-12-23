package com.agartha.lower;

import com.agartha.Agartha;
import com.agartha.energy.AgarthaMachines;
import com.agartha.registry.AgarthaBlocks;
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
    private static BlockState floor(Area area,int x,int z){
        if(area==Area.LOBBY)return (x==0||z==112?AgarthaBlocks.GILDED_MARBLE:AgarthaBlocks.POLISHED_MARBLE).get().defaultBlockState();
        if(area==Area.FORGE)return (Math.abs(x)%5==0||Math.floorMod(z,5)==0?AgarthaBlocks.GILDED_MARBLE:AgarthaBlocks.POLISHED_MARBLE).get().defaultBlockState();
        if(area==Area.ARCHIVE)return (Math.floorMod(x+z,5)==0?AgarthaBlocks.ANCIENT_BRONZE.get():Blocks.DEEPSLATE_TILES).defaultBlockState();
        if(area==Area.CRYPT)return (Math.floorMod(x+z,7)==0?Blocks.PACKED_ICE:Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        if(area==Area.RUINS)return (Math.floorMod(x*31+z*13,12)<3?Blocks.CRACKED_DEEPSLATE_BRICKS:AgarthaBlocks.BRICKS.get()).defaultBlockState();
        if(x==0&&Math.floorMod(z,8)==0)return AgarthaBlocks.STAR_MOSAIC.get().defaultBlockState();
        return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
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
    /** Returns null for untouched natural rock. The only route is open, including its escape lift. */
    public static BlockState planned(int x,int y,int z){
        if(y<FLOOR||y>43)return null;
        Area area=area(x,z);
        if(area==Area.NONE){
            if(outerEdge(x,z) && y>=36&&y<=42)
                return (Math.floorMod(x+z,4)==0?AgarthaBlocks.ANCIENT_BRONZE.get():Blocks.DEEPSLATE_BRICKS).defaultBlockState();
            return null;
        }
        BlockState exact=special(new BlockPos(x,y,z));if(exact!=null)return exact;
        if(y==FLOOR)return floor(area,x,z);
        int ceiling=area==Area.CORRIDOR?41:43;
        if(y>=ceiling)return (area==Area.FORGE?AgarthaBlocks.ROOF_TILES.get():Blocks.DEEPSLATE_TILES).defaultBlockState();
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
        for(int x=minX;x<minX+16;x++)for(int z=minZ;z<minZ+16;z++)for(int y=FLOOR;y<=43;y++){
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
