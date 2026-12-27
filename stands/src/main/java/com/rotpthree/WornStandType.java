package com.rotpthree;

import com.github.standobyte.jojo.power.impl.stand.IStandManifestation;
import com.github.standobyte.jojo.power.impl.stand.IStandPower;
import com.github.standobyte.jojo.power.impl.stand.stats.StandStats;
import com.github.standobyte.jojo.power.impl.stand.type.NoManifestationStandType;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ServerPlayerEntity;

/** A Stand worn on the user's body: no separate Stand entity. */
public class WornStandType extends NoManifestationStandType<StandStats> {

    public WornStandType(Builder<StandStats> builder) {
        super(builder);
    }

    @Override
    public boolean summon(LivingEntity user, IStandPower power, boolean silent) {
        if (!power.canUsePower()) return false;
        power.setStandManifestation(new Worn());
        return true;
    }

    @Override
    public void unsummon(LivingEntity user, IStandPower power) {
        power.setStandManifestation(null);
    }

    @Override
    public void forceUnsummon(LivingEntity user, IStandPower power) {
        power.setStandManifestation(null);
    }

    public static class Worn implements IStandManifestation {
        @Override public void setUserAndPower(LivingEntity user, IStandPower power) {}
        @Override public void syncWithTrackingOrUser(ServerPlayerEntity player) {}
    }
}
