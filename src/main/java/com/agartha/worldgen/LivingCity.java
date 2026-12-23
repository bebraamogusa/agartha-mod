package com.agartha.worldgen;

import com.agartha.teleport.AgarthaTeleport;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Adds the seven new occupations to a city when their actual homes are naturally ticking.
 * Existing blocks and residents are never replaced; each slot is established once per save.
 */
public final class LivingCity {
    private LivingCity() {}
    // Fixed slot order is the persisted bit assignment: append, never reorder.
    private record Site(String role, Supplier<EntityType<Resident>> type, BlockPos home, BlockPos work) {}
    private static Site site(String role, Supplier<EntityType<Resident>> type, int x, int z, int wx, int wz) {
        return new Site(role, type, new BlockPos(x,89,z), new BlockPos(wx,89,wz));
    }
    private static final Site[] SITES = {
        site("smith", Resident.SMITH, 71,118,74,131),
        site("archivist", Resident.ARCHIVIST,87,118,90,131),
        site("gardener", Resident.GARDENER,-71,146,-74,133),
        site("astronomer", Resident.ASTRONOMER,-87,118,-90,131),
        site("alchemist", Resident.ALCHEMIST,-103,146,-106,133),
        site("trader", Resident.TRADER,103,146,106,133),
        site("guard", Resident.GUARD,103,118,101,128)
    };
    private static final class Census extends SavedData {
        private int settled;
        private Census() {this(0);}
        private Census(int settled) {this.settled=settled;}
        boolean has(int slot) {return (settled & (1 << slot)) != 0;}
        void mark(int slot) {settled |= 1 << slot; setDirty();}
    }
    private static final Codec<Census> CODEC = RecordCodecBuilder.create(i ->
        i.group(Codec.INT.optionalFieldOf("settled",0).forGetter(c -> c.settled)).apply(i,Census::new));
    private static final SavedDataType<Census> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath("agartha","living_city"), Census::new, CODEC);

    public static UUID residentId(String role, BlockPos home) {
        return UUID.nameUUIDFromBytes(("agartha:resident/"+role+"/"+home.asLong()).getBytes(StandardCharsets.UTF_8));
    }

    public static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount()%80 != 0) return;
        ServerLevel level = event.getServer().getLevel(AgarthaTeleport.AGARTHA_LEVEL);
        if (level == null || level.players().isEmpty()) return;
        Census census = null;
        for (int i=0; i<SITES.length; i++) {
            Site site = SITES[i];
            BlockPos home = site.home();
            if (level.players().stream().noneMatch(p -> !p.isSpectator() && p.distanceToSqr(home.getCenter()) < 112*112)) continue;
            // Do not request chunks or inspect blocks in an unloaded / non-entity-ticking chunk.
            if (level.getChunkSource().getChunkNow(home.getX() >> 4, home.getZ() >> 4) == null
                || !level.isPositionEntityTicking(home)) continue;
            if (census == null) census = level.getDataStorage().computeIfAbsent(TYPE);
            if (census.has(i)) continue;
            UUID id = residentId(site.role(), home);
            // Recover an already-loaded resident after an interrupted save without making a second one.
            var existing = level.getEntity(id);
            if (existing != null) {
                if (existing instanceof Resident resident && resident.getType() == site.type().get()) census.mark(i);
                continue;
            }
            // Only establish occupations in original house interiors; if the player remodeled it, leave it alone.
            if (!level.getWorldBorder().isWithinBounds(home)
                || !level.getBlockState(home.below()).is(Blocks.SPRUCE_PLANKS)
                || !level.getBlockState(home).isAir() || !level.getBlockState(home.above()).isAir()) continue;
            Resident resident = site.type().get().create(level, EntitySpawnReason.STRUCTURE);
            if (resident == null) continue;
            resident.setUUID(id);
            resident.snapTo(home,0,0);
            resident.initializeProfession(home,site.work());
            if (!level.noCollision(resident)) continue;
            if (level.addFreshEntity(resident)) census.mark(i);
        }
    }
}
