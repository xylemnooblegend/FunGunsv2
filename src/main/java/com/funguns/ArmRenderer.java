package com.funguns;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

// draws both of the player's arms on the gun in first person
@Mod.EventBusSubscriber(modid = "funguns", value = Dist.CLIENT)
public class ArmRenderer {
    // third person: a single arm aimed where the player looks
    static final net.minecraft.client.model.HumanoidModel.ArmPose ONE_HAND =
            net.minecraft.client.model.HumanoidModel.ArmPose.create("FUNGUNS_ONE_HAND", false, (model, entity, arm) -> {
                net.minecraft.client.model.geom.ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                part.xRot = -1.5708F + model.head.xRot;
                part.yRot = model.head.yRot;
            });

    static void tiltExogun(PoseStack pose, float side, float progress) {
        float t = Math.max(0.0F, Math.min(1.0F, Math.min(progress, 1.0F - progress) / 0.18F));
        t = t * t * (3.0F - 2.0F * t);
        pose.translate(side * 0.45, -0.5, -0.85);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * 22.0F * t));
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * 18.0F * t));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(10.0F * t));
        pose.translate(side * -0.45, 0.5, 0.85);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isInvisible() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (player.getMainArm() != HumanoidArm.RIGHT) return;
        net.minecraft.world.item.Item item = event.getItemStack().getItem();
        boolean flame = false;
        if (item instanceof GunItem exo && exo.type() == GunType.EXOGUN) {
            float cooldown = player.getCooldowns().getCooldownPercent(item, event.getPartialTick());
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            if (cooldown > 0) {
                float progress = 1.0F - cooldown;
                // the free hand swings in from the lower left and drops away again
                float reach = (float) Math.sin(Math.min(1.0F, progress / 0.6F) * Math.PI);
                draw(event, player, false, new Vector3f(-0.25F + 0.2F * reach, -1.05F + 0.45F * reach, -0.9F),
                        new Vector3f(-0.7F, -1.5F, -0.1F));
                tiltExogun(pose, 1.0F, progress);
            }
            draw(event, player, true, new Vector3f(0.44F, -0.58F, -0.76F), new Vector3f(0.75F, -1.15F, 0.1F));
            pose.popPose();
            return;
        }
        if (item instanceof GunItem gun) {
            if (gun.type() == GunType.FREEZE) return;
            flame = gun.type() == GunType.FLAME;
        } else if (!(item instanceof StormforgeItem)) {
            return;
        }
        // hand position, then where the arm comes from (x right, y up, z towards you)
        Vector3f rightHand = flame ? new Vector3f(0.26F, -0.52F, -0.55F) : new Vector3f(0.43F, -0.62F, -0.55F);
        Vector3f leftHand = flame ? new Vector3f(0.14F, -0.44F, -1.00F) : new Vector3f(0.30F, -0.50F, -1.15F);
        if (item instanceof GunItem rifle && (rifle.type() == GunType.SCAR || rifle.type() == GunType.AK)) {
            float cooldown = player.getCooldowns().getCooldownPercent(item, event.getPartialTick());
            if (cooldown > 0) {
                reload(event, player, rifle.type() == GunType.AK, 1.0F - cooldown, rightHand, leftHand);
                return;
            }
        }
        draw(event, player, true, rightHand, new Vector3f(0.75F, -1.15F, 0.1F));
        draw(event, player, false, leftHand, new Vector3f(-0.55F, -1.05F, -0.2F));
    }

    // smooth 0 to 1 while p moves from a to b
    private static float ease(float p, float a, float b) {
        float x = Math.max(0.0F, Math.min(1.0F, (p - a) / (b - a)));
        return x * x * (3.0F - 2.0F * x);
    }

    // tips the rifle over to show the magazine well, with a jolt when the new magazine goes in
    static void tiltForReload(PoseStack pose, float side, float p) {
        float t = ease(p, 0.0F, 0.14F) * (1.0F - ease(p, 0.86F, 1.0F));
        float jolt = (float) Math.sin(Math.PI * Math.max(0.0F, Math.min(1.0F, (p - 0.76F) / 0.1F)));
        pose.translate(side * 0.45, -0.45 + 0.07 * t + 0.04 * jolt, -0.9);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * 32.0F * t));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * 10.0F * t));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(14.0F * t - 5.0F * jolt));
        pose.translate(side * -0.45, 0.45, 0.9);
    }

    // right hand keeps the gun; left hand pulls the magazine, throws it and fits a new one
    private static void reload(RenderHandEvent event, LocalPlayer player, boolean ak, float p,
            Vector3f rightHand, Vector3f front) {
        Vector3f mag = ak ? new Vector3f(0.435F, -0.628F, -0.940F) : new Vector3f(0.404F, -0.600F, -0.870F);
        Vector3f grab = new Vector3f(mag).add(-0.03F, -0.09F, 0.02F);
        Vector3f pulled = new Vector3f(grab).add(0.0F, -0.14F, 0.0F);
        Vector3f flick = new Vector3f(grab).add(-0.3F, -0.02F, 0.0F);
        Vector3f pouch = new Vector3f(grab).add(-0.35F, -0.75F, 0.0F);

        Vector3f offset = new Vector3f();
        float roll = 0.0F;
        float pitch = 0.0F;
        boolean showMagazine = false;
        if (p >= 0.12F && p < 0.46F) {
            // old magazine: slides out, then flies away spinning
            float q = Math.max(0.0F, (p - 0.24F) / 0.22F);
            offset.set(-1.2F * q, -0.14F * ease(p, 0.12F, 0.22F) + 0.5F * q - 1.2F * q * q, 0.15F * q);
            roll = 380.0F * q;
            pitch = -160.0F * q;
            showMagazine = true;
        } else if (p >= 0.54F && p < 0.78F) {
            // new magazine: comes up from below and is pushed home
            float r = ease(p, 0.54F, 0.69F);
            offset.set(-0.35F * (1.0F - r), -0.14F * (1.0F - ease(p, 0.70F, 0.78F)) - 0.62F * (1.0F - r), 0.0F);
            roll = 35.0F * (1.0F - r);
            showMagazine = true;
        }

        Vector3f left;
        if (p < 0.12F) {
            left = new Vector3f(front).lerp(grab, ease(p, 0.0F, 0.12F));
        } else if (p < 0.22F) {
            left = new Vector3f(grab).add(offset);
        } else if (p < 0.31F) {
            left = new Vector3f(pulled).lerp(flick, ease(p, 0.22F, 0.31F));
        } else if (p < 0.54F) {
            left = new Vector3f(flick).lerp(pouch, ease(p, 0.33F, 0.50F));
        } else if (p < 0.78F) {
            left = new Vector3f(grab).add(offset);
        } else if (p < 0.86F) {
            float tap = (float) Math.sin(Math.PI * (p - 0.78F) / 0.08F);
            left = new Vector3f(grab).add(0.0F, -0.09F * tap, 0.0F);
        } else {
            left = new Vector3f(grab).lerp(front, ease(p, 0.86F, 0.98F));
        }

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        tiltForReload(pose, 1.0F, p);
        draw(event, player, true, rightHand, new Vector3f(0.75F, -1.15F, 0.1F));
        draw(event, player, false, left, new Vector3f(-0.55F, -1.05F, -0.2F));
        if (showMagazine) {
            net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(
                    ak ? FunGuns.AK_MAG.get() : FunGuns.SCAR_MAG.get());
            pose.pushPose();
            pose.translate(mag.x + offset.x, mag.y + offset.y, mag.z + offset.z);
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(roll));
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));
            pose.translate(-mag.x, -mag.y, -mag.z);
            // same starting point as the held gun, so it lines up with the magazine well
            pose.translate(0.56, -0.52, -0.72);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack,
                    net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, event.getPackedLight(),
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, pose,
                    event.getMultiBufferSource(), player.level(), 0);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void draw(RenderHandEvent event, LocalPlayer player, boolean right, Vector3f hand, Vector3f from) {
        PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance()
                .getEntityRenderDispatcher().getRenderer(player);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        Vector3f direction = new Vector3f(hand).sub(from).normalize();
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), direction));
        // move the end of the arm model onto the hand position
        pose.translate(right ? 0.375 : -0.375, -0.75, 0.0);
        if (right) {
            renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        } else {
            renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        }
        pose.popPose();
    }
}
