package com.agartha.worldgen;

import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class Hearth {
    private Hearth() {}
    static boolean mark(ServerPlayer player,String stage,String key,boolean award) {
        var entry=player.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("agartha","hearth/"+stage));
        if (entry==null) return false;
        var book=player.getAdvancements();
        if (award) return book.award(entry,key);
        var criterion=book.getOrStartProgress(entry).getCriterion(key);
        return criterion!=null && criterion.isDone();
    }
    private static boolean lit(ServerPlayer p,String side) { return mark(p,"lamps",side,false); }
    private static boolean traded(ServerPlayer p) { return mark(p,"market","trade",false); }
    public static int journal(ServerPlayer p) {
        QuestState.send(p,true);
        JourneyGuide.send(p,true);
        // Text fallback for a hidden HUD and next-step bearings in the full journal.
        if (p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) {
            int bits=QuestState.progress(p);
            int next=QuestState.localStep(bits,p.blockPosition());
            if (next<11) {
                var target=QuestState.TARGETS[next];
                p.sendSystemMessage(Component.translatable("hearth.agartha.next", next+1,
                    Component.translatable("trail.agartha.step"+next), target.getX(), target.getZ()));
            }
        }
        var here=JourneyGuide.compute(p);
        if(here.goal()!=JourneyHint.Goal.NONE){
            var action=Component.translatable("journey.agartha.detail."+here.displayKey(p.blockPosition()));
            var target=here.target();
            if(target!=null&&here.displayKey().equals("defense"))p.sendSystemMessage(action.copy().append(Component.literal("  •  X "+target.getX()+", Z "+target.getZ())));
            else p.sendSystemMessage(target==null?action:Component.translatable("service.agartha.at",action,target.getX(),target.getY(),target.getZ()));
        }
        return 1;
    }
    static void trade(ServerPlayer p) {
        if (mark(p,"market","trade",true)) QuestState.send(p,false);
    }
    static void gift(ServerPlayer p) {
        if (!traded(p) || !lit(p,"east") || !lit(p,"west")) {
            p.sendSystemMessage(Component.translatable("hearth.agartha.gift_locked"),true);
        } else if (mark(p,"feast","gift",true)) {
            if (!p.isCreative()) {
                p.getMainHandItem().shrink(1);
                give(p,new ItemStack(Items.GLASS_BOTTLE));
            }
            give(p,new ItemStack(Items.GOLDEN_APPLE));
            p.level().sendParticles(ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+1,p.getZ(),30,1,.6,1,.1);
            p.sendSystemMessage(Component.translatable("hearth.agartha.done"),true);
        } else {
            p.sendSystemMessage(Component.translatable("hearth.agartha.done"),true);
        }
        QuestState.send(p,false);
    }
    private static void give(ServerPlayer p,ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack,false);
    }
    public static void touch(PlayerInteractEvent.RightClickBlock event) {
        var pos=event.getPos();
        var level=event.getLevel();
        if (event.getHand()!=InteractionHand.MAIN_HAND || pos.getY()!=89 || pos.getZ()!=48
            || (pos.getX()!=56 && pos.getX()!=-40) || !level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            || !level.getBlockState(pos).is(Blocks.SEA_LANTERN) || !level.getBlockState(pos.below()).is(Blocks.GOLD_BLOCK)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()
            || p.getEyePosition().distanceToSqr(pos.getCenter())>36) return;
        if (!traded(p)) {
            p.sendSystemMessage(Component.translatable("hearth.agartha.lamp_locked"),true);
        } else if (mark(p,"lamps",pos.getX()>0 ? "east" : "west",true)) {
            p.level().playSound(null,pos,SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.BLOCKS,.8F,pos.getX()>0 ? 1 : 1.5F);
            p.level().sendParticles(ParticleTypes.END_ROD,pos.getX()+.5,90,pos.getZ()+.5,36,.4,.7,.4,.06);
        }
        QuestState.send(p,false);
    }
}
