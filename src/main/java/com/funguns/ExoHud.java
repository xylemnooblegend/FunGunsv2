package com.funguns;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

// first person muzzle flash and reload flare, drawn over the gun
@Mod.EventBusSubscriber(modid = "funguns", value = Dist.CLIENT)
public class ExoHud {
    @SubscribeEvent
    public static void draw(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !mc.options.getCameraType().isFirstPerson()) return;
        Item item = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
        if (item != FunGuns.EXOGUN.get()) return;

        float partial = event.getPartialTick();
        float cooldown = player.getCooldowns().getCooldownPercent(item, partial);
        boolean reloading = cooldown > 0;
        float shot = player.isUsingItem() ? (player.getTicksUsingItem() + partial) % 8.0F : 8.0F;
        if (!reloading && shot >= 4.0F) return;

        float w = event.getWindow().getGuiScaledWidth();
        float h = event.getWindow().getGuiScaledHeight();
        Matrix4f m = event.getGuiGraphics().pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder c = Tesselator.getInstance().getBuilder();
        c.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        if (reloading) {
            float p = 1.0F - cooldown;
            float power = Math.max(0.0F, (float) Math.sin((p - 0.15F) / 0.6F * Math.PI));
            if (p > 0.15F && p < 0.75F) {
                float x = w / 2 + h * 0.34F, y = h / 2 + h * 0.19F;
                Glow.disc(c, m, x, y, h * 0.22F * power, 0xFF4010, 0.8F * power);
                Glow.disc(c, m, x, y, h * 0.11F * power, 0xFFB030, 0.9F * power);
                // thin jagged arcs that jump every tick
                java.util.Random random = new java.util.Random(player.tickCount);
                for (int i = 0; i < 9; i++) {
                    double angle = random.nextDouble() * 6.283;
                    float radius = h * (0.07F + 0.08F * random.nextFloat());
                    float lx = x + (float) Math.cos(angle) * radius, ly = y + (float) Math.sin(angle) * radius;
                    for (int j = 0; j < 8; j++) {
                        angle += 0.2;
                        float r = radius + h * 0.04F * (random.nextFloat() - 0.5F);
                        float nx = x + (float) Math.cos(angle) * r, ny = y + (float) Math.sin(angle) * r;
                        Glow.line(c, m, lx, ly, nx, ny, h * 0.006F, 0xC8FFB8, power);
                        lx = nx;
                        ly = ny;
                    }
                }
            }
        } else {
            float fade = 1.0F - shot / 4.0F;
            float x = w / 2 + h * 0.15F, y = h / 2 + h * 0.08F;
            Glow.disc(c, m, w / 2, h / 2 + h * 0.1F, h * 0.75F, 0x40FF60, 0.14F * fade);
            Glow.disc(c, m, x, y, h * 0.14F * fade, 0x90FFA0, 0.9F * fade);
            Glow.disc(c, m, x, y, h * 0.06F * fade, 0xFFFFFF, fade);
            Glow.ring(c, m, x, y, h * (0.04F + 0.03F * shot), h * 0.008F, 0xD0FFF0, 0.7F * fade);
        }

        BufferUploader.drawWithShader(c.end());
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
    }
}
