package com.agartha.worldgen;

import com.agartha.teleport.AgarthaTeleport;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Optional field observations. Vanilla advancement criteria are the entire per-player state.
 * Nothing changes shared chest loot, old quests, travel or saves. This path never requests chunks. */
public final class ExpeditionJournal {
    private static final Identifier RECORD=Identifier.fromNamespaceAndPath("agartha","expedition/field_notes");
    private static final List<FrontierRegion> REGIONS=List.of(FrontierRegion.SILVER_FOREST,
        FrontierRegion.CRYSTAL_CAVES,FrontierRegion.FROZEN_LAKE,FrontierRegion.SOLAR_FIELDS,
        FrontierRegion.FLOATING_ISLANDS);
    private ExpeditionJournal(){}
    private static String key(FrontierRegion r){return r.name().toLowerCase(Locale.ROOT);}
    private static Component line(String k,ChatFormatting color){
        return Component.translatable("expedition.agartha."+k).withStyle(color);
    }
    private static boolean eligible(ServerPlayer p){
        return p.isAlive()&&!p.isSpectator()&&!p.isCreative()&&!p.isShiftKeyDown();
    }
    public static void interact(PlayerInteractEvent.RightClickBlock event){
        if(event.isCanceled()||event.getHand()!=InteractionHand.MAIN_HAND||!(event.getEntity() instanceof ServerPlayer p))return;
        discover(p,event.getPos());
        // Do not cancel or alter the normal open-container action; no drops or menu interception.
    }
    /** Same server-side checks for event and integration test. False for repeat, foreign or inaccessible site. */
    public static boolean discover(ServerPlayer p,BlockPos pos){
        var level=p.level();
        if(!eligible(p)||!level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            ||p.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos))>36||!level.hasChunkAt(pos))return false;
        if(!level.getBlockState(pos).is(Blocks.CHEST))return false;
        FrontierRegion region=WildDiscoveries.discoverAt(level,pos);
        if(!REGIONS.contains(region))return false;
        var record=level.getServer().getAdvancements().get(RECORD);
        if(record==null||!p.getAdvancements().award(record,key(region)))return false;
        p.sendSystemMessage(line(key(region)+".note",ChatFormatting.AQUA));
        p.sendSystemMessage(line("new_note",ChatFormatting.GOLD));
        if(p.getAdvancements().getOrStartProgress(record).isDone())
            p.sendSystemMessage(line("conclusion",ChatFormatting.LIGHT_PURPLE));
        return true;
    }
    /** One line in the existing main journal; does not change its result or advancement logic. */
    public static void hint(ServerPlayer p){
        if(p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL))
            p.sendSystemMessage(line("command_hint",ChatFormatting.GRAY));
    }
    public static int read(ServerPlayer p){
        var record=p.level().getServer().getAdvancements().get(RECORD);
        if(record==null){p.sendSystemMessage(line("offline",ChatFormatting.RED));return 0;}
        var progress=p.getAdvancements().getOrStartProgress(record);
        p.sendSystemMessage(line("title",ChatFormatting.GOLD));
        p.sendSystemMessage(line("intro",ChatFormatting.GRAY));
        int found=0;
        for(var r:REGIONS){
            var criterion=progress.getCriterion(key(r));
            boolean known=criterion!=null&&criterion.isDone();
            if(known)found++;
            p.sendSystemMessage(line(key(r)+(known?".note":".hint"),known?ChatFormatting.AQUA:ChatFormatting.GRAY));
        }
        p.sendSystemMessage(Component.translatable("expedition.agartha.progress",found,REGIONS.size()).withStyle(ChatFormatting.GOLD));
        if(progress.isDone())p.sendSystemMessage(line("conclusion",ChatFormatting.LIGHT_PURPLE));
        p.sendSystemMessage(line("route",ChatFormatting.GRAY));
        return found;
    }
}
