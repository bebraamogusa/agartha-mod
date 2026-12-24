package com.agartha.transition;

import com.agartha.Agartha;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record TransitionPayload(long id, Phase phase, Identifier destination) implements CustomPacketPayload {
    public static final Type<TransitionPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Agartha.MODID, "transition"));
    public static final StreamCodec<FriendlyByteBuf, TransitionPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> {
            buffer.writeLong(payload.id());
            buffer.writeEnum(payload.phase()); buffer.writeUtf(payload.destination().toString());
        },
        buffer -> new TransitionPayload(buffer.readLong(), buffer.readEnum(Phase.class), Identifier.parse(buffer.readUtf()))
    );

    @Override
    public Type<TransitionPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("2").optional();
        registrar.playToClient(TYPE, CODEC);
        registrar.playToClient(com.agartha.worldgen.QuestState.TYPE, com.agartha.worldgen.QuestState.CODEC);
        registrar.playToClient(com.agartha.worldgen.JourneyHint.TYPE, com.agartha.worldgen.JourneyHint.CODEC);
    }

    public enum Phase {
        BUILDUP,
        CROSSING,
        ARRIVAL,
        ABORTED
    }

}
