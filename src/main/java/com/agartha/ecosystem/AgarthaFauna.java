package com.agartha.ecosystem;

import com.agartha.Agartha;
import com.agartha.teleport.AgarthaTeleport;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wildlife inhabits fixed safe neighborhoods of the current city's terrain, not new biomes. */
public final class AgarthaFauna {
    private static final DeferredRegister<EntityType<?>> TYPES =
        DeferredRegister.create(Registries.ENTITY_TYPE, Agartha.MODID);
    public static final Supplier<EntityType<PolarFox>> POLAR_FOX = TYPES.register("polar_fox",
        () -> EntityType.Builder.<PolarFox>of(PolarFox::new, MobCategory.CREATURE)
            .sized(.65F,.75F).eyeHeight(.55F).noLootTable().clientTrackingRange(10)
            .build(key("polar_fox")));
    public static final Supplier<EntityType<AuroraDeer>> AURORA_DEER = TYPES.register("aurora_deer",
        () -> EntityType.Builder.<AuroraDeer>of(AuroraDeer::new, MobCategory.CREATURE)
            .sized(1.0F,1.8F).eyeHeight(1.55F).passengerAttachments(1.42F)
            .noLootTable().clientTrackingRange(10).build(key("aurora_deer")));
    public static final Supplier<EntityType<CloudWhale>> CLOUD_WHALE = TYPES.register("cloud_whale",
        () -> EntityType.Builder.<CloudWhale>of(CloudWhale::new, MobCategory.MISC)
            .sized(10.0F,4.0F).eyeHeight(2.5F).noLootTable().clientTrackingRange(16)
            .updateInterval(3).build(key("cloud_whale")));
    public static final Supplier<EntityType<PolarOwl>> POLAR_OWL = TYPES.register("polar_owl",
        () -> EntityType.Builder.<PolarOwl>of(PolarOwl::new,MobCategory.CREATURE)
            .sized(.65F,.75F).eyeHeight(.55F).noLootTable().clientTrackingRange(10)
            .build(key("polar_owl")));
    public static final Supplier<EntityType<AuroraFirefly>> AURORA_FIREFLY = TYPES.register("aurora_firefly",
        () -> EntityType.Builder.<AuroraFirefly>of(AuroraFirefly::new,MobCategory.MISC)
            .sized(.28F,.28F).eyeHeight(.14F).noLootTable().clientTrackingRange(6).updateInterval(3)
            .build(key("aurora_firefly")));
    public static final Supplier<EntityType<SnowSpirit>> SNOW_SPIRIT = TYPES.register("snow_spirit",
        () -> EntityType.Builder.<SnowSpirit>of(SnowSpirit::new,MobCategory.CREATURE)
            .sized(.55F,.55F).eyeHeight(.4F).noLootTable().clientTrackingRange(10)
            .build(key("snow_spirit")));
    public static final Supplier<EntityType<FrontierAnimal.CrystalMoth>> CRYSTAL_MOTH =
        animal("crystal_moth", FrontierAnimal.CrystalMoth::new, .55F, .32F, MobCategory.MISC);
    public static final Supplier<EntityType<FrontierAnimal.Glassfin>> GLASSFIN =
        animal("glassfin", FrontierAnimal.Glassfin::new, .53F, .36F, MobCategory.WATER_AMBIENT);
    public static final Supplier<EntityType<FrontierAnimal.WinterHare>> WINTER_HARE =
        animal("winter_hare", FrontierAnimal.WinterHare::new, .56F, .77F, MobCategory.CREATURE);
    public static final Supplier<EntityType<FrontierAnimal.CloudRay>> CLOUD_RAY =
        animal("cloud_ray", FrontierAnimal.CloudRay::new, 1.65F, .54F, MobCategory.MISC);

    private static <T extends FrontierAnimal> Supplier<EntityType<T>> animal(String name,
            EntityType.EntityFactory<T> factory, float width, float height, MobCategory category) {
        return TYPES.register(name, () -> EntityType.Builder.of(factory, category)
            .sized(width, height).eyeHeight(height * .66F).noLootTable().clientTrackingRange(10)
            .updateInterval(3).build(key(name)));
    }

