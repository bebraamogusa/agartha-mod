package com.agartha.worldgen;

import com.agartha.worldgen.Citadel.Zig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The citadel piece: one column at a time, fixed order, so every write is a pure function of (x, y, z)
 * and pieces emitted from the mod-16 grid can overlap without fighting.
 */
public final class CityPiece extends StructurePiece {
    public static final BoundingBox BOX = new BoundingBox(-124, 78, -156, 124, 180, 240);
    public static final BlockPos CENTER = new BlockPos(BOX.getCenter().getX(), Citadel.FLOOR, BOX.getCenter().getZ());

    // Existing serialized pieces without a marker keep the original materials.
    private final int paletteVersion;

    private static final Ziggurat[] ZIGGURATS = new Ziggurat[Citadel.ZIGGURATS.length];
    private static final Spire[] SPIRES = new Spire[Citadel.SPIRES.length];

    static {
        for (int i = 0; i < Citadel.ZIGGURATS.length; i++) {
            ZIGGURATS[i] = new Ziggurat(Citadel.ZIGGURATS[i]);
        }
        for (int i = 0; i < Citadel.SPIRES.length; i++) {
            SPIRES[i] = new Spire(Citadel.SPIRES[i]);
        }
    }

    public CityPiece(BoundingBox box) {
        super(AgarthaWorldgen.CITY_PIECE.get(), 0, box);
        setOrientation(null);
        this.paletteVersion = 2;
    }

    public CityPiece(CompoundTag tag) {
        super(AgarthaWorldgen.CITY_PIECE.get(), tag);
        this.paletteVersion = tag.getIntOr("agartha_palette", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("agartha_palette", paletteVersion);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
        if (redundantOverlap(manager, chunkPos)) return;
        Column column = new Column(level, chunkBB, paletteVersion);
        int minX = Math.max(chunkBB.minX(), boundingBox.minX());
        int maxX = Math.min(chunkBB.maxX(), boundingBox.maxX());
        int minZ = Math.max(chunkBB.minZ(), boundingBox.minZ());
        int maxZ = Math.min(chunkBB.maxZ(), boundingBox.maxZ());
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                column.at(x, z);
                pave(column, x, z);
                boolean causeway = Causeway.covers(x,z);
                boolean occupied = causeway;
                for (Ziggurat ziggurat : ZIGGURATS) {
                    if (ziggurat.covers(x, z)) {
                        occupied = true;
                        ziggurat.column(column, x, z);
                    }
                }
                Dawn.relief(column,x,z);
                for (Spire spire : SPIRES) {
                    if (spire.covers(x, z)) {
                        occupied = true;
                        spire.column(column, x, z);
                    }
                }
                if (causeway) {
                    Causeway.column(column, x, z);
                }
                if (!occupied && !Homes.column(column,x,z) && !Dawn.street(column,x,z) && !WinterQuarter.pavilion(column,x,z)) WinterQuarter.landscape(column,x,z);
            }
        }
        Garden.generate(level, chunkBB, paletteVersion == 2);
        Archive.generate(level, chunkBB, paletteVersion == 2);
        WinterQuarter.settle(level, chunkBB);
        for (Zig zig : Citadel.ZIGGURATS) {
            int roomR = zig.roomR(0);
            chest(level, chunkBB, new BlockPos(zig.cx() + roomR - 2, Citadel.FLOOR + 1, zig.cz() + roomR - 2),
                zig.r() > 40 ? BuiltInLootTables.DESERT_PYRAMID : BuiltInLootTables.IGLOO_CHEST);
        }
        chest(level, chunkBB, new BlockPos(-11, Citadel.FLOOR + 1, 220), BuiltInLootTables.DESERT_PYRAMID);
        chest(level, chunkBB, new BlockPos(11, Citadel.FLOOR + 1, 220), BuiltInLootTables.IGLOO_CHEST);
    }

    // At z = +/-8 both grid starts can reference this chunk. The reference
    // position is the same for both, so identify the actual piece by identity.
    // Use only starts already required for this generation pass. Never suppress
    // a lone writer, an older palette or a custom/partial structure.
    private boolean redundantOverlap(StructureManager manager, ChunkPos pos) {
        if (Math.abs(pos.z()) != 8 || paletteVersion < 0 || paletteVersion > 2 || !BOX.equals(boundingBox)) return false;
        var starts = manager.startsForStructure(pos, structure -> structure instanceof CityStructure);
        if (starts.size() != 2) return false;
        CityPiece origin = null, secondary = null;
        for (var start : starts) {
            var pieces = start.getPieces();
            if (start.getChunkPos().x() != 0 || pieces.size() != 1 ||
                !(pieces.getFirst() instanceof CityPiece other) || other.paletteVersion < 0 ||
                other.paletteVersion > 2 || !BOX.equals(other.getBoundingBox())) return false;
            if (start.getChunkPos().z() == 0) origin = other;
            if (start.getChunkPos().z() == 2 * pos.z()) secondary = other;
        }
        if(origin==null||secondary==null||(this!=origin&&this!=secondary))return false;
        if(origin.paletteVersion!=secondary.paletteVersion){
            // Preserve an old piece's materials in a mixed fresh overlap chunk.
            // The preexisting v0/v1 combination still behaves exactly as before.
            return paletteVersion==2;
        }
        return paletteVersion>=1&&this==secondary;
    }

    private void chest(WorldGenLevel level, BoundingBox clip, BlockPos pos, ResourceKey<LootTable> loot) {
        createChest(level, clip, RandomSource.create(pos.asLong()), pos, loot, null);
    }

    private static void pave(Column c, int x, int z) {
        boolean plaza = Math.abs(x) <= 36 && z >= -44 && z <= 8;
        boolean axis = Math.abs(x) <= 6 && z >= -46 && z <= 8;
        boolean apron = Math.abs(x) <= 26 && z >= 8 && z <= 118;
        if (!plaza && !axis && !apron) {
            return;
        }
        c.set(Citadel.FLOOR, x % 12 == 0 || z % 12 == 0 ? Citadel.BLUE : Citadel.BRICKS);
    }

    /** One world column of the citadel, written top-down through a single reusable position. */
    public static final class Column {
        private final WorldGenLevel level;
        private final BoundingBox clip;
        private final int paletteVersion;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private int x;
        private int z;

        private Column(WorldGenLevel level, BoundingBox clip, int paletteVersion) {
            this.level = level;
            this.clip = clip;
            this.paletteVersion = paletteVersion;
        }

        boolean modernPalette() {
            return paletteVersion >= 1;
        }

        void at(int x, int z) {
            this.x = x;
            this.z = z;
        }

        void set(int y, BlockState state) {
            pos.set(x,y,z);
            if(clip.isInside(pos))level.setBlock(pos,paletteVersion==2?CityMaterials.architectural(state,x,y,z):state,2);
        }

        /** Unworked snow and terrain-shaped reflecting pools are not construction. */
        void setNatural(int y, BlockState state) {
            pos.set(x, y, z);
            if (clip.isInside(pos)) {
                level.setBlock(pos, state, 2);
            }
        }
    }
}



