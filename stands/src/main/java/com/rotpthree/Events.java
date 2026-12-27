package com.rotpthree;

import java.util.UUID;

import com.github.standobyte.jojo.power.impl.stand.IStandPower;
import com.github.standobyte.jojo.power.impl.stand.type.StandType;

import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.attributes.ModifiableAttributeInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.RedstoneParticleData;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Util;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.ID)
public class Events {
    private static final UUID SPEED_ID = UUID.fromString("7b1d2c64-6a0e-4f57-9a1b-2f6f6b0c9e11");

    /** 0 = none summoned, 1 = Don't Stop Me, 2 = Laminar Flow, 3 = Supersonic. */
    static int activeStand(PlayerEntity player) {
        return IStandPower.getStandPowerOptional(player).map(power -> {
            if (!power.isActive()) return 0;
            StandType<?> type = power.getType();
            return type == Stands.DONT_STOP_ME.get() ? 1
                    : type == Stands.LAMINAR_FLOW.get() ? 2
                    : type == Stands.SUPERSONIC.get() ? 3 : 0;
        }).orElse(0);
    }

    static void grantRequiem(ServerPlayerEntity player, String stand) {
        if (Abilities.requiem(player, stand)) return;
        CompoundNBT data = player.getPersistentData();
        CompoundNBT kept = data.getCompound(PlayerEntity.PERSISTED_NBT_TAG); // survives death
        kept.putBoolean("rotpthree_req_" + stand, true);
        data.put(PlayerEntity.PERSISTED_NBT_TAG, kept);
        player.sendMessage(new TranslationTextComponent("rotpthree.requiem." + stand), Util.NIL_UUID);
        Abilities.sound(player, net.minecraft.util.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1F);
    }

    static void firing(ServerPlayerEntity player) {
        player.getPersistentData().putInt("rotpthree_firing", 12);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) event.player;
        int stand = activeStand(player);
        CompoundNBT data = player.getPersistentData();
        IStandPower power = IStandPower.getStandPowerOptional(player).orElse(null);
        if (power == null) return;

        // Flight: drains resolve only while actually airborne. Requiem halves the drain.
        float drain = Abilities.requiem(player, "dont_stop_me") ? 0.5F : 1F;
        boolean flight = stand == 1 && Abilities.flag(player, "flight")
                && (player.abilities.instabuild || power.getResolve() > 0);
        if (flight && player.abilities.flying && !player.abilities.instabuild) {
            power.getResolveCounter().setResolveValue(Math.max(0, power.getResolve() - drain), 0);
        }
        if (flight && !player.abilities.mayfly) {
            player.abilities.mayfly = true;
            player.onUpdateAbilities();
            data.putBoolean("rotpthree_gaveFlight", true);
        }
        else if (!flight && data.getBoolean("rotpthree_gaveFlight")) {
            data.remove("rotpthree_gaveFlight");
            if (!player.isCreative() && !player.isSpectator()) {
                player.abilities.mayfly = false;
                player.abilities.flying = false;
                player.onUpdateAbilities();
            }
        }

        // Superspeed
        boolean speed = stand == 1 && Abilities.flag(player, "speed")
                && (player.abilities.instabuild || power.getResolve() > 0);
        ModifiableAttributeInstance attribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed && attribute.getModifier(SPEED_ID) == null) {
            attribute.addTransientModifier(new AttributeModifier(SPEED_ID, "Don't Stop Me speed", 1.5,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        else if (!speed && attribute.getModifier(SPEED_ID) != null) {
            attribute.removeModifier(SPEED_ID);
        }
        if (speed && player.isSprinting() && !player.abilities.instabuild) {
            power.getResolveCounter().setResolveValue(Math.max(0, power.getResolve() - drain), 0);
        }

        // Aura
        if (stand > 0 && player.tickCount % 3 == 0) {
            float[][] colors = { {0.2F, 0.5F, 1F}, {0.2F, 0.9F, 0.35F}, {1F, 0.85F, 0.1F} };
            float[] c = colors[stand - 1];
            player.getLevel().sendParticles(new RedstoneParticleData(c[0], c[1], c[2], 1F),
                    player.getX(), player.getY() + 1, player.getZ(), 6, 0.35, 0.6, 0.35, 0);
        }

        // Tell clients what to draw
        int firing = data.getInt("rotpthree_firing");
        if (firing > 0) data.putInt("rotpthree_firing", firing - 1);
        if (player.tickCount % 2 == 0) {
            Net.send(player, stand, firing > 0);
        }
    }

    // Don't Stop Me requiem: eat an apple
    @SubscribeEvent
    public static void eat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntityLiving() instanceof ServerPlayerEntity && event.getItem().getItem() == Items.APPLE) {
            ServerPlayerEntity player = (ServerPlayerEntity) event.getEntityLiving();
            IStandPower.getStandPowerOptional(player).ifPresent(power -> {
                if (power.hasPower() && power.getType() == Stands.DONT_STOP_ME.get()) {
                    grantRequiem(player, "dont_stop_me");
                }
            });
        }
    }

    // Don't Stop Me users take no fall damage while it is out
    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntityLiving() instanceof PlayerEntity && activeStand((PlayerEntity) event.getEntityLiving()) == 1) {
            event.setDamageMultiplier(0);
        }
    }

    // Laminar Flow requiem: take fall damage with the Stand out
    @SubscribeEvent
    public static void damaged(LivingDamageEvent event) {
        if (event.getSource() == DamageSource.FALL && event.getAmount() > 0
                && event.getEntityLiving() instanceof ServerPlayerEntity
                && activeStand((ServerPlayerEntity) event.getEntityLiving()) == 2) {
            grantRequiem((ServerPlayerEntity) event.getEntityLiving(), "laminar_flow");
        }
    }
}
