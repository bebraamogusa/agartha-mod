package com.agartha.registry;

import com.agartha.Agartha;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AgarthaSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Agartha.MODID);
    public static final DeferredHolder<SoundEvent, SoundEvent> RITUAL = SOUNDS.register("ritual", SoundEvent::createVariableRangeEvent);
    public static final DeferredHolder<SoundEvent, SoundEvent> ARRIVAL = SOUNDS.register("arrival", SoundEvent::createVariableRangeEvent);
    public static final DeferredHolder<SoundEvent, SoundEvent> DOWN_UNDER = SOUNDS.register("down_under", SoundEvent::createVariableRangeEvent);

    public static final DeferredHolder<SoundEvent, SoundEvent> WIND = SOUNDS.register("plateau_wind", SoundEvent::createVariableRangeEvent);
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCH = SOUNDS.register("arch_chime", SoundEvent::createVariableRangeEvent);
    public static final DeferredHolder<SoundEvent, SoundEvent> HUM = SOUNDS.register("garden_hum", SoundEvent::createVariableRangeEvent);

    private AgarthaSounds() {
    }
}

