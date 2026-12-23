package com.agartha.ecosystem;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The original habitat slot is durable. Summoned animals deliberately have no slot. */
abstract class FaunaMob extends PathfinderMob {
    private int habitatSlot = -1;

    protected FaunaMob(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public final int habitatSlot() { return habitatSlot; }
    final void assignHabitatSlot(int slot) { habitatSlot = slot; }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("agartha_habitat_slot", habitatSlot);
    }

    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        habitatSlot = in.getIntOr("agartha_habitat_slot", -1);
        setPersistenceRequired();
    }

    // Riding an Agarthan animal must not accidentally transfer it through a vanilla portal.
    @Override public boolean canUsePortal(boolean ignorePassenger) { return false; }
}

