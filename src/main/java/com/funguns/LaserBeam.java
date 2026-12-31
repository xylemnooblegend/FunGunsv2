package com.funguns;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

// short-lived entity that only exists to be drawn as a beam
public class LaserBeam extends Entity {
    private static final EntityDataAccessor<Vector3f> END =
            SynchedEntityData.defineId(LaserBeam.class, EntityDataSerializers.VECTOR3);

    public LaserBeam(EntityType<? extends LaserBeam> type, Level level) {
        super(type, level);
    }

    public LaserBeam(Level level, Vec3 from, Vec3 to) {
        this(FunGuns.LASER_BEAM.get(), level);
        setPos(from);
        entityData.set(END, to.subtract(from).toVector3f());
    }

    public Vector3f end() {
        return entityData.get(END);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 4) discard();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(END, new Vector3f());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
