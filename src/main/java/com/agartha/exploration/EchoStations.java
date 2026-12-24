package com.agartha.exploration;

import com.agartha.Agartha;
import com.agartha.registry.AgarthaItems;
import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** No shared puzzle switches, timers, ticking blocks or entity/chunk tickets. */
public final class EchoStations {
    private static final String DATA = "agartha:echo_stations";
    static final int COMPLETE = 4;
    private static final int LEAVES = 6;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Agartha.MODID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Agartha.MODID);
    static final DeferredBlock<Block> READER = node("reader", 13);
    private static final DeferredBlock<Block> SUN = node("sun", 8);
    private static final DeferredBlock<Block> MOON = node("moon", 8);
    private static final DeferredBlock<Block> AURORA = node("aurora", 8);

    private EchoStations() {}

    private static DeferredBlock<Block> node(String name, int light) {
        // Like end portal frames, the four functional stones stay in the world.
        // No BlockItem or drop can reproduce a station at a different location.
        return BLOCKS.registerSimpleBlock("echo_" + name, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.QUARTZ).strength(-1F, 3600000F).sound(SoundType.AMETHYST)
            .lightLevel(state -> light).pushReaction(PushReaction.BLOCK).noLootTable());
    }

    static Block rune(String name) {
        return switch (name) {
            case "sun" -> SUN.get();
            case "moon" -> MOON.get();
            case "aurora" -> AURORA.get();
            default -> throw new IllegalArgumentException(name);
        };
    }

    public static void register(IEventBus bus) {
        FEATURES.register("echo_station", EchoStationFeature::new);
        FEATURES.register(bus);
        BLOCKS.register(bus);
        NeoForge.EVENT_BUS.addListener(EchoStations::interact);
        NeoForge.EVENT_BUS.addListener(EchoStations::copy);
    }

    private static void copy(PlayerEvent.Clone event) {
        event.getOriginal().getPersistentData().getCompound(DATA).ifPresent(tag ->
            event.getEntity().getPersistentData().put(DATA, tag.copy()));
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("echo.agartha." + key, args);
    }

    private static Component name(String rune) {
        return Component.translatable("block.agartha.echo_" + rune);
    }

    private static void cue(ServerPlayer player, BlockPos pos, int step) {
        var world = player.level();
        world.sendParticles(player, step == 0 ? ParticleTypes.SMOKE :
                step == COMPLETE ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON,
            false, false, pos.getX()+.5, pos.getY()+1.13, pos.getZ()+.5,
            step == COMPLETE ? 22 : 8, .26, .12, .26, .025);
        // Vanilla 26.1.2 sound packet, addressed only to this reader.
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
            step == 0 ? SoundEvents.NOTE_BLOCK_BASS :
                net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.AMETHYST_BLOCK_CHIME),
            SoundSource.BLOCKS, pos.getX()+.5, pos.getY()+1.13, pos.getZ()+.5, .75F, .6F + step * .27F,
            player.getRandom().nextLong()));
    }

    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getEntity().isShiftKeyDown()
            || !event.getLevel().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) return;
        var pos = event.getPos();
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
        if (!EchoSites.inRegion(cx, cz)) return;
        var chunk = event.getLevel() instanceof ServerLevel server
            ? server.getChunkSource().getChunkNow(cx, cz)
            : event.getLevel().getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
        if (chunk == null) return;
        Block block = chunk.getBlockState(pos).getBlock();
        boolean reading = block == READER.get();
        if (!reading && block != SUN.get() && block != MOON.get() && block != AURORA.get()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
            || pos.distToCenterSqr(player.getEyePosition()) > 25) return;

        var world = player.level();
        long seed = world.getSeed();
        // Never re-run placement exclusions on an old station. Future changes
        // to settlement or scenic reservations must not lock a generated site.
        var site = EchoSites.site(seed, cx, cz);
        BlockPos reader = pos;
        for (int i = 0; i < 3; i++) {
            if (rune(site.rune(i)) == block) reader = pos.subtract(site.key(BlockPos.ZERO, i));
        }
        // Validate the entire instrument, including its rotated key positions,
        // before any player data is mutated. All reads stay in the clicked chunk.
        if (!EchoStationFeature.validCenter(reader, cx, cz) || !chunk.getBlockState(reader).is(READER.get())) return;
        for (int i = 0; i < 3; i++) {
            if (!chunk.getBlockState(site.key(reader, i)).is(rune(site.rune(i)))) return;
        }

        String key = cx + "," + cz;
        var root = player.getPersistentData();
        var data = root.getCompound(DATA).orElseGet(CompoundTag::new);
        int stage = data.getIntOr(key, 0);
        if (stage < 0 || stage > COMPLETE) return;
        if (stage == COMPLETE) {
            if (!reading) return;
            int leaf = data.getIntOr(key + "/leaf", site.inscription());
            player.sendSystemMessage(text("leaf." + leaf).copy().withStyle(ChatFormatting.AQUA));
            return;
        }
        if (reading) {
            if (stage == 0) {
                stage = 1;
                data.putInt(key, stage);
                root.put(DATA, data);
            }
            player.sendSystemMessage(text("strip", name(site.tile(0)), name(site.tile(1)), name(site.tile(2)))
                .copy().withStyle(ChatFormatting.GOLD));
            player.sendSystemMessage(text("rule." + site.style(), stage - 1));
            // Show which three tiles the hint describes, even if a neighbour
            // has removed the decorative floor. These marks belong to this player.
            for (int i = -1; i <= 1; i++) {
                var mark = site.at(reader, i, 0, -1);
                world.sendParticles(player, ParticleTypes.END_ROD, false, false,
                    mark.getX() + .5, mark.getY() + .08, mark.getZ() + .5, 3, .12, .02, .12, .003);
            }
            cue(player, reader, stage);
            return;
        }
        if (stage == 0) {
            player.sendSystemMessage(text("begin"), true);
            cue(player, reader, 1);
            return;
        }
        if (block != rune(site.note(stage - 1))) {
            data.putInt(key, 1);
            player.sendSystemMessage(text("miss"), true);
            cue(player, pos, 0);
            return;
        }
        if (stage < 3) {
            data.putInt(key, stage + 1);
            player.sendSystemMessage(text("step", name(site.note(stage - 1)), stage), true);
            cue(player, pos, stage + 1);
            return;
        }
        finish(player, pos, site, data, key);
    }

    // The award and its receipt live in the same player save. No world drops
    // or delayed payouts. If the coin does not fit, retry just the last note.
    private static void finish(ServerPlayer player, BlockPos pos, EchoSites.Site site, CompoundTag data, String key) {
        var coin = new ItemStack(AgarthaItems.AGARTHAN_COIN.get());
        // Creative inventory insertion can report success by discarding overflow.
        // Require an actual destination even when the actor has instant build.
        boolean room = false;
        for (int i = 0; i < 36; i++) {
            var stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || (ItemStack.isSameItemSameComponents(stack, coin)
                    && stack.getCount() < stack.getMaxStackSize())) {
                room = true;
                break;
            }
        }
        if (!room || !player.getInventory().add(coin)) {
            player.sendSystemMessage(text("room"), true);
            return;
        }
        int mask = data.getIntOr("leaves", 0);
        int leaf = site.inscription();
        for (int i = 0; i < LEAVES && (mask & (1 << leaf)) != 0; i++) leaf = (leaf + 1) % LEAVES;
        mask |= 1 << leaf;
        data.putInt(key, COMPLETE);
        data.putInt(key + "/leaf", leaf);
        data.putInt("leaves", mask);
        player.sendSystemMessage(text("award", Integer.bitCount(mask)).copy().withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(text("leaf." + leaf).copy().withStyle(ChatFormatting.AQUA));
        cue(player, pos, COMPLETE);
    }

    /** Field notes are available even after leaving the dimension. */
    public static int notes(ServerPlayer player) {
        var data = player.getPersistentData().getCompound(DATA).orElseGet(CompoundTag::new);
        int mask = data.getIntOr("leaves", 0);
        player.sendSystemMessage(text("guide", Integer.bitCount(mask)).copy().withStyle(ChatFormatting.GOLD));
        if (player.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) {
            var next = EchoStationFeature.nearby(player, data);
            if (next != null) {
                player.sendSystemMessage(text("bearing", next.getX(), next.getZ()).copy().withStyle(ChatFormatting.AQUA));
            }
        }
        for (int i = 0; i < LEAVES; i++) {
            if ((mask & (1 << i)) != 0) player.sendSystemMessage(text("leaf." + i));
        }
        return 1;
    }
}
