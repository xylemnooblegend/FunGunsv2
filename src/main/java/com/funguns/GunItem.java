package com.funguns;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class GunItem extends Item {
    private final GunType type;

    public GunItem(GunType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public GunType type() {
        return type;
    }

    private int ammo(ItemStack stack) {
        return stack.getOrCreateTag().contains("Ammo") ? stack.getOrCreateTag().getInt("Ammo") : type.mag;
    }

    private void sound(Level level, Player player, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void reload(Level level, Player player, ItemStack stack) {
        player.stopUsingItem();
        player.getCooldowns().addCooldown(this, type.reload);
        stack.getOrCreateTag().putInt("Ammo", type.mag);
        sound(level, player, SoundEvents.IRON_TRAPDOOR_CLOSE, 1.0F, 1.4F);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (type == GunType.FREEZE) {
            // one shot, then a 10 second cooldown
            if (level instanceof ServerLevel server) shoot(server, player);
            player.getCooldowns().addCooldown(this, type.reload);
        } else if (player.isShiftKeyDown() || ammo(stack) <= 0) reload(level, player, stack);
        else player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int ticksLeft) {
        if (!(level instanceof ServerLevel server) || !(user instanceof Player player)) return;
        if ((72000 - ticksLeft) % type.delay != 0) return;
        int left = ammo(stack);
        if (left <= 0) {
            reload(level, player, stack);
            return;
        }
        stack.getOrCreateTag().putInt("Ammo", left - 1);
        player.displayClientMessage(Component.literal("Ammo " + (left - 1) + "/" + type.mag), true);
        if (type == GunType.FLAME) flame(server, player);
        else if (type == GunType.EXOGUN) exoShot(server, player);
        else shoot(server, player);
    }

    private void flame(ServerLevel level, Player player) {
        if (player.isUnderWater()) return;
        Vec3 look = player.getLookAngle();
        Vec3 eye = player.getEyePosition();
        Vec3 muzzle = eye.add(look.scale(1.3)).add(0, -0.25, 0);
        for (int i = 0; i < 12; i++) {
            Vec3 d = look.add((level.random.nextDouble() - 0.5) * 0.25,
                    (level.random.nextDouble() - 0.5) * 0.25, (level.random.nextDouble() - 0.5) * 0.25);
            // "true" makes the flames show even with Particles set to Minimal
            for (net.minecraft.server.level.ServerPlayer viewer : level.players()) {
                level.sendParticles(viewer, ParticleTypes.FLAME, true, muzzle.x, muzzle.y, muzzle.z, 0, d.x, d.y, d.z, 0.6);
            }
        }
        if (player.tickCount % 4 == 0) sound(level, player, SoundEvents.FIRECHARGE_USE, 0.4F, 1.0F);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(type.range))) {
            if (target == player || !player.hasLineOfSight(target)) continue;
            if (target instanceof Player other && !player.canHarmPlayer(other)) continue;
            Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > type.range || to.normalize().dot(look) < 0.9) continue;
            target.setSecondsOnFire(5);
            target.hurt(level.damageSources().inFire(), type.damage);
        }
    }

    private void shoot(ServerLevel level, Player player) {
        boolean freeze = type == GunType.FREEZE;
        if (type == GunType.BLASTER) sound(level, player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F, 1.8F);
        else if (freeze) sound(level, player, SoundEvents.GLASS_BREAK, 0.8F, 1.8F);
        else sound(level, player, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0F, type == GunType.AK ? 0.9F : 1.4F);

        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = start.add(look.scale(type.range));
        HitResult wall = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

        AABB box = player.getBoundingBox().expandTowards(look.scale(type.range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, start, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator());
        if (hit != null) {
            end = hit.getLocation();
            LivingEntity target = (LivingEntity) hit.getEntity();
            if (!(target instanceof Player other) || player.canHarmPlayer(other)) {
                target.invulnerableTime = 0;
                target.hurt(level.damageSources().playerAttack(player), type.damage);
                if (freeze) {
                    Freezer.freeze(level, target);
                }
            }
        }
        ParticleOptions trail = freeze ? ParticleTypes.SNOWFLAKE : ParticleTypes.CRIT;
        double length = end.distanceTo(start);
        if (type == GunType.BLASTER) {
            Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize().scale(0.25);
            Vec3 muzzle = start.add(look.scale(1.2)).add(side).add(0, -0.22, 0);
            level.addFreshEntity(new LaserBeam(level, muzzle, end));
            return;
        }
        for (double i = 2; i < length; i += freeze ? 0.6 : 2.0) {
            Vec3 p = start.add(look.scale(i));
            level.sendParticles(trail, p.x, p.y - 0.15, p.z, 1, 0, 0, 0, 0);
        }
    }

    // instant shot: no travelling projectile, the blast appears where it lands
    private void exoShot(ServerLevel level, Player player) {
        sound(level, player, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.8F, 1.7F);
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = start.add(look.scale(type.range));
        HitResult wall = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

        AABB box = player.getBoundingBox().expandTowards(look.scale(type.range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, start, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator());
        if (hit == null && wall.getType() == HitResult.Type.MISS) return;
        Vec3 point = hit != null ? hit.getLocation() : end;
        // pulled back a little so the blast is not buried inside the wall
        Vec3 centre = point.subtract(look.scale(0.4));

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(3.0))) {
            if (target == player) continue;
            if (target instanceof Player other && !player.canHarmPlayer(other)) continue;
            float distance = (float) Math.sqrt(target.getBoundingBox().distanceToSqr(point));
            if (distance > 3.0F) continue;
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().playerAttack(player), type.damage * Math.max(0.4F, 1.0F - distance / 4.0F));
        }
        ExoBurst burst = new ExoBurst(FunGuns.EXO_BURST.get(), level);
        burst.setPos(centre);
        level.addFreshEntity(burst);
        level.playSound(null, point.x, point.y, point.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                if (type == GunType.EXOGUN) return ArmRenderer.ONE_HAND;
                // rifles held across the body, freeze ray aimed with both arms out
                return type == GunType.FREEZE ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }

            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
                    ItemStack stack, float partialTick, float equip, float swing) {
                float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                float cooldown = player.getCooldowns().getCooldownPercent(stack.getItem(), partialTick);
                if (type == GunType.FREEZE) {
                    // short kick right after firing
                    float kick = Math.max(0.0F, (cooldown - 0.94F) / 0.06F);
                    pose.translate(0.0, type.recoil * 0.3F * kick, type.recoil * kick);
                } else if (cooldown > 0 && type == GunType.EXOGUN) {
                    ArmRenderer.tiltExogun(pose, side, 1.0F - cooldown);
                } else if (cooldown > 0 && (type == GunType.SCAR || type == GunType.AK)) {
                    ArmRenderer.tiltForReload(pose, side, 1.0F - cooldown);
                } else if (cooldown > 0) {
                    // reload: lower the gun and roll it sideways
                    float dip = Math.min(1.0F, (float) Math.sin(cooldown * Math.PI) * 1.6F);
                    pose.translate(side * 0.5, -0.5 - 0.2 * dip, -0.7);
                    pose.mulPose(Axis.ZP.rotationDegrees(side * 35.0F * dip));
                    pose.mulPose(Axis.XP.rotationDegrees(-15.0F * dip));
                    pose.translate(side * -0.5, 0.5, 0.7);
                } else if (player.isUsingItem() && player.getUseItem() == stack) {
                    float kick = 1.0F - ((player.getTicksUsingItem() + partialTick) % type.delay) / type.delay;
                    pose.translate(0.0, type.recoil * 0.2F * kick, type.recoil * kick);
                }
                return false;
            }
        });
    }
}
