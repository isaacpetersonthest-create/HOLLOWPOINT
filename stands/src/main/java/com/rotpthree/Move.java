package com.rotpthree;

import com.github.standobyte.jojo.action.ActionTarget;
import com.github.standobyte.jojo.action.stand.StandAction;
import com.github.standobyte.jojo.power.impl.stand.IStandPower;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.World;

/** One ability. Runs on the server only, either once (click) or every tick (held). */
public class Move extends StandAction {
    public interface Effect {
        void run(ServerPlayerEntity user, IStandPower power, int ticks);
    }

    private final Effect onUse;
    private final Effect onHold;

    public Move(StandAction.Builder builder, Effect onUse, Effect onHold) {
        super(builder.autoSummonStand());
        this.onUse = onUse;
        this.onHold = onHold;
    }

    @Override
    protected void perform(World world, net.minecraft.entity.LivingEntity user, IStandPower power, ActionTarget target) {
        if (!world.isClientSide() && user instanceof ServerPlayerEntity && onUse != null) {
            onUse.run((ServerPlayerEntity) user, power, 0);
        }
    }

    @Override
    protected void holdTick(World world, net.minecraft.entity.LivingEntity user, IStandPower power,
            int ticksHeld, ActionTarget target, boolean requirementsFulfilled) {
        if (!world.isClientSide() && requirementsFulfilled && user instanceof ServerPlayerEntity && onHold != null) {
            onHold.run((ServerPlayerEntity) user, power, ticksHeld);
        }
    }
}
