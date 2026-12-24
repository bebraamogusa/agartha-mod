package com.agartha.worldgen;

import com.agartha.registry.DecorBlocks;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.teleport.AgarthaTeleport;
import com.agartha.transition.AgarthaTransition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class Garden {
    private static final BlockPos CONSOLE = new BlockPos(4, 89, 106);
    private static final BlockPos RECEIVER = new BlockPos(13, 89, 104);
    private static final BlockPos EXIT = new BlockPos(2, 89, 108);
    private static final BlockPos LANDING = new BlockPos(4, 92, 152);
    private static final BlockPos DOOR = new BlockPos(9, 89, 101);
    private static final Block RING = Blocks.WAXED_COPPER_BULB;
    // V1 marker beneath each ring. The three persistent LIT bits are the shared state.
    private static final Block FRAME = Blocks.WAXED_CHISELED_COPPER;

    private Garden() {}

    // Each contact stands on the north or south rail. The first unpowered contact ends the beam.
    public static int firstBreak(int mask) {
        return Math.min(3, Integer.numberOfTrailingZeros((mask ^ 5) & 7));
    }

    private static BlockPos ring(int i) {
        return CONSOLE.offset(3 * i, 0, 0);
    }

    private static BlockState bulb(boolean lit) {
        return RING.defaultBlockState().setValue(BlockStateProperties.LIT, lit);
    }

    private static void build(WorldGenLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), 2);
    }

    private static void plate(WorldGenLevel level, BlockPos pos) {
        var sign = Blocks.DARK_OAK_WALL_SIGN.defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        level.setBlock(pos, sign, 2);
    }

    private static void label(ServerLevel level, BlockPos pos, String line, String second) {
        if (level.getBlockEntity(pos) instanceof SignBlockEntity entity && !entity.isWaxed()
            && entity.getFrontText().getMessage(1,false).getString().isBlank()) {
            entity.updateText(t -> t.setMessage(1, Component.literal(line))
                .setMessage(2, Component.literal(second)).setHasGlowingText(true), true);
            entity.setWaxed(true);
        }
    }

    public static void load(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) return;
        var chunk = event.getChunk().getPos();
        if (chunk.x() != 0 || (chunk.z() != 6 && chunk.z() != 9)) return;
        var server = level.getServer();
        server.schedule(new net.minecraft.server.TickTask(server.getTickCount()+1, () -> {
            if (level.getChunkSource().getChunkNow(chunk.x(),chunk.z()) == null) return;
            if (chunk.z() == 9) {
                if (level.getBlockState(LANDING).is(Blocks.LODESTONE)) label(level, LANDING.south(), "⌂", "RETURN");
                return;
            }
            if (!level.getBlockState(CONSOLE.below()).is(FRAME)) return;
            int mask = 0;
            for (int i=0; i<3; i++) {
                var state = level.getBlockState(ring(i));
                if (!state.is(RING)) return;
                if (state.getValue(BlockStateProperties.LIT)) mask |= 1 << i;
                label(level,new BlockPos(6+i*3,91,102), "◇ " + (i+1), (2027+i) + " / 03");
            }
            label(level, EXIT.south(), "⌂", "RETURN");
            label(level, new BlockPos(12,90,97), "◇", "——");
            refresh(level,mask);
        }));
    }
    static void generate(WorldGenLevel level, BoundingBox clip) { generate(level,clip,false); }

    static void generate(WorldGenLevel level, BoundingBox clip, boolean cultural) {
        if (clip.isInside(LANDING)) {
            build(level, LANDING, Blocks.LODESTONE);
            build(level, LANDING.below(), FRAME);
            build(level, LANDING.north(), Blocks.OCHRE_FROGLIGHT);
            plate(level, LANDING.south());
        }
        if (!clip.isInside(CONSOLE)) return;
        // The entire installation, including its durable state, lives in chunk (0,6).
        for (int x = 5; x <= 13; x++) {
            for (int z = 96; z <= 101; z++) {
                if (x != 5 && x != 13 && z != 96 && z != 101) continue;
                for (int h = 89; h <= 91; h++) {
                    if (x == 5 && z == 101) continue; // existing lit corner column
                    build(level, new BlockPos(x,h,z), h == 90 ? (cultural?AgarthaBlocks.POLAR_GLASS.get():Blocks.LIGHT_BLUE_STAINED_GLASS) :
                        (cultural?DecorBlocks.DEEP_BRICKS.full().get():Blocks.DEEPSLATE_TILES));
                }
            }
        }
        for (int h = 0; h < 2; h++) {
            level.setBlock(DOOR.above(h), Blocks.IRON_DOOR.defaultBlockState()
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, h == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER), 2);
        }
        for (int x : new int[]{7,11}) {
            build(level, new BlockPos(x,89,98), Blocks.CAULDRON);
            for (int z : new int[]{97,99}) build(level, new BlockPos(x,89,z), Blocks.POTTED_DEAD_BUSH);
        }
        level.setBlock(new BlockPos(9,89,97), Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON,3),2);
        build(level, new BlockPos(8,89,97), Blocks.POTTED_OAK_SAPLING);
        build(level, new BlockPos(10,89,97), cultural?DecorBlocks.SOLAR_LIGHT.get():Blocks.OCHRE_FROGLIGHT);
        build(level, new BlockPos(10,89,99), Blocks.LIGHT_GRAY_CARPET);
        build(level, new BlockPos(9,89,100), Blocks.GRAY_CARPET);
        build(level, new BlockPos(12,89,97), Blocks.BROWN_CARPET);
        plate(level, new BlockPos(12,90,97));
        build(level, EXIT, Blocks.LODESTONE);
        plate(level, EXIT.south());
        build(level, RECEIVER, Blocks.AMETHYST_BLOCK);
        build(level, RECEIVER.below(), Blocks.POLISHED_BLACKSTONE);
        build(level, new BlockPos(3,88,104), Blocks.OCHRE_FROGLIGHT);
        for (int i = 0; i < 3; i++) {
            int x = ring(i).getX();
            build(level, ring(i).below(), FRAME);
            level.setBlock(ring(i), bulb(false), 2);
            plate(level, new BlockPos(6+i*3,91,102));
            for (int dir : new int[]{-1,1}) {
                int z = 104 + dir;
                build(level, new BlockPos(x,88,z), Blocks.POLISHED_BLACKSTONE);
                build(level, new BlockPos(x+1,88,z), Blocks.POLISHED_BLACKSTONE);
                boolean through = dir == (i == 1 ? 1 : -1);
                build(level, new BlockPos(x+2,88,z), through ? FRAME : Blocks.DEEPSLATE_TILES);
                if (!through) build(level, new BlockPos(x+2,89,z), Blocks.POLISHED_BLACKSTONE_WALL);
            }
            build(level, new BlockPos(x,88,104), FRAME);
            build(level, new BlockPos(x+2,88,104), FRAME);
        }
        // Default state has a visible break at the first capped branch.
        build(level, new BlockPos(4,88,105), Blocks.OCHRE_FROGLIGHT);
        build(level, new BlockPos(5,88,105), Blocks.OCHRE_FROGLIGHT);
    }

    private static void replace(ServerLevel level, BlockPos pos, Block a, Block b, boolean on) {
        var old = level.getBlockState(pos);
        if (!old.is(on ? a : b)) return;
        var state = (on ? b : a).defaultBlockState();
        if (state.is(Blocks.WATER_CAULDRON)) state = state.setValue(BlockStateProperties.LEVEL_CAULDRON,3);
        level.setBlock(pos,state,2);
    }

    private static void refresh(ServerLevel level, int mask) {
        int stop = firstBreak(mask);
        for (int i = 0; i < 3; i++) {
            int x = ring(i).getX();
            int selected = (mask & 1 << i) == 0 ? 105 : 103;
            for (int z : new int[]{103,105}) {
                for (int dx = 0; dx < 2; dx++) {
                    replace(level, new BlockPos(x+dx,88,z), Blocks.POLISHED_BLACKSTONE, Blocks.OCHRE_FROGLIGHT,
                        i <= stop && z == selected);
                }
            }
            replace(level, new BlockPos(x+2,88,104), FRAME, Blocks.SEA_LANTERN, i < stop);
        }
        boolean solved = stop == 3;
        replace(level, RECEIVER.below(), Blocks.POLISHED_BLACKSTONE, Blocks.SEA_LANTERN, solved);
        for (int h = 0; h < 2; h++) {
            var pos = DOOR.above(h);
            var state = level.getBlockState(pos);
            if (state.is(Blocks.IRON_DOOR)) level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, solved), 2);
        }
        for (int x : new int[]{7,11}) {
            replace(level, new BlockPos(x,89,98), Blocks.CAULDRON, Blocks.WATER_CAULDRON, solved);
            for (int z : new int[]{97,99}) replace(level, new BlockPos(x,89,z),
                Blocks.POTTED_DEAD_BUSH, Blocks.POTTED_OAK_SAPLING, solved);
        }
    }

    public static boolean isExit(net.minecraft.world.level.Level level, BlockPos pos) {
        if (pos.equals(EXIT.south()) || pos.equals(LANDING.south())) pos = pos.north();
        return (pos.equals(EXIT) || pos.equals(LANDING)) && level.getBlockState(pos).is(Blocks.LODESTONE);
    }

    public static boolean isRing(BlockPos pos) {
        return ring(0).equals(pos) || ring(1).equals(pos) || ring(2).equals(pos);
    }

    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getLevel().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) return;
        BlockPos pos = event.getPos();
        boolean exit = isExit(event.getLevel(), pos);
        int index = -1;
        for (int i = 0; i < 3; i++) if (ring(i).equals(pos)) index = i;
        if (!exit && index < 0 && !pos.equals(RECEIVER)) return;
        if (!exit && (!event.getLevel().getBlockState(pos).is(index < 0 ? Blocks.AMETHYST_BLOCK : RING)
            || !event.getLevel().getBlockState(CONSOLE.below()).is(FRAME))) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
            || player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) > 36) return;
        if (exit) {
            AgarthaTransition.travel(player, true);
            return;
        }
        ServerLevel level = player.level();
        int mask = 0;
        for (int i = 0; i < 3; i++) {
            var state = level.getBlockState(ring(i));
            if (!state.is(RING)) return;
            if (state.getValue(BlockStateProperties.LIT)) mask |= 1 << i;
        }
        if (index >= 0) {
            mask ^= 1 << index;
            level.setBlock(pos, bulb((mask & 1 << index) != 0), 2);
        }
        refresh(level, mask);
        int stop = firstBreak(mask);
        BlockPos focus = stop == 3 ? DOOR : ring(stop).offset(2,0,(mask & 1 << stop) == 0 ? -1 : -3);
        level.sendParticles(ParticleTypes.END_ROD, focus.getX()+0.5, 90, focus.getZ()+0.5, 8, .12,.25,.12,.02);
        level.playSound(null, pos, stop == 3 ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.COPPER_BULB_TURN_ON,
            SoundSource.BLOCKS, 0.6F, 0.8F + stop * 0.16F);
    }
}



