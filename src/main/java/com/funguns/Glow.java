package com.funguns;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

// soft glowing shapes drawn flat, facing the viewer
final class Glow {
    private static void v(VertexConsumer c, Matrix4f m, float x, float y, int rgb, float a) {
        c.vertex(m, x, y, 0).color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255,
                (int) (255 * Math.max(0, Math.min(1, a)))).endVertex();
    }

    private static void quad(VertexConsumer c, Matrix4f m, float[] p, int rgb, float inner, float outer) {
        v(c, m, p[0], p[1], rgb, inner);
        v(c, m, p[2], p[3], rgb, outer);
        v(c, m, p[4], p[5], rgb, outer);
        v(c, m, p[6], p[7], rgb, inner);
        v(c, m, p[6], p[7], rgb, inner);
        v(c, m, p[4], p[5], rgb, outer);
        v(c, m, p[2], p[3], rgb, outer);
        v(c, m, p[0], p[1], rgb, inner);
    }

    // band from radius r0 (alpha a0) to radius r1 (alpha a1)
    static void band(VertexConsumer c, Matrix4f m, float x, float y, float r0, float r1, int rgb, float a0, float a1) {
        for (int i = 0; i < 24; i++) {
            float s = i * 0.2618F, e = s + 0.2618F;
            float sx = (float) Math.cos(s), sy = (float) Math.sin(s), ex = (float) Math.cos(e), ey = (float) Math.sin(e);
            quad(c, m, new float[] {x + sx * r0, y + sy * r0, x + sx * r1, y + sy * r1,
                    x + ex * r1, y + ey * r1, x + ex * r0, y + ey * r0}, rgb, a0, a1);
        }
    }

    static void disc(VertexConsumer c, Matrix4f m, float x, float y, float r, int rgb, float a) {
        band(c, m, x, y, 0, r, rgb, a, 0);
    }

    static void ring(VertexConsumer c, Matrix4f m, float x, float y, float r, float width, int rgb, float a) {
        band(c, m, x, y, r - width, r, rgb, 0, a);
        band(c, m, x, y, r, r + width, rgb, a, 0);
    }

    static void line(VertexConsumer c, Matrix4f m, float x0, float y0, float x1, float y1, float width, int rgb, float a) {
        float dx = x1 - x0, dy = y1 - y0, len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len == 0) return;
        float nx = -dy / len * width, ny = dx / len * width;
        quad(c, m, new float[] {x0, y0, x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1, y1}, rgb, a, 0);
        quad(c, m, new float[] {x0, y0, x0 - nx, y0 - ny, x1 - nx, y1 - ny, x1, y1}, rgb, a, 0);
    }
}
