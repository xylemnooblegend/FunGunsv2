package com.funguns;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class LightningBall extends ThrowableItemProjectile {
    private float damage = 6.0F;

    public LightningBall(EntityType<? extends LightningBall> type, Level level) {
        super(type, level);
    }

    public LightningBall(Level level, LivingEntity owner) {
        super(FunGuns.LIGHTNING_BALL.get(), owner, level);
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    @Override
    protected Item getDefaultItem() {
        return FunGuns.LIGHTNING_ORB.get();
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.1);
            if (tickCount > 60) discard();
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel server)) return;
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.0))) {
            if (target == getOwner()) continue;
            if (target instanceof Player other && getOwner() instanceof Player owner && !owner.canHarmPlayer(other)) continue;
            target.hurt(damageSources().thrown(this, getOwner()), damage);
        }
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 80, 1.0, 1.0, 1.0, 0.6);
        server.sendParticles(ParticleTypes.FLASH, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        discard();
    }
}
