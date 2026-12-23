package com.agartha.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Raised processional way running south off the plateau. The deck stands three blocks over the snow,
 * drops one block every sixteen, and lands flush with the snow at the plateau rim, z=228.
 */
final class Causeway {
    private static final int Z0 = 118;      // foot of the stair up onto the deck
    private static final int Z1 = 228;      // last deck block, flush with the snow
    private static final int TERRACE = 213; // where the road widens into the rim lookout
    private static final int HALF = 6;
    private static final int PEAK = Citadel.FLOOR + 3;
    private static final int FIRST_DROP = 165;
    private static final BlockState STEP = Blocks.QUARTZ_STAIRS.defaultBlockState()
        .setValue(StairBlock.FACING, Direction.SOUTH);

    private Causeway() {
    }

    static int deck(int z) {
        if (z < FIRST_DROP) {
            return PEAK;
        }
        return Math.max(Citadel.FLOOR, PEAK - (z - FIRST_DROP + 16) / 16);
    }

    static boolean covers(int x, int z) {
        return z >= Z0 && z <= Z1 && Math.abs(x) <= (z >= TERRACE ? HALF + 6 : HALF);
    }

    static void column(CityPiece.Column c, int x, int z) {
        int dx = Math.abs(x);
        boolean terrace = z >= TERRACE;

        if (z < Z0 + 3) {
            int top = Citadel.FLOOR + z - Z0;
            for (int p = Citadel.FLOOR; p <= top; p++) {
                c.set(p, Citadel.BRICKS);
            }
            c.set(top, STEP);
            return;
        }

        int y = deck(z);
        // Checkpoint 01. Twin quartz ribs enclose a backlit glass vault.
        if (z >= 133 && z <= 137 && dx <= 5) {
            int roof = y + 9 - Math.max(0, dx - 2);
            boolean rib = z == 133 || z == 137;
            if (dx == 5) {
                for (int h = y + 1; h < roof; h++) {
                    c.set(h, rib ? Citadel.BRICKS : h == y + 3 ? Citadel.LANTERN : Citadel.GLASS);
                }
            }
            c.set(roof, rib ? Citadel.CHISELED : dx == 0 ? Citadel.LANTERN : Citadel.GLASS);
            if (rib && dx >= 3) {
                c.set(roof + 1, Citadel.SMOOTH);
            }
        }
        // Raised wind screen behind the landing. Keep the centre line open to the lookout.
        if (z == 156 && dx >= 2 && dx <= 5) {
            for (int h = 1; h <= 3; h++) c.set(y+h, h == 2 ? Citadel.GLASS : Citadel.BRICKS);
        }
        if (dx == 5 && (z == 148 || z == 140 || z == 124)) {
            int height = z == 148 ? 2 : z == 140 ? 3 : 4;
            for (int h = 1; h < height; h++) c.set(y+h, Citadel.POLISHED_DEEPSLATE);
            c.set(y+height, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        }
        // Lanterns mark the northward path in fresh chunks without closing the walking lane.
        if (dx == 4 && (z == 145 || z == 133 || z == 121)) {
            c.set(y + 1, Citadel.CHISELED);
            c.set(y + 2, Citadel.LANTERN);
            c.set(y + 3, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        }
        int edge = terrace ? HALF + 6 : HALF;
        if (dx == edge || terrace && z == Z1) {
            c.set(y + 1, Citadel.CHISELED);
        }
        boolean drop = z >= FIRST_DROP && z < FIRST_DROP + 48 && (z - FIRST_DROP) % 16 == 0;
        c.set(y, dx == HALF || dx == 0 ? Citadel.BLUE :
            dx==2 || z==152 ? Citadel.PACKED : Dawn.SNOW);
        if (drop && dx < HALF) {
            c.set(y + 1, STEP.setValue(StairBlock.FACING, Direction.NORTH));
        }
        if (y > Citadel.FLOOR && z % 8 == 0 && dx % 4 == 0) {
            for (int p = Citadel.FLOOR; p < y; p++) {
                c.set(p, dx == 0 ? Citadel.CHISELED : Citadel.BRICKS);
            }
        }
        if (dx == HALF && z % 8 == 4) {
            c.set(y + 2, Citadel.LANTERN);
            c.set(y + 1, Citadel.CHISELED);
        }
        if (dx == 3 && z % 16 == 14 && z<158) {
            c.set(y + 1, Citadel.PACKED);
            c.set(y + 2, Citadel.BRICKS);
            c.set(y + 3, Citadel.SMOOTH);
        }
        if (dx == 3 && z<158 && z % 16 >= 6 && z % 16 <= 10) {
            c.set(y + 2, Citadel.SMOOTH);
            if (z % 16 == 7 || z % 16 == 9) {
                c.set(y + 1, Citadel.BRICKS);
            }
            if (z % 16 == 10) {
                c.set(y + 3, Citadel.CHISELED);
            }
        }
        if (terrace && dx == HALF + 5 && (z == 216 || z == 226)) {
            c.set(y + 1, Citadel.LANTERN);
        }
    }
}

