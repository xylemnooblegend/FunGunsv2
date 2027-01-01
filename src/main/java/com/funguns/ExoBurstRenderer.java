package com.funguns;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class ExoBurstRenderer extends EntityRenderer<ExoBurst> {
    public ExoBurstRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ExoBurst entity, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        Matrix4f m = pose.last().pose();
        VertexConsumer c = buffers.getBuffer(RenderType.lightning());
        float t = Math.min(1.0F, (entity.tickCount + partialTick) / ExoBurst.LIFE);
        float fade = 1.0F - t;
        float grow = 1.0F - fade * fade * fade;
        // soft light behind, then the 16 frame animation
        Glow.disc(c, m, 0, 0, 4.5F * grow + 1.0F, 0x50FF70, 0.3F * fade);
        int frame = Math.min(15, (int) (t * 16));
        float u = (frame % 4) / 4.0F, v = (frame / 4) / 4.0F;
        VertexConsumer sheet = buffers.getBuffer(RenderType.entityTranslucentEmissive(SHEET));
        float size = 3.0F;
        corner(sheet, pose, -size, -size, u, v + 0.25F);
        corner(sheet, pose, size, -size, u + 0.25F, v + 0.25F);
        corner(sheet, pose, size, size, u + 0.25F, v);
        corner(sheet, pose, -size, size, u, v);
        pose.popPose();
    }

    private static final ResourceLocation SHEET = new ResourceLocation("funguns", "textures/effect/exo_boom.png");

    private static void corner(VertexConsumer c, PoseStack pose, float x, float y, float u, float v) {
        c.vertex(pose.last().pose(), x, y, 0).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .uv2(15728880).normal(pose.last().normal(), 0, 1, 0).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(ExoBurst entity) {
        return new ResourceLocation("funguns", "textures/item/exo_orb.png");
    }
}
