package com.rotpthree.client;

import java.util.HashMap;
import java.util.Map;

import com.github.standobyte.jojo.power.impl.stand.IStandPower;
import com.rotpthree.Main;
import com.rotpthree.Net;
import com.rotpthree.WornStandType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.renderer.entity.PlayerRenderer;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public class Client {
    static final Map<Integer, Net.State> STATES = new HashMap<>();

    public static void receive(Net.State state) {
        STATES.put(state.entityId, state);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Entity entity = mc.level.getEntity(state.entityId);
        if (entity == mc.player) {
            IStandPower.getStandPowerOptional(mc.player).ifPresent(power -> {
                if (state.stand > 0 && power.getStandManifestation() == null) {
                    power.setStandManifestation(new WornStandType.Worn());
                }
                else if (state.stand == 0 && power.getStandManifestation() instanceof WornStandType.Worn) {
                    power.setStandManifestation(null);
                }
            });
        }
    }

    @Mod.EventBusSubscriber(modid = Main.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                for (PlayerRenderer renderer : Minecraft.getInstance().getEntityRenderDispatcher().getSkinMap().values()) {
                    renderer.addLayer(new WornLayer(renderer));
                }
            });
        }
    }

    @Mod.EventBusSubscriber(modid = Main.ID, value = Dist.CLIENT)
    public static class Pose {
        // Supersonic: raise the right arm forward while firing
        @SubscribeEvent
        public static void pose(RenderLivingEvent.Pre<?, ?> event) {
            if (event.getEntity() instanceof AbstractClientPlayerEntity && event.getRenderer().getModel() instanceof BipedModel) {
                Net.State state = STATES.get(event.getEntity().getId());
                if (state != null && state.firing) {
                    ((BipedModel<?>) event.getRenderer().getModel()).rightArmPose = BipedModel.ArmPose.BOW_AND_ARROW;
                }
            }
        }
    }
}
