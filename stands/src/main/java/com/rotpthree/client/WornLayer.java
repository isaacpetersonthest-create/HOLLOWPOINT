package com.rotpthree.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import com.rotpthree.Main;
import com.rotpthree.Net;

import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.IEntityRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.entity.model.PlayerModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;

/** Placeholder gloves, boots and earring made of simple boxes. */
public class WornLayer extends LayerRenderer<AbstractClientPlayerEntity, PlayerModel<AbstractClientPlayerEntity>> {
    private final ModelRenderer rightGlove = box(-3.5F, 6, -2.5F, 5, 5, 5);
    private final ModelRenderer leftGlove = box(-1.5F, 6, -2.5F, 5, 5, 5);
    private final ModelRenderer boot = box(-2.5F, 7, -2.5F, 5, 6, 5);
    private final ModelRenderer earring = box(4.2F, -3, -0.5F, 1, 2, 1);

    public WornLayer(IEntityRenderer<AbstractClientPlayerEntity, PlayerModel<AbstractClientPlayerEntity>> renderer) {
        super(renderer);
    }

    private static ModelRenderer box(float x, float y, float z, float w, float h, float d) {
        ModelRenderer part = new ModelRenderer(64, 32, 0, 0);
        part.addBox(x, y, z, w, h, d);
        return part;
    }

    @Override
    public void render(MatrixStack matrix, IRenderTypeBuffer buffers, int light, AbstractClientPlayerEntity player,
            float limbSwing, float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
        Net.State state = Client.STATES.get(player.getId());
        if (state == null || state.stand == 0 || player.isInvisible()) return;
        String name = state.stand == 1 ? "gloves" : state.stand == 2 ? "boots" : "earring";
        IVertexBuilder buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(
                new ResourceLocation(Main.ID, "textures/worn/" + name + ".png")));
        PlayerModel<AbstractClientPlayerEntity> model = getParentModel();
        if (state.stand == 1) {
            draw(rightGlove, model.rightArm, matrix, buffer, light);
            draw(leftGlove, model.leftArm, matrix, buffer, light);
        }
        else if (state.stand == 2) {
            draw(boot, model.rightLeg, matrix, buffer, light);
            draw(boot, model.leftLeg, matrix, buffer, light);
        }
        else {
            draw(earring, model.head, matrix, buffer, light);
        }
    }

    private void draw(ModelRenderer part, ModelRenderer limb, MatrixStack matrix, IVertexBuilder buffer, int light) {
        matrix.pushPose();
        limb.translateAndRotate(matrix);
        part.render(matrix, buffer, light, OverlayTexture.NO_OVERLAY);
        matrix.popPose();
    }
}
