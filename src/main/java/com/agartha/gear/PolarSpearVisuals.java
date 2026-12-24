package com.agartha.gear;

import com.agartha.Agartha;
import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** A transient synced visual discriminator; vanilla trident physics, item, damage and pickup are untouched. */
public final class PolarSpearVisuals {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Agartha.MODID);
    private static final Supplier<AttachmentType<Boolean>> POLAR = ATTACHMENTS.register("polar_spear_visual", () ->
        AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    private PolarSpearVisuals() {}
    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(PolarSpearVisuals::onJoin);
    }
    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof ThrownTrident trident)
            refresh(trident);
    }
    /** No persisted marker: it is reconstructed from the real vanilla pickup stack on *every* load/join. */
    public static void refresh(ThrownTrident trident) {
        if (!(trident.level() instanceof ServerLevel)) return;
        Boolean old = trident.getExistingDataOrNull(POLAR);
        if (trident.getPickupItemStackOrigin().is(AgarthaGear.POLAR_STAR_SPEAR.get())) {
            if (!Boolean.TRUE.equals(old)) trident.setData(POLAR, true);
        } else if (old != null) {
            trident.removeData(POLAR);
        }
    }
    /** Read without default-creating an attachment on normal tridents. */
    public static boolean isPolar(ThrownTrident trident) {
        return Boolean.TRUE.equals(trident.getExistingDataOrNull(POLAR));
    }
}
