package com.agartha.worldgen;

import net.minecraft.world.level.block.state.BlockState;

/** Dark gothic tower: three tapering dark bands, two glazed window rows, a stepped stone point. */
final class Spire {
    private final Citadel.Spire sp;

    Spire(Citadel.Spire sp) {
        this.sp = sp;
    }

    boolean covers(int x, int z) {
        return Math.max(Math.abs(x - sp.cx()), Math.abs(z - sp.cz())) <= 4;
    }

    void column(CityPiece.Column c, int x, int z) {
        int dx = Math.abs(x - sp.cx());
        int dz = Math.abs(z - sp.cz());
        int d = Math.max(dx, dz);
        int along = Math.min(dx, dz);
        int shoulder = sp.shaft() * 6 / 10;
        int belfry = sp.shaft() * 8 / 10;

        for (int y = 0; y < sp.shaft(); y++) {
            int half = y < shoulder ? 3 : y < belfry ? 2 : 1;
            if (d > half) {
                continue;
            }
            boolean window = along == 0 && (y == shoulder - 2 || y == shoulder - 1
                || y == belfry - 2 || y == belfry - 1);
            c.set(Citadel.FLOOR + y, window ? Citadel.GLASS : dark(x, y, z));
        }

        for (int p = 0; p < sp.point(); p++) {
            boolean here = p == 0 ? d <= 1 : p == 1 ? dx + dz <= 1 : d == 0;
            if (here) {
                c.set(Citadel.FLOOR + sp.shaft() + p, dark(x, sp.shaft() + p, z));
            }
        }

        if (dx == 4 && dz == 4) {
            c.set(Citadel.FLOOR + 1, Citadel.LANTERN);
        }
    }

    private static BlockState dark(int x, int y, int z) {
        int h = Math.floorMod(x * 7 + y * 13 + z * 29, 4);
        if (h == 0) {
            return Citadel.BLACKSTONE;
        }
        if (h == 1) {
            return Citadel.POLISHED_DEEPSLATE;
        }
        if (h == 2) {
            return Citadel.POLISHED_BLACKSTONE;
        }
        return Citadel.DEEPSLATE;
    }
}
