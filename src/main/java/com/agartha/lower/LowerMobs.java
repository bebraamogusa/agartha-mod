package com.agartha.lower;

import com.agartha.Agartha;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LowerMobs {
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,Agartha.MODID);
    private static BiPredicate<ServerLevel,BlockPos> storm=(l,p)->false;
    public static void stormPredicate(BiPredicate<ServerLevel,BlockPos> value){storm=java.util.Objects.requireNonNull(value);}
    static boolean storm(ServerLevel level,BlockPos p){return storm.test(level,p);}
    public static final Supplier<EntityType<CorruptedGuardian>> CORRUPTED_GUARDIAN=type("corrupted_guardian",CorruptedGuardian::new,.9F,2.6F);
    public static final Supplier<EntityType<IceWraith>> ICE_WRAITH=type("ice_wraith",IceWraith::new,.75F,2.05F);
    public static final Supplier<EntityType<LightEater>> LIGHT_EATER=type("light_eater",LightEater::new,.7F,2.25F);
    public static final Supplier<EntityType<CrystalSpider>> CRYSTAL_SPIDER=type("crystal_spider",CrystalSpider::new,1.4F,.8F);
    public static final Supplier<EntityType<ForgottenAutomaton>> FORGOTTEN_AUTOMATON=type("forgotten_automaton",ForgottenAutomaton::new,1.05F,2.6F);
    public static final Supplier<EntityType<AgarthaShadow>> AGARTHA_SHADOW=type("agartha_shadow",AgarthaShadow::new,.65F,1.95F);
    private static <T extends LowerMonster> Supplier<EntityType<T>> type(String id,EntityType.EntityFactory<T> factory,float w,float h){
        return TYPES.register(id,()->EntityType.Builder.of(factory,MobCategory.MONSTER).sized(w,h).clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,Identifier.fromNamespaceAndPath(Agartha.MODID,id))));
    }
    static void register(IEventBus bus){TYPES.register(bus);bus.addListener(LowerMobs::attributes);}
    private static void attrs(EntityAttributeCreationEvent e,EntityType<? extends LowerMonster> type,double hp,double damage,double speed,double armor,double knockback){
        e.put(type,Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,hp).add(Attributes.ATTACK_DAMAGE,damage)
            .add(Attributes.MOVEMENT_SPEED,speed).add(Attributes.ARMOR,armor).add(Attributes.FOLLOW_RANGE,20)
            .add(Attributes.KNOCKBACK_RESISTANCE,knockback).build());
    }
    private static void attributes(EntityAttributeCreationEvent e){
        attrs(e,CORRUPTED_GUARDIAN.get(),36,5,.23,5,.25);
        attrs(e,ICE_WRAITH.get(),20,4,.28,0,.0);
        attrs(e,LIGHT_EATER.get(),24,4,.27,1,.05);
        attrs(e,CRYSTAL_SPIDER.get(),22,3,.29,2,.05);
        attrs(e,FORGOTTEN_AUTOMATON.get(),42,6,.22,6,.35);
        attrs(e,AGARTHA_SHADOW.get(),26,4,.31,1,.05);
    }
}
