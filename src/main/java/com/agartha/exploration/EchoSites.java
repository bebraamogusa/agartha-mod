package com.agartha.exploration;

import com.agartha.worldgen.FrontierDecor;
import net.minecraft.core.BlockPos;

/** Version 1 site identity is the containing chunk, independent of terrain and visiting order. */
public final class EchoSites {
    private EchoSites() {}

    private static final String[][] ORDERS = {
        {"sun", "moon", "aurora"}, {"moon", "sun", "aurora"},
        {"sun", "aurora", "moon"}, {"moon", "aurora", "sun"},
        {"aurora", "moon", "sun"}, {"aurora", "sun", "moon"}
    };

    // The entire footprint is south of the old landmarks, off the axis and
    // short of island territory. No site on either side of the scenic reservation.
    static boolean inRegion(int x, int z) {
        return z >= 56 && z <= 70 && Math.abs((long)x) >= 4 && Math.abs((long)x) <= 36;
    }

    private static boolean eligible(long seed, int x, int z) {
        return inRegion(x, z) && !FrontierDecor.selected(seed, x, z);
    }

    private static long hash(long seed, int x, int z) {
        long n = seed ^ 0x41b29e8cd97401d3L ^ (x * 0x9e3779b97f4a7c15L) ^ (z * 0xd1b54a32d192ed03L);
        n = (n ^ (n >>> 30)) * 0xbf58476d1ce4e5b9L;
        n = (n ^ (n >>> 27)) * 0x94d049bb133111ebL;
        return n ^ (n >>> 31);
    }

    /** Local peaks in a seeded priority field. A failed terrain fit leaves a gap. */
    public static boolean candidate(long seed, int x, int z) {
        if (!eligible(seed, x, z)) return false;
        long priority = hash(seed, x, z);
        for (int i = x - 2; i <= x + 2; i++) {
            for (int j = z - 2; j <= z + 2; j++) {
                if ((i == x && j == z) || !eligible(seed, i, j)) continue;
                long other = hash(seed, i, j);
                if (other > priority || (other == priority && (i < x || (i == x && j < z)))) return false;
            }
        }
        return true;
    }

    /** Coordinates are local to the reader. The clue strip runs from gold to blue. */
    static record Site(int rotation, int style, int inscription, int keys, int offset) {
        BlockPos at(BlockPos reader, int x, int y, int z) {
            return switch (rotation) {
                case 1 -> reader.offset(-z, y, x);
                case 2 -> reader.offset(-x, y, -z);
                case 3 -> reader.offset(z, y, -x);
                default -> reader.offset(x, y, z);
            };
        }

        BlockPos key(BlockPos reader, int i) {
            return switch (i) {
                case 0 -> at(reader, -3, 0, 0);
                case 1 -> at(reader, 0, 0, 3);
                default -> at(reader, 3, 0, 0);
            };
        }

        String rune(int i) { return ORDERS[keys][i]; }
        String tile(int i) { return ORDERS[inscription][i]; }
        String note(int i) {
            return tile(switch (style) {
                case 1 -> 2 - i;
                case 2 -> i == 2 ? 2 : 1 - i;
                default -> i;
            });
        }
    }

    static Site site(long seed, int x, int z) {
        long n = hash(seed ^ 0x40716478f392acebL, x, z);
        return new Site((int)(n & 3), (int)((n >>> 2) % 3), (int)((n >>> 8) % 6),
            (int)((n >>> 16) % 6), (int)((n >>> 24) % 5));
    }

    public static String[] solution(long seed, int chunkX, int chunkZ) {
        Site station = site(seed, chunkX, chunkZ);
        return new String[]{station.note(0), station.note(1), station.note(2)};
    }
}
