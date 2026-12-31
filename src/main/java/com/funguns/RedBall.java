package com.funguns;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class RedBall extends ThrowableItemProjectile {
    public RedBall(EntityType<? extends RedBall> type, Level level) {
        super(type, level);
    }

    public RedBall(Level level, LivingEntity owner) {
        super(FunGuns.RED_BALL_ENTITY.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return FunGuns.RED_BALL.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), 6.0F);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) discard();
    }
}
