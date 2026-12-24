package com.agartha.exploration;

import com.agartha.Agartha;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.DecorBlocks;
import com.agartha.registry.FrontierBlocks;
import com.agartha.teleport.AgarthaTeleport;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Entirely local to a single Solar Fields chunk. No writes on failed terrain fits. */
final class EchoStationFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<NoiseGeneratorSettings> FRONTIER = ResourceKey.create(
        Registries.NOISE_SETTINGS, Identifier.fromNamespaceAndPath(Agartha.MODID, "frontier"));
    private static final int[][] CENTERS = {{8,8}, {6,6}, {9,6}, {6,9}, {9,9}};

    EchoStationFeature() { super(NoneFeatureConfiguration.CODEC); }

    static boolean validCenter(BlockPos pos, int cx, int cz) {
        for (int[] c : CENTERS) {
            if (pos.getX() == cx * 16 + c[0] && pos.getZ() == cz * 16 + c[1]) return true;
        }
        return false;
    }

    /** Only report a real, visible reader in an already loaded chunk, never a predicted site. */
    static BlockPos nearby(ServerPlayer player, CompoundTag data) {
        var world = player.level();
        var here = player.blockPosition();
        BlockPos best = null;
        double distance = 96 * 96;
        int cx = here.getX() >> 4, cz = here.getZ() >> 4;
        for (int x = cx - 6; x <= cx + 6; x++) for (int z = cz - 6; z <= cz + 6; z++) {
            if (!EchoSites.inRegion(x, z) || data.getIntOr(x + "," + z, 0) == EchoStations.COMPLETE) continue;
            var chunk = world.getChunkSource().getChunkNow(x, z);
            if (chunk == null) continue;
            for (int[] c : CENTERS) {
                int bx = 16 * x + c[0], bz = 16 * z + c[1];
                var pos = new BlockPos(bx, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz), bz);
                if (pos.distSqr(here) < distance && chunk.getBlockState(pos).is(EchoStations.READER.get())) {
                    distance = pos.distSqr(here);
                    best = pos;
                }
            }
        }
        return best;
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!(context.level() instanceof WorldGenRegion level)
                || !level.getLevel().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
                || !(context.chunkGenerator() instanceof NoiseBasedChunkGenerator noise)
                || !noise.stable(FRONTIER)) return false;
        int cx = context.origin().getX() >> 4, cz = context.origin().getZ() >> 4;
        long seed = level.getSeed();
        if (!EchoSites.candidate(seed, cx, cz)) return false;
        var site = EchoSites.site(seed, cx, cz);
        for (int i = 0; i < CENTERS.length; i++) {
            var c = CENTERS[(site.offset() + i) % CENTERS.length];
            var center = new BlockPos(cx * 16 + c[0], 0, cz * 16 + c[1]);
            if (tryCourt(level, center, site)) return true;
        }
        return false;
    }

    private static boolean soft(BlockState state) {
        return state.isAir() || state.is(Blocks.SNOW) || state.is(FrontierBlocks.DAWN_FLOWER.get());
    }

    private static int ground(WorldGenLevel level, BlockPos column) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, column.getX(), column.getZ()) - 1;
        if (y < level.getMinY() + 2 || y > level.getMinY() + level.getHeight() - 9) return Integer.MIN_VALUE;
        if (soft(level.getBlockState(column.atY(y)))) y--;
        var base = level.getBlockState(column.atY(y));
        return base.is(Blocks.GRASS_BLOCK) || base.is(Blocks.DIRT) || base.is(Blocks.STONE)
            || base.is(Blocks.SNOW_BLOCK) || base.is(Blocks.CALCITE) || base.is(FrontierBlocks.STAR_SAND.get())
            ? y : Integer.MIN_VALUE;
    }

    private static boolean tryCourt(WorldGenLevel level, BlockPos center, EchoSites.Site site) {
        Map<BlockPos, Integer> surface = new LinkedHashMap<>();
        int high = Integer.MIN_VALUE, low = Integer.MAX_VALUE;
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            if (Math.abs(x) + Math.abs(z) > 5) continue;
            var col = site.at(center, x, 0, z);
            int y = ground(level, col);
            if (y == Integer.MIN_VALUE) return false;
            high = Math.max(high, y);
            low = Math.min(low, y);
            if (high - low > 2) return false;
            surface.put(col, y);
        }
        // A two-block-high exit. Allow a single extra step down to the
        // natural surface, but never span a gully or excavate the hillside.
        Map<BlockPos, Block> plan = new LinkedHashMap<>();
        boolean approach = false;
        for (int x = -1; x <= 1; x++) {
            var outside = site.at(center, x, 0, -4);
            int y = ground(level, outside);
            if (y < high - 1 || y > high + 2) continue;
            if (y == high - 1) {
                int landing = ground(level, site.at(center, x, 0, -5));
                if (landing < high - 1 || landing > high + 1) continue;
                plan.put(outside.atY(high), AgarthaBlocks.MARBLE.get());
            }
            approach = true;
        }
        if (!approach) return false;

        var reader = center.atY(high + 2);
        for (var entry : surface.entrySet()) {
            var col = entry.getKey();
            for (int y = entry.getValue() + 1; y <= high; y++) {
                plan.put(col.atY(y), DecorBlocks.DEEP_BRICKS.full().get());
            }
            int radius = Math.max(Math.abs(center.getX() - col.getX()), Math.abs(center.getZ() - col.getZ()));
            plan.put(col.atY(high + 1), radius == 3 ? DecorBlocks.CARVED_FRIEZE.get() : AgarthaBlocks.POLISHED_MARBLE.get());
        }
        plan.put(reader, EchoStations.READER.get());
        plan.put(site.at(reader,-2,-1,-1), AgarthaBlocks.GILDED_MARBLE.get());
        plan.put(site.at(reader, 2,-1,-1), AgarthaBlocks.ROOF_TILES.get());
        for (int i = 0; i < 3; i++) {
            plan.put(site.at(reader, i - 1, -1, -1), mosaic(site.tile(i)));
            plan.put(site.key(reader, i), EchoStations.rune(site.rune(i)));
        }
        frame(plan, site, reader);
        for (var pos : plan.keySet()) {
            if ((pos.getX() >> 4) != (center.getX() >> 4) || (pos.getZ() >> 4) != (center.getZ() >> 4)
                || !level.ensureCanWrite(pos) || !soft(level.getBlockState(pos))) return false;
        }
        for (var entry : plan.entrySet()) level.setBlock(entry.getKey(), entry.getValue().defaultBlockState(), 2);
        return true;
    }

    private static Block mosaic(String rune) {
        return switch (rune) {
            case "sun" -> DecorBlocks.SUN_MOSAIC.get();
            case "moon" -> DecorBlocks.MOON_MOSAIC.get();
            default -> DecorBlocks.AURORA_MOSAIC.get();
        };
    }

    private static void frame(Map<BlockPos, Block> plan, EchoSites.Site site, BlockPos reader) {
        for (int side : new int[]{-1, 1}) {
            BlockPos foot = site.at(reader, 2 * side, 0, 2);
            switch (site.style()) {
                case 0 -> { // An intact solar lintel above the rear key.
                    plan.put(foot, AgarthaBlocks.SOLAR_COLUMN_BASE.get());
                    plan.put(foot.above(), AgarthaBlocks.SOLAR_COLUMN.get());
                    plan.put(foot.above(2), AgarthaBlocks.SOLAR_COLUMN_CAPITAL.get());
                    plan.put(foot.above(4), DecorBlocks.SUN_CAGE_LANTERN.get());
                }
                case 1 -> { // A broken colonnade, leaning visually towards the blue end.
                    int height = side > 0 ? 4 : 1;
                    for (int y = 0; y < height; y++) plan.put(foot.above(y), DecorBlocks.BRONZE_PILLAR.get());
                    plan.put(foot.above(height), DecorBlocks.AURORA_CAGE_LANTERN.get());
                    plan.put(site.at(reader, side * 2, 0, -2), DecorBlocks.DEEP_BRICKS.full().get());
                }
                default -> { // Two stepped wings with a light at each tip.
                    for (int j = 0; j < 2; j++) {
                        var base = site.at(reader, side * 2, 0, 2 - 4 * j);
                        plan.put(base, AgarthaBlocks.CHISELED_MARBLE.get());
                        plan.put(base.above(), DecorBlocks.AURORITE_GLASS.get());
                        plan.put(base.above(2), DecorBlocks.AURORA_CAGE_LANTERN.get());
                        plan.put(site.at(reader, side * 3, 0, 2 - 4 * j), AgarthaBlocks.GILDED_MARBLE.get());
                    }
                }
            }
        }
        if (site.style() == 0) {
            for (int x = -2; x <= 2; x++) {
                plan.put(site.at(reader, x, 3, 2), x == 0 ? DecorBlocks.SUN_MOSAIC.get() : DecorBlocks.CARVED_FRIEZE.get());
            }
        }
    }
}
