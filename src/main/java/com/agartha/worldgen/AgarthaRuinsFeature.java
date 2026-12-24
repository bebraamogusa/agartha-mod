package com.agartha.worldgen;

import com.agartha.registry.FrontierBlocks;
import com.agartha.registry.DecorBlocks;
import com.agartha.registry.AgarthaBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

public final class AgarthaRuinsFeature extends Feature<NoneFeatureConfiguration> {
    private static BlockState quartz(){return AgarthaBlocks.MARBLE.get().defaultBlockState();}
    private static BlockState bricks(){return AgarthaBlocks.BRICKS.get().defaultBlockState();}
    private static BlockState gold(){return AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState();}
    private static BlockState ice(){return DecorBlocks.FROSTED_MARBLE.full().get().defaultBlockState();}
    private static BlockState packed(){return FrontierBlocks.ETERNAL_ICE.get().defaultBlockState();}
    private static BlockState glass(){return AgarthaBlocks.POLAR_GLASS.get().defaultBlockState();}
    private static BlockState lantern(){return DecorBlocks.GLACIAL_LIGHT.get().defaultBlockState();}
    private static final BlockState SNOWBLOCK = Blocks.SNOW_BLOCK.defaultBlockState();

    public AgarthaRuinsFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        if (Math.max(Math.abs(origin.getX()), Math.abs(origin.getZ())) < 242) {
            return false;
        }
        // Largest footprint: a spike offset four blocks plus its four-block skirt.
        // Leave the entire marked corridor and junctions outside every footprint.
        int x=origin.getX(),z=origin.getZ();
        if(Math.abs(Math.abs(x)-648)<=8 && Math.abs(z-24)<=10)return false;
        if(Math.max(Math.abs(x),Math.abs(z))<=1544){
            for(int dx=-8;dx<=8;dx++)for(int dz=-8;dz<=8;dz++)
                if(FrontierRegion.isTrailLane(x+dx,z+dz))return false;
        }
        int ground = origin.getY() - 1;
        if (ground < 60 || ground > 200) {
            return false;
        }
        if (level.isEmptyBlock(new BlockPos(origin.getX(), ground, origin.getZ()))) {
            return false;
        }
        int variant = random.nextInt(3);
        if (variant == 0) {
            crystals(level, random, origin.getX(), ground, origin.getZ());
        } else if (variant == 1) {
            gate(level, random, origin.getX(), ground, origin.getZ());
        } else {
            shrine(level, random, origin.getX(), ground, origin.getZ());
        }
        return true;
    }

    private void crystals(WorldGenLevel level, RandomSource random, int x, int ground, int z) {
        int spikes = 4 + random.nextInt(3);
        int tallest = 0;
        int tallestDx = 0;
        int tallestDz = 0;
        for (int i = 0; i < spikes; i++) {
            int dx = random.nextInt(9) - 4;
            int dz = random.nextInt(9) - 4;
            int h = 8 + random.nextInt(13);
            if (h > tallest) {
                tallest = h;
                tallestDx = dx;
                tallestDz = dz;
            }
            for (int y = 1; y <= h; y++) {
                int rad = Math.min(4, (h - y + 3) / 5);
                for (int ox = -rad; ox <= rad; ox++) {
                    for (int oz = -rad; oz <= rad; oz++) {
                        if (ox * ox + oz * oz <= rad * rad) {
                            if (y==1) {
                                // Anchor each actual footprint column, including the downhill fringe.
                                setFloor(level,x+dx+ox,ground,z+dz+oz,packed());
                            }
                            BlockState state = (ox + oz + y) % 4 == 0 ? ice() : packed();
                            set(level, x + dx + ox, ground + y, z + dz + oz, state);
                        }
                    }
                }
            }
        }
        set(level, x + tallestDx, ground + tallest + 1, z + tallestDz, lantern());
        set(level, x + tallestDx + 1, ground + tallest, z + tallestDz, glass());
        set(level, x + tallestDx - 1, ground + tallest, z + tallestDz, glass());
        set(level, x + tallestDx, ground + tallest, z + tallestDz + 1, glass());
        set(level, x + tallestDx, ground + tallest, z + tallestDz - 1, glass());
    }

    private void gate(WorldGenLevel level, RandomSource random, int x, int ground, int z) {
        boolean alongX = random.nextBoolean();
        floor(level, x, ground, z, 6);
        int height = 7 + random.nextInt(4);
        for (int s = -1; s <= 1; s++) {
            for (int y = 1; y <= height; y++) {
                setPillar(level, x, ground, z, s, -4, y, alongX);
                setPillar(level, x, ground, z, s, 4, y, alongX);
            }
            set(level, pillarX(x, s, -4, alongX), ground + height + 1, pillarZ(z, s, -4, alongX), SNOWBLOCK);
            set(level, pillarX(x, s, 4, alongX), ground + height + 1, pillarZ(z, s, 4, alongX), SNOWBLOCK);
        }
        boolean broken = random.nextInt(3) == 0;
        for (int o = -4; o <= 4; o++) {
            if (broken && Math.abs(o) <= 1) {
                continue;
            }
            for (int s = -1; s <= 1; s++) {
                set(level, pillarX(x, s, o, alongX), ground + height + 1, pillarZ(z, s, o, alongX), o == 0 ? gold() : bricks());
            }
        }
        if (!broken) {
            set(level, x, ground + height + 2, z, lantern());
        }
    }

    private static int pillarX(int x, int s, int o, boolean alongX) {
        return alongX ? x + o : x + s;
    }

    private static int pillarZ(int z, int s, int o, boolean alongX) {
        return alongX ? z + s : z + o;
    }

    private void setPillar(WorldGenLevel level, int x, int ground, int z, int s, int o, int y, boolean alongX) {
        BlockState state = y == 1 ? gold() : bricks();
        set(level, pillarX(x, s, o, alongX), ground + y, pillarZ(z, s, o, alongX), state);
    }

    private void shrine(WorldGenLevel level, RandomSource random, int x, int ground, int z) {
        floor(level, x, ground, z, 5);
        for (int ox = -3; ox <= 3; ox += 6) {
            for (int oz = -3; oz <= 3; oz += 6) {
                for (int y = 1; y <= 5; y++) {
                    set(level, x + ox, ground + y, z + oz, quartz());
                }
                set(level, x + ox, ground + 6, z + oz, gold());
                set(level, x + ox, ground + 7, z + oz, lantern());
            }
        }
        set(level, x, ground + 1, z, quartz());
        set(level, x, ground + 2, z, gold());
        Direction facing = Direction.from2DDataValue(random.nextInt(4));
        BlockPos chestPos = new BlockPos(x, ground + 3, z);
        if (chestPos.getY() >= level.getMinY() && chestPos.getY() < level.getMinY() + level.getHeight()) {
            level.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
            if (level.getBlockEntity(chestPos) instanceof RandomizableContainerBlockEntity chest) {
                if (random.nextBoolean()) {
                    chest.setLootTable(BuiltInLootTables.IGLOO_CHEST);
                } else {
                    chest.setLootTable(BuiltInLootTables.DESERT_PYRAMID);
                }
                chest.setLootTableSeed(random.nextLong());
            }
        }
    }

    private void floor(WorldGenLevel level, int x, int ground, int z, int radius) {
        for (int ox = -radius; ox <= radius; ox++) {
            for (int oz = -radius; oz <= radius; oz++) {
                if (ox * ox + oz * oz <= radius * radius + 2) {
                    setFloor(level, x + ox, ground, z + oz, bricks());
                }
            }
        }
    }

    private static void set(WorldGenLevel level, int x, int y, int z, BlockState state) {
        if (y < level.getMinY() || y >= level.getMinY() + level.getHeight()) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        if (level.isEmptyBlock(pos) || level.getBlockState(pos).is(Blocks.SNOW)) {
            level.setBlock(pos, state, 2);
        }
    }

    private static void setFloor(WorldGenLevel level, int x, int y, int z, BlockState state) {
        if (y < level.getMinY() || y >= level.getMinY() + level.getHeight()) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        BlockState current = level.getBlockState(pos);
        if (level.isEmptyBlock(pos) || current.is(Blocks.SNOW) || current.is(Blocks.SNOW_BLOCK)) {
            level.setBlock(pos, state, 2);
            for (BlockPos below = pos.below(); below.getY() >= level.getMinY(); below = below.below()) {
                if (!level.isEmptyBlock(below) && !level.getBlockState(below).is(Blocks.SNOW)) break;
                level.setBlock(below, packed(), 2);
            }
        }
    }
}
