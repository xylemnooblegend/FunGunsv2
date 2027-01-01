package com.funguns;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class ExoBoltRenderer extends EntityRenderer<ExoBolt> {
    public ExoBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ExoBolt entity, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        Matrix4f m = pose.last().pose();
        VertexConsumer c = buffers.getBuffer(RenderType.lightning());
        float pulse = 1.0F + 0.15F * (float) Math.sin((entity.tickCount + partialTick) * 1.8F);
        Glow.disc(c, m, 0, 0.2F, 0.9F * pulse, 0x40FF60, 0.35F);
        Glow.disc(c, m, 0, 0.2F, 0.4F * pulse, 0x90FFA0, 0.8F);
        Glow.disc(c, m, 0, 0.2F, 0.2F, 0xFFFFFF, 1.0F);
        Glow.ring(c, m, 0, 0.2F, 0.45F * pulse, 0.04F, 0xC8FFD0, 0.6F);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(ExoBolt entity) {
        return new ResourceLocation("funguns", "textures/item/exo_orb.png");
    }
}