    private static ResourceKey<EntityType<?>> key(String id) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Agartha.MODID,id));
    }

    private AgarthaFauna() {}
    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener(AgarthaFauna::attributes);
        NeoForge.EVENT_BUS.addListener(AgarthaFauna::nearbyHabitats);
        NeoForge.EVENT_BUS.addListener(FrontierHabitats::nearby);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(CRYSTAL_MOTH.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4).build());
        event.put(GLASSFIN.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).build());
        event.put(WINTER_HARE.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10)
            .add(Attributes.MOVEMENT_SPEED,.26).build());
        event.put(CLOUD_RAY.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).build());
        event.put(POLAR_FOX.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH,12)
            .add(Attributes.MOVEMENT_SPEED,.29).add(Attributes.FOLLOW_RANGE,24).build());
        event.put(AURORA_DEER.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH,26)
            .add(Attributes.MOVEMENT_SPEED,.26).add(Attributes.FOLLOW_RANGE,24)
            .add(Attributes.STEP_HEIGHT,1.0).build());
        event.put(CLOUD_WHALE.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH,80)
            .add(Attributes.MOVEMENT_SPEED,.10).add(Attributes.KNOCKBACK_RESISTANCE,1.0).build());
        event.put(POLAR_OWL.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,12)
            .add(Attributes.MOVEMENT_SPEED,.2).build());
        event.put(AURORA_FIREFLY.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,4)
            .add(Attributes.MOVEMENT_SPEED,.08).build());
        event.put(SNOW_SPIRIT.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,16)
            .add(Attributes.MOVEMENT_SPEED,.2).build());
    }

    private enum Kind { FOX, DEER, WHALE, OWL, FIREFLY, SPIRIT }
    // Never renumber these bits; later releases can add habitat slots without duplicating existing wildlife.
    private record Habitat(int id,Kind kind,int x,int z) {}
    private static final Habitat[] HABITATS = {
        new Habitat(0,Kind.FOX,-8,217), new Habitat(1,Kind.FOX,8,217),
        new Habitat(2,Kind.DEER,-116,99), new Habitat(3,Kind.DEER,-119,104),
        new Habitat(4,Kind.DEER,116,99), new Habitat(5,Kind.DEER,119,104),
        new Habitat(6,Kind.WHALE,60,-20),
        new Habitat(7,Kind.OWL,70,126), new Habitat(8,Kind.OWL,-70,126),
        new Habitat(9,Kind.FIREFLY,68,112), new Habitat(10,Kind.FIREFLY,72,112),
        new Habitat(11,Kind.FIREFLY,-68,112), new Habitat(12,Kind.FIREFLY,-72,112),
        new Habitat(13,Kind.SPIRIT,24,-15), new Habitat(14,Kind.SPIRIT,-24,-15)
    };

    // A settled habitat does not refill on load, re-entry, or when an animal dies.
    // These are a small persistent population, just like the city residents; never take a tamed
    // deer from a player or manufacture replacements simply because an entity's chunk is unloaded.
    private static final class Ledger extends SavedData {
        private int mask;
        // Retry bookkeeping is transient. Only the original settled mask is serialized.
        private final long[] retryAfter=new long[HABITATS.length];
        private Ledger() { this(0); }
        private Ledger(int mask) { this.mask=mask; }
        private static final Codec<Ledger> CODEC = RecordCodecBuilder.create(i ->
            i.group(Codec.INT.optionalFieldOf("settled",0).forGetter(l -> l.mask))
                .apply(i,Ledger::new));
        private static final SavedDataType<Ledger> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Agartha.MODID,"wildlife_habitats"),Ledger::new,CODEC);
        boolean settled(int id) { return (mask & 1 << id) != 0; }
        boolean allSettled() { int all=(1<<HABITATS.length)-1;return (mask&all)==all; }
        boolean retryReady(int id,long now) { return now>=retryAfter[id]; }
        void delayRetry(int id,long now) { retryAfter[id]=now+200; }
        void settle(int id) { if(!settled(id)){mask |= 1 << id;setDirty();} }
    }

    private static void nearbyHabitats(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
            || !player.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            || Math.floorMod(player.tickCount+player.getId(),100)!=0) return;
        ServerLevel level=player.level();
        Ledger ledger=null;
        long now=level.getGameTime();
        for (Habitat h:HABITATS) {
            double dx=player.getX()-h.x(), dz=player.getZ()-h.z();
            if (dx*dx+dz*dz>96*96 || (ledger!=null && ledger.settled(h.id())) || !loaded(level,h.x(),h.z())) continue;
            if(ledger==null)ledger=level.getDataStorage().computeIfAbsent(Ledger.TYPE);
            if(ledger.allSettled())return;
            if(ledger.settled(h.id()) || !ledger.retryReady(h.id(),now))continue;
            // Recovery for an already loaded occupant of this slot (e.g. data recovered separately).
            AABB around=new AABB(h.x()-24,65,h.z()-24,h.x()+24,230,h.z()+24);
            if (!level.getEntitiesOfClass(FaunaMob.class,around,m -> m.habitatSlot()==h.id()).isEmpty()) {
                ledger.settle(h.id());
                continue;
            }
            if (spawn(level,h)) ledger.settle(h.id());
            else if(candidateChunksReady(level,h.x(),h.z(),h.kind()==Kind.WHALE?6:4))
                ledger.delayRetry(h.id(),now);
        }
    }

    private static boolean spawn(ServerLevel level,Habitat h) {
        FaunaMob mob=switch(h.kind()) {
            case FOX -> POLAR_FOX.get().create(level,EntitySpawnReason.STRUCTURE);
            case DEER -> AURORA_DEER.get().create(level,EntitySpawnReason.STRUCTURE);
            case WHALE -> CLOUD_WHALE.get().create(level,EntitySpawnReason.STRUCTURE);
            case OWL -> POLAR_OWL.get().create(level,EntitySpawnReason.STRUCTURE);
            case FIREFLY -> AURORA_FIREFLY.get().create(level,EntitySpawnReason.STRUCTURE);
            case SPIRIT -> SNOW_SPIRIT.get().create(level,EntitySpawnReason.STRUCTURE);
        };
        if (mob==null) return false;
        mob.assignHabitatSlot(h.id());
        if (mob instanceof CloudWhale whale) {
            whale.setCityRoute();
            if (!loadedBox(level,whale.getBoundingBox()) ||
                !level.isInWorldBounds(whale.blockPosition().above(5)) ||
                !level.getWorldBorder().isWithinBounds(whale.getBoundingBox())) return false;
        } else if (mob instanceof AuroraFirefly firefly) {
            BlockPos source=new BlockPos(h.x(),89,h.z());
            if(!firefly.seedLight(level,source) || !LocalFlight.clear(level,firefly,firefly.position(),source)) return false;
        } else {
            BlockPos chosen=null;
            for(int r=0;r<=3 && chosen==null;r++) for(int dx=-r;dx<=r && chosen==null;dx++) for(int dz=-r;dz<=r;dz++) {
                if(Math.max(Math.abs(dx),Math.abs(dz))!=r) continue;
                int x=h.x()+dx,z=h.z()+dz;
                if(!loaded(level,x,z)) continue;
                int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
                for(int dy=0;dy<=3;dy++) {
                    int py=y-dy;
                    if(dy==3) {
                        // Thin snow can occupy the heightmap "air" cell. Ascend one block
                        // only over a snow layer backed by a full, dry collision face.
                        BlockPos top=new BlockPos(x,y,z), backing=top.below();
                        if(!level.getBlockState(top).is(Blocks.SNOW)) continue;
                        var support=level.getBlockState(backing);
                        if(!support.getFluidState().isEmpty()
                            || !Block.isFaceFull(support.getCollisionShape(level,backing),Direction.UP)) continue;
                        py=y+1;
                    }
                    BlockPos p=new BlockPos(x,py,z);
                    if(!safeFloor(level,p)) continue;
                    mob.snapTo(p,0,0);
                    if(mob instanceof SnowSpirit) mob.setPos(p.getX()+.5,p.getY()+.55,p.getZ()+.5);
                    else if(mob instanceof PolarOwl) mob.setPos(p.getX()+.5,p.getY()+.05,p.getZ()+.5);
                    if(loadedBox(level,mob.getBoundingBox()) &&
                        level.getWorldBorder().isWithinBounds(mob.getBoundingBox()) &&
                        level.noCollision(mob,mob.getBoundingBox()) && !level.containsAnyLiquid(mob.getBoundingBox())) {
                        chosen=p; break;
                    }
                }
                if(chosen!=null) break;
            }
            if(chosen==null) return false;
            mob.setHomeTo(chosen,h.kind()==Kind.FOX ? 18 : 12);
        }
        return level.isPositionEntityTicking(mob.blockPosition()) && level.addFreshEntity(mob);
    }

    /** Delay only scans of genuinely available but invalid habitats. A missing neighbor
     * is not a failed habitat: next normal player poll can retry as soon as it loads. */
    static boolean candidateChunksReady(ServerLevel level,int x,int z,int radius) {
        BlockPos.MutableBlockPos probe=new BlockPos.MutableBlockPos();
        for(int cx=(x-radius)>>4;cx<=(x+radius)>>4;cx++)for(int cz=(z-radius)>>4;cz<=(z+radius)>>4;cz++) {
            if(level.getChunkSource().getChunkNow(cx,cz)==null
                || !level.isPositionEntityTicking(probe.set(cx<<4,89,cz<<4)))return false;
        }
        return true;
    }

    static boolean loaded(ServerLevel level,int x,int z) {
        return level.getChunkSource().getChunkNow(Math.floorDiv(x,16),Math.floorDiv(z,16))!=null;
    }
    static boolean loadedBox(ServerLevel level,AABB box) {
        for(int x=Math.floorDiv((int)Math.floor(box.minX),16);x<=Math.floorDiv((int)Math.floor(box.maxX),16);x++)
            for(int z=Math.floorDiv((int)Math.floor(box.minZ),16);z<=Math.floorDiv((int)Math.floor(box.maxZ),16);z++)
                if(level.getChunkSource().getChunkNow(x,z)==null) return false;
        return true;
    }

    static boolean safeFloor(ServerLevel level,BlockPos pos) {
        if (!loaded(level,pos.getX(),pos.getZ()) || !level.isInWorldBounds(pos.below()) ||
            !level.isInWorldBounds(pos.above(2)) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var below=pos.below();
        var ground=level.getBlockState(below);
        return (Block.isFaceFull(ground.getCollisionShape(level,below),Direction.UP) || ground.is(Blocks.SNOW))
            && ground.getFluidState().isEmpty() && !ground.is(Blocks.MAGMA_BLOCK) && !ground.is(Blocks.CACTUS)
            && !ground.is(Blocks.CAMPFIRE) && !ground.is(Blocks.SOUL_CAMPFIRE) && !ground.is(Blocks.POWDER_SNOW)
            && !ground.is(Blocks.WITHER_ROSE) && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above());
    }
}

