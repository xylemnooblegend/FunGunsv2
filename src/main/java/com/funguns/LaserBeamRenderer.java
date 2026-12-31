package com.funguns;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class LaserBeamRenderer extends EntityRenderer<LaserBeam> {
    public LaserBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(LaserBeam beam, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(LaserBeam beam, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light) {
        Vector3f end = beam.end();
        if (end.lengthSquared() < 0.01F) return;
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        // bright core inside a wider blue glow
        tube(out, matrix, end, 0.018F, 0.75F, 0.95F, 1.0F, 1.0F);
        tube(out, matrix, end, 0.045F, 0.1F, 0.5F, 1.0F, 0.8F);
        tube(out, matrix, end, 0.085F, 0.0F, 0.25F, 1.0F, 0.35F);
    }

    private static void tube(VertexConsumer out, Matrix4f matrix, Vector3f end, float width,
            float r, float g, float b, float alpha) {
        Vector3f dir = new Vector3f(end).normalize();
        Vector3f up = Math.abs(dir.y) > 0.99F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f a = new Vector3f(dir).cross(up).normalize().mul(width);
        Vector3f c = new Vector3f(dir).cross(a).normalize().mul(width);
        Vector3f[] corners = {
                new Vector3f(a).add(c), new Vector3f(c).sub(a),
                new Vector3f(a).add(c).negate(), new Vector3f(a).sub(c)};
        for (int i = 0; i < 4; i++) {
            Vector3f p = corners[i];
            Vector3f q = corners[(i + 1) % 4];
            Vector3f[] quad = {p, q, new Vector3f(q).add(end), new Vector3f(p).add(end)};
            // both windings so the beam shows from every side
            for (int j = 0; j < 4; j++) vertex(out, matrix, quad[j], r, g, b, alpha);
            for (int j = 3; j >= 0; j--) vertex(out, matrix, quad[j], r, g, b, alpha);
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Vector3f v,
            float r, float g, float b, float alpha) {
        out.vertex(matrix, v.x, v.y, v.z).color(r, g, b, alpha).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(LaserBeam beam) {
        return new ResourceLocation("funguns", "textures/item/blaster.png");
    }
}
