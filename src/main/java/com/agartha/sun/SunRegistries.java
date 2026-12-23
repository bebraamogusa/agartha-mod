package com.agartha.sun;

import com.agartha.Agartha;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.world.item.BlockItem;

public final class SunRegistries {
    private SunRegistries(){}
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,Agartha.MODID);
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(Agartha.MODID);
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(Agartha.MODID);
    private static final DeferredRegister<TicketType> TICKETS=DeferredRegister.create(Registries.TICKET_TYPE,Agartha.MODID);
    static final Supplier<TicketType> PASSAGE_TICKET=TICKETS.register("sun_passage",()->new TicketType(0,TicketType.FLAG_LOADING|TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,Agartha.MODID);
    public static final Supplier<EntityType<SunBoss>> HELION=boss("helion",2.8F,5F,4.35F);
    public static final Supplier<EntityType<SunBoss>> SKALD=boss("skald",2.4F,2.8F,2F);
    public static final Supplier<EntityType<SunBoss>> NAMELESS=boss("nameless",1.15F,3.35F,2.9F);
    public static final Supplier<EntityType<SunEcho>> SUN_ECHO=TYPES.register("sun_echo",()->EntityType.Builder
        .<SunEcho>of(SunEcho::new,MobCategory.MONSTER).sized(.6F,1.8F).eyeHeight(1.62F)
        .noLootTable().clientTrackingRange(10).build(key("sun_echo")));
    public static final Supplier<Item> SUN_HEART=ITEMS.registerSimpleItem("sun_heart");
    public static final Supplier<Item> WINTER_FANG=ITEMS.registerSimpleItem("winter_fang");
    public static final Supplier<Item> ASTRAL_CORE=ITEMS.registerSimpleItem("astral_core");
    public static final Supplier<SunRelicItem> SUN_CROWN=ITEMS.registerItem("sun_crown",p->new SunRelicItem(p,SunRelicItem.Kind.CROWN),p->p.stacksTo(1));
    public static final Supplier<SunRelicItem> WINTER_OATH=ITEMS.registerItem("winter_oath",p->new SunRelicItem(p,SunRelicItem.Kind.OATH),p->p.stacksTo(1));
    public static final DeferredBlock<Block> SOLAR_CLOCK=BLOCKS.registerSimpleBlock("solar_clock",
        p->p.strength(3F,7F).lightLevel(s->7));
    public static final DeferredItem<BlockItem> SOLAR_CLOCK_ITEM=ITEMS.registerSimpleBlockItem("solar_clock",SOLAR_CLOCK);
    public static final Supplier<Feature<NoneFeatureConfiguration>> SOLAR_ARENA=FEATURES.register("solar_arena",SunArenaFeature::new);

    private static ResourceKey<EntityType<?>> key(String id){
        return ResourceKey.create(Registries.ENTITY_TYPE,Identifier.fromNamespaceAndPath(Agartha.MODID,id));
    }
    private static Supplier<EntityType<SunBoss>> boss(String id,float width,float height,float eye){
        return TYPES.register(id,()->EntityType.Builder.<SunBoss>of(SunBoss::new,MobCategory.MONSTER)
            .sized(width,height).eyeHeight(eye).noLootTable().clientTrackingRange(12).updateInterval(2).build(key(id)));
    }
    public static void register(IEventBus bus){
        TYPES.register(bus);ITEMS.register(bus);BLOCKS.register(bus);FEATURES.register(bus);TICKETS.register(bus);
        bus.addListener(SunRegistries::attributes);
        bus.addListener(SunRegistries::creative);
        bus.addListener(SunEventPayload::register);
    }
    private static void attributes(EntityAttributeCreationEvent e){
        e.put(HELION.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,180)
            .add(Attributes.ARMOR,7).add(Attributes.MOVEMENT_SPEED,.23).add(Attributes.FOLLOW_RANGE,32)
            .add(Attributes.KNOCKBACK_RESISTANCE,.85).add(Attributes.ATTACK_DAMAGE,10).build());
        e.put(SKALD.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,145)
            .add(Attributes.ARMOR,4).add(Attributes.MOVEMENT_SPEED,.28).add(Attributes.FOLLOW_RANGE,32)
            .add(Attributes.KNOCKBACK_RESISTANCE,.9).add(Attributes.ATTACK_DAMAGE,8).build());
        e.put(NAMELESS.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,220)
            .add(Attributes.ARMOR,6).add(Attributes.MOVEMENT_SPEED,.29).add(Attributes.FOLLOW_RANGE,32)
            .add(Attributes.KNOCKBACK_RESISTANCE,.65).add(Attributes.ATTACK_DAMAGE,10).build());
        e.put(SUN_ECHO.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,16)
            .add(Attributes.MOVEMENT_SPEED,.28).add(Attributes.ATTACK_DAMAGE,4).add(Attributes.FOLLOW_RANGE,24).build());
    }
    private static void creative(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey()==CreativeModeTabs.INGREDIENTS){
            e.accept(SUN_HEART.get());e.accept(WINTER_FANG.get());e.accept(ASTRAL_CORE.get());
        }
        if(e.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS)e.accept(SOLAR_CLOCK_ITEM.get());
        if(e.getTabKey()==CreativeModeTabs.COMBAT){e.accept(SUN_CROWN.get());e.accept(WINTER_OATH.get());}
    }
    static EntityType<SunBoss> type(SunBoss.Kind kind){
        return switch(kind){case HELION->HELION.get();case SKALD->SKALD.get();case NAMELESS->NAMELESS.get();};
    }
    static Item reward(SunBoss.Kind kind){
        return switch(kind){case HELION->SUN_HEART.get();case SKALD->WINTER_FANG.get();case NAMELESS->ASTRAL_CORE.get();};
    }
}
