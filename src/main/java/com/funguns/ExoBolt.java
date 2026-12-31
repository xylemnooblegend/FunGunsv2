package com.funguns;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;

// glowing green shot that bursts on impact without breaking blocks
public class ExoBolt extends ThrowableItemProjectile {
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.6F, 1.0F, 0.6F), 1.5F);
    private float damage = 10.0F;

    public ExoBolt(EntityType<? extends ExoBolt> type, Level level) {
        super(type, level);
    }

    public ExoBolt(Level level, LivingEntity owner) {
        super(FunGuns.EXO_BOLT.get(), owner, level);
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    @Override
    protected Item getDefaultItem() {
        return FunGuns.EXO_ORB.get();
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            server.sendParticles(GREEN, getX(), getY(), getZ(), 4, 0.1, 0.1, 0.1, 0);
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
            float falloff = Math.max(0.4F, 1.0F - distanceTo(target) / 5.0F);
            target.hurt(damageSources().thrown(this, getOwner()), damage * falloff);
        }
        server.sendParticles(ParticleTypes.FLASH, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        server.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 45, 0.2, 0.2, 0.2, 0.2);
        server.sendParticles(GREEN, getX(), getY(), getZ(), 90, 0.9, 0.9, 0.9, 0);
        server.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 14, 0.4, 0.4, 0.4, 0.05);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.6F);
        discard();
    }
}
