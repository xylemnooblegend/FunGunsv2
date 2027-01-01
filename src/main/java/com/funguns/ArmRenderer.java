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
                float progress = 1.0F - cooldown;
                leftHand = reloadHand(leftHand, progress);
                PoseStack pose = event.getPoseStack();
                pose.pushPose();
                tiltForReload(pose, 1.0F, progress);
                draw(event, player, true, rightHand, new Vector3f(0.75F, -1.15F, 0.1F));
                draw(event, player, false, leftHand, new Vector3f(-0.55F, -1.05F, -0.2F));
                pose.popPose();
                return;
            }
        }
        draw(event, player, true, rightHand, new Vector3f(0.75F, -1.15F, 0.1F));
        draw(event, player, false, leftHand, new Vector3f(-0.55F, -1.05F, -0.2F));
    }

    // rolls the rifle so the magazine can be seen while it is swapped
    static void tiltForReload(PoseStack pose, float side, float progress) {
        float t = Math.max(0.0F, Math.min(1.0F, Math.min(progress, 1.0F - progress) / 0.15F));
        pose.translate(side * 0.45, -0.45, -0.9);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * 20.0F * t));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(8.0F * t));
        pose.translate(side * -0.45, 0.45, 0.9);
    }

    // left hand: reach for the magazine, pull it out, bring a new one, return
    private static Vector3f reloadHand(Vector3f front, float p) {
        Vector3f mag = new Vector3f(0.40F, -0.72F, -0.88F);
        if (p < 0.15F) return new Vector3f(front).lerp(mag, p / 0.15F);
        if (p < 0.37F) return mag.sub(0.0F, 0.5F * (p - 0.15F) / 0.22F, 0.0F);
        if (p < 0.60F) return mag.sub(0.0F, 0.5F, 0.0F);
        if (p < 0.80F) return mag.sub(0.0F, 0.5F * (0.80F - p) / 0.20F, 0.0F);
        return mag.lerp(front, (p - 0.80F) / 0.20F);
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
