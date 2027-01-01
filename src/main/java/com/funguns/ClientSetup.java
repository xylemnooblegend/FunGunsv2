package com.funguns;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "funguns", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FunGuns.RED_BALL_ENTITY.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(FunGuns.EXO_BOLT.get(), ExoBoltRenderer::new);
        event.registerEntityRenderer(FunGuns.EXO_BURST.get(), ExoBurstRenderer::new);
        event.registerEntityRenderer(FunGuns.LASER_BEAM.get(), LaserBeamRenderer::new);
        event.registerEntityRenderer(FunGuns.LIGHTNING_BALL.get(),
                context -> new ThrownItemRenderer<>(context, 2.5F, true));
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            Item storm = FunGuns.STORMFORGE.get();
            ItemProperties.register(storm, new ResourceLocation("funguns", "charging"), (stack, level, entity, seed) ->
                    entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            ItemProperties.register(storm, new ResourceLocation("funguns", "charge"), (stack, level, entity, seed) ->
                    entity == null || entity.getUseItem() != stack ? 0.0F
                            : Math.min(1.0F, (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 40.0F));
            ItemProperties.register(storm, new ResourceLocation("funguns", "flicker"), (stack, level, entity, seed) ->
                    entity != null && (entity.tickCount / 2) % 2 == 0 ? 1.0F : 0.0F);
            for (Item rifle : new Item[] {FunGuns.SCAR.get(), FunGuns.AK.get(), FunGuns.EXOGUN.get()}) {
                int delay = ((GunItem) rifle).type().delay;
                ItemProperties.register(rifle, new ResourceLocation("funguns", "reload"), (stack, level, entity, seed) -> {
                    if (!(entity instanceof Player player) || !player.getCooldowns().isOnCooldown(rifle)) return 0.0F;
                    return 1.0F - player.getCooldowns().getCooldownPercent(rifle, 0.0F);
                });
                ItemProperties.register(rifle, new ResourceLocation("funguns", "flash"), (stack, level, entity, seed) ->
                        entity != null && entity.isUsingItem() && entity.getUseItem().is(rifle)
                                && entity.getTicksUsingItem() % delay == 0 ? 1.0F : 0.0F);
            }
            Item sling = FunGuns.SLINGSHOT.get();
            ItemProperties.register(sling, new ResourceLocation("funguns", "pulling"), (stack, level, entity, seed) ->
                    entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            ItemProperties.register(sling, new ResourceLocation("funguns", "pull"), (stack, level, entity, seed) ->
                    entity == null || entity.getUseItem() != stack ? 0.0F
                            : (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F);
            ItemProperties.register(sling, new ResourceLocation("funguns", "fired"), (stack, level, entity, seed) ->
                    entity instanceof Player player && player.getCooldowns().isOnCooldown(sling) ? 1.0F : 0.0F);
        });
    }
}
