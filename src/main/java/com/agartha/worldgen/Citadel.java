package com.agartha.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Shared palette plus the fixed layout table of the citadel. Every position lives here. */
final class Citadel {
    static final int FLOOR = CityStructure.FLOOR_Y;

    static final BlockState BRICKS = Blocks.QUARTZ_BRICKS.defaultBlockState();
    static final BlockState SMOOTH = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    static final BlockState CHISELED = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
    static final BlockState PACKED = Blocks.PACKED_ICE.defaultBlockState();
    static final BlockState BLUE = Blocks.BLUE_ICE.defaultBlockState();
    static final BlockState GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    static final BlockState LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
    static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();
    static final BlockState BLACKSTONE = Blocks.BLACKSTONE.defaultBlockState();
    static final BlockState POLISHED_DEEPSLATE = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    static final BlockState POLISHED_BLACKSTONE = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
    static final BlockState AIR = Blocks.AIR.defaultBlockState();

    record Zig(int cx, int cz, int r, int tiers, int tierH, int inset, int ribStep, int spireH) {
        int top() {
            return FLOOR + tiers * tierH;
        }

        int crownR() {
            return r - (tiers - 1) * inset;
        }

        int roomR(int level) {
            return r - (level + 1) * inset;
        }
    }

    record Spire(int cx, int cz, int shaft, int point) {
        int top() {
            return FLOOR + shaft + point;
        }
    }

    // Narrower steps and taller chambers frame the northbound road.
    static final Zig[] ZIGGURATS = {
        new Zig(0, -90, 42, 8, 9, 5, 10, 14),
        new Zig(72, -56, 30, 7, 9, 4, 9, 12),
        new Zig(-72, -56, 30, 7, 8, 4, 9, 12),
        new Zig(48, 40, 26, 8, 8, 3, 8, 10),
        new Zig(-48, 40, 26, 8, 9, 3, 8, 10),
        new Zig(-34, 164, 17, 5, 9, 3, 7, 10),
        new Zig(34, 164, 17, 5, 8, 3, 7, 10),
        new Zig(-42, 207, 22, 7, 9, 3, 8, 11),
        new Zig(42, 207, 22, 7, 8, 3, 8, 11),
        new Zig(0, 95, 18, 4, 4, 4, 6, 9),
        new Zig(86, 78, 18, 4, 4, 4, 6, 9),
        new Zig(-86, 78, 18, 4, 4, 4, 6, 9),
    };

    // dark gothic spires in the gaps and along the north rim, 46..59 tall over the floor
    static final Spire[] SPIRES = {
        new Spire(0, -146, 46, 13),
        new Spire(26, -140, 42, 12),
        new Spire(-26, -140, 42, 12),
        new Spire(50, -104, 44, 12),
        new Spire(-50, -104, 44, 12),
        new Spire(30, -40, 40, 11),
        new Spire(-30, -40, 40, 11),
        new Spire(30, 70, 44, 12),
        new Spire(-30, 70, 44, 12),
        new Spire(112, -8, 38, 10),
        new Spire(-112, -8, 38, 10),
        new Spire(24, 126, 36, 10),
        new Spire(-24, 126, 36, 10),
    };

    private Citadel() {
    }
}
