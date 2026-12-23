package com.agartha.sun;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** S2C only. Not a client-controlled event switch. */
public record SunEventPayload(int state,int remaining,int next,int delay) implements CustomPacketPayload {
    public static final Type<SunEventPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath("agartha","sun_event"));
    public static final StreamCodec<FriendlyByteBuf,SunEventPayload> CODEC=CustomPacketPayload.codec(
        (p,b)->{b.writeVarInt(p.state());b.writeVarInt(p.remaining());b.writeVarInt(p.next());b.writeVarInt(p.delay());},
        b->new SunEventPayload(Math.clamp(b.readVarInt(),0,5),Math.clamp(b.readVarInt(),0,20000),
            Math.clamp(b.readVarInt(),0,5),Math.clamp(b.readVarInt(),0,20000)));
    @Override public Type<SunEventPayload> type(){return TYPE;}
    static void register(RegisterPayloadHandlersEvent e){e.registrar("1").optional().playToClient(TYPE,CODEC);}
}
