package com.agartha;

import com.agartha.command.AgarthaCommand;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.AgarthaItems;
import com.agartha.registry.AgarthaSounds;
import com.agartha.transition.AgarthaTransition;
import com.agartha.transition.TransitionPayload;
import com.agartha.worldgen.AgarthaWorldgen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Agartha.MODID)
public class Agartha {
    public static final String MODID = "agartha";

    public Agartha(IEventBus modEventBus) {
        AgarthaBlocks.BLOCKS.register(modEventBus);
        AgarthaItems.ITEMS.register(modEventBus);
        com.agartha.registry.AgarthaCreativeTab.register(modEventBus);
        AgarthaSounds.SOUNDS.register(modEventBus);
        com.agartha.particle.AgarthaParticles.register(modEventBus);
        com.agartha.particle.BossParticles.register(modEventBus);
        modEventBus.addListener(TransitionPayload::register);
        AgarthaWorldgen.register(modEventBus);
        com.agartha.registry.FrontierBlocks.register(modEventBus);
        com.agartha.registry.DecorBlocks.register(modEventBus);
        com.agartha.energy.AgarthaMachines.register(modEventBus);
        com.agartha.gear.AgarthaGear.register(modEventBus);
        com.agartha.lower.LowerAgartha.register(modEventBus);
        com.agartha.sun.SunRegistries.register(modEventBus);
        com.agartha.sun.SunRuntime.register();
        com.agartha.worldgen.FrontierFeatures.register(modEventBus);
        com.agartha.exploration.EchoStations.register(modEventBus);
        com.agartha.worldgen.Resident.TYPES.register(modEventBus);
        modEventBus.addListener(com.agartha.worldgen.Resident::attributes);
        com.agartha.ecosystem.AgarthaFauna.register(modEventBus);
        com.agartha.ecosystem.FrontierWildlife.register();
        NeoForge.EVENT_BUS.addListener(com.agartha.worldgen.LivingCity::tick);
        modEventBus.addListener(AgarthaItems::addToCreativeTab);
        NeoForge.EVENT_BUS.addListener(AgarthaCommand::register);
        NeoForge.EVENT_BUS.addListener(com.agartha.worldgen.Garden::interact);
        NeoForge.EVENT_BUS.addListener(com.agartha.worldgen.Garden::load);
        NeoForge.EVENT_BUS.addListener(com.agartha.worldgen.Archive::interact);
        NeoForge.EVENT_BUS.addListener(com.agartha.worldgen.ExpeditionJournal::interact);
        NeoForge.EVENT_BUS.addListener(com.agartha.worldgen.Hearth::touch);
        NeoForge.EVENT_BUS.addListener(com.agartha.worldgen.QuestState::tick);
        NeoForge.EVENT_BUS.addListener(com.agartha.worldgen.JourneyGuide::tick);
        NeoForge.EVENT_BUS.addListener(com.agartha.worldgen.QuestState::use);
        AgarthaTransition.TICKETS.register(modEventBus);
        AgarthaTransition.register(NeoForge.EVENT_BUS);
    }
}



