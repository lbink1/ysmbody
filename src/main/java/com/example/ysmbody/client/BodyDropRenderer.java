package com.example.ysmbody.client;

import com.example.ysmbody.entity.BodyDropEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class BodyDropRenderer extends EntityRenderer<BodyDropEntity> {
    public BodyDropRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BodyDropEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        ItemStack stack = entity.getBodyStack();
        if (!stack.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.0, 0.75 + Math.sin((entity.tickCount + partialTick) * 0.08) * 0.1, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 2.0F));
            poseStack.scale(1.5F, 1.5F, 1.5F);
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    stack,
                    ItemDisplayContext.GROUND,
                    15728880,
                    OverlayTexture.NO_OVERLAY,
                    poseStack,
                    buffer,
                    entity.level(),
                    entity.getId()
            );
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(BodyDropEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
