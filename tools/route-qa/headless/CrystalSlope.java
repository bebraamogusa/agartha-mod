package gardenchecks;

import com.agartha.worldgen.AgarthaRuinsFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

final class CrystalSlope {
    static void run(net.minecraft.gametest.framework.GameTestHelper helper) {
        var level = helper.getLevel();
        var center = helper.absolutePos(new BlockPos(16,16,16));
        int ground = center.getY();
        // Clear a bounded volume and build a staircase of solid support under the plane.
        for(int x=-9;x<=9;x++) for(int z=-9;z<=9;z++) {
            int surface = ground - Math.max(0, x+5);
            for(int y=ground-16;y<=ground+23;y++) {
                level.setBlock(new BlockPos(center.getX()+x,y,center.getZ()+z),
                    (y==surface ? Blocks.SNOW_BLOCK : y<surface ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
            }
        }
        try {
            var method = AgarthaRuinsFeature.class.getDeclaredMethod("crystals", WorldGenLevel.class,
                RandomSource.class,int.class,int.class,int.class);
            method.setAccessible(true);
            method.invoke(new AgarthaRuinsFeature(NoneFeatureConfiguration.CODEC),level,
                RandomSource.create(2029),center.getX(),ground,center.getZ());
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Crystal generation failed",error);
        }
        int columns=0, downhill=0;
        for(int x=-9;x<=9;x++) for(int z=-9;z<=9;z++) {
            var base=new BlockPos(center.getX()+x,ground,center.getZ()+z);
            boolean crystal=false;
            for(int y=1;y<=21;y++) {
                var state=level.getBlockState(base.above(y));
                if(state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE)) crystal=true;
            }
            if(!crystal) continue;
            columns++;
            helper.assertTrue(level.getBlockState(base).is(Blocks.PACKED_ICE),"missing crystal footing "+base);
            if(x>-5) {
                downhill++;
                for(int y=-Math.max(0,x+5)+1;y<0;y++)
                    helper.assertTrue(level.getBlockState(base.offset(0,y,0)).is(Blocks.PACKED_ICE),
                        "floating footing "+base);
            }
        }
        helper.assertTrue(columns>0 && downhill>0,"no downhill crystals");
        helper.succeed();
    }
}
