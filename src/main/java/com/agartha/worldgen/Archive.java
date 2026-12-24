package com.agartha.worldgen;

import com.agartha.registry.DecorBlocks;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class Archive {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("agartha", "archive/signals");
    private record Node(String key, BlockPos screen) {}
    private static final Node[] NODES = {
        new Node("arrival", new BlockPos(-3, Causeway.deck(156)+2, 156)),
        new Node("gate", new BlockPos(5, Causeway.deck(135)+2, 135)),
        new Node("garden", new BlockPos(8, 90, 96)),
        new Node("rim", new BlockPos(-5, Causeway.deck(220)+2, 220))
    };

    private Archive() {}

    static void generate(WorldGenLevel level, BoundingBox clip) { generate(level,clip,false); }

    static void generate(WorldGenLevel level, BoundingBox clip, boolean cultural) {
        for (var node : NODES) {
            var p = node.screen();
            if (!clip.isInside(p)) continue;
            level.setBlock(p.below(), Blocks.WAXED_CUT_COPPER.defaultBlockState(), 2);
            level.setBlock(p, Blocks.SEA_LANTERN.defaultBlockState(), 2);
            level.setBlock(p.above(), Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState(), 2);
            if (node.key().equals("rim")) {
                // Aerial and instrument rack at the south lookout, all within the same chunk.
                for (int dx : new int[]{-1,1}) {
                    for (int h = -1; h <= 3; h++) {
                        var block = h == -1 ? (cultural?DecorBlocks.DEEP_BRICKS.full().get():Blocks.DEEPSLATE_TILES) :
                            h == 3 ? (cultural?DecorBlocks.SOLAR_LIGHT.get():Blocks.OCHRE_FROGLIGHT) :
                                (cultural?DecorBlocks.BRONZE_GRILLE.get():Blocks.COPPER_GRATE);
                        level.setBlock(p.offset(dx,h,0), block.defaultBlockState(), 2);
                    }
                }
                level.setBlock(p.above(2), (cultural?AgarthaBlocks.AURORITE.get():Blocks.AMETHYST_BLOCK).defaultBlockState(), 2);
                level.setBlock(p.above(3), Blocks.END_ROD.defaultBlockState(), 2);
            }
        }
    }

    private static Component line(String key, ChatFormatting color) {
        return Component.translatable("archive.agartha." + key).withStyle(color);
    }

    public static int read(ServerPlayer player) {
        var entry = player.level().getServer().getAdvancements().get(ID);
        if (entry == null) {
            player.sendSystemMessage(line("offline", ChatFormatting.RED));
            return 0;
        }
        var progress = player.getAdvancements().getOrStartProgress(entry);
        int count = 0;
        for (var node : NODES) {
            var bit = progress.getCriterion(node.key());
            boolean known = bit != null && bit.isDone();
            if (known) count++;
            player.sendSystemMessage(line(node.key() + (known ? "" : ".hint"),
                known ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        }
        player.sendSystemMessage(Component.translatable("archive.agartha.count", count, NODES.length)
            .withStyle(ChatFormatting.GOLD));
        if (progress.isDone()) player.sendSystemMessage(line("final", ChatFormatting.LIGHT_PURPLE));
        return count;
    }

    public static boolean isScreen(net.minecraft.world.level.Level level, BlockPos p) {
        return find(level, p) != null;
    }

    private static Node find(net.minecraft.world.level.Level level, BlockPos p) {
        for (var node : NODES) {
            if (node.screen().equals(p) && level.getBlockState(p).is(Blocks.SEA_LANTERN)
                    && level.getBlockState(p.below()).is(Blocks.WAXED_CUT_COPPER)
                    && level.getBlockState(p.above()).is(Blocks.WAXED_OXIDIZED_CUT_COPPER)) return node;
        }
        return null;
    }

    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        if (event.getHand() != InteractionHand.MAIN_HAND || !level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
                || event.getEntity().isShiftKeyDown()) return;
        var p = event.getPos();
        var node = find(level, p);
        if (node != null) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                    || player.getEyePosition().distanceToSqr(Vec3.atCenterOf(p)) > 36) return;
            var server = player.level();
            var entry = server.getServer().getAdvancements().get(ID);
            if (entry == null) {
                player.sendSystemMessage(line("offline", ChatFormatting.RED));
                return;
            }
            boolean fresh = player.getAdvancements().award(entry, node.key());
            player.sendSystemMessage(line(node.key(), ChatFormatting.AQUA),true);
            var progress = player.getAdvancements().getOrStartProgress(entry);
            QuestState.send(player,false);
            if (fresh) {
                server.sendParticles(ParticleTypes.END_ROD,p.getX()+.5,p.getY()+.5,p.getZ()+.5,12,.5,.3,.5,.02);
                server.playSound(null,p,SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.BLOCKS,
                    .55F,progress.isDone() ? 1.6F : .85F);
            }
            return;
        }
    }
}
