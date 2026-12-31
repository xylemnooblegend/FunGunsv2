package com.funguns;

import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

// hold right click to grow a lightning ball between the prongs, release to fire it
public class StormforgeItem extends Item {
    public StormforgeItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int ticksLeft) {
        int held = getUseDuration(stack) - ticksLeft;
        if (!level.isClientSide && held % 8 == 0) {
            level.playSound(null, user.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS,
                    1.0F, 0.8F + Math.min(held, 40) / 40.0F);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!(user instanceof Player player)) return;
        float charge = Math.min(1.0F, (getUseDuration(stack) - timeLeft) / 40.0F);
        if (charge < 0.25F) return;
        if (!level.isClientSide) {
            LightningBall ball = new LightningBall(level, player);
            ball.setDamage(6.0F + 12.0F * charge);
            ball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.8F, 0.2F);
            level.addFreshEntity(ball);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.getCooldowns().addCooldown(this, 20);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
        });
    }
}
