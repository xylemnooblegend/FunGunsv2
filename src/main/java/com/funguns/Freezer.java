package com.funguns;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "funguns")
public class Freezer {
    private static final int DURATION = 80; // 4 seconds

    private static class Frozen {
        LivingEntity target;
        ServerLevel level;
        Vec3 anchor;
        boolean hadNoAi;
        int ticks = DURATION;
        final Map<BlockPos, BlockState> ice = new HashMap<>();
    }

    private static final Map<LivingEntity, Frozen> FROZEN = new HashMap<>();

    public static void freeze(ServerLevel level, LivingEntity target) {
        if (!target.isAlive()) return;
        Frozen old = FROZEN.get(target);
        if (old != null) {
            old.ticks = DURATION;
            return;
        }
        Frozen f = new Frozen();
        f.target = target;
        f.level = level;
        f.anchor = target.position();
        if (target instanceof Mob mob) {
            f.hadNoAi = mob.isNoAi();
            mob.setNoAi(true);
        }
        // ice shell around the body and over the head, only in empty space
        AABB body = target.getBoundingBox();
        BlockPos min = BlockPos.containing(body.minX - 1, body.minY, body.minZ - 1);
        BlockPos max = BlockPos.containing(body.maxX + 1, body.maxY + 1, body.maxZ + 1);
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            BlockState before = level.getBlockState(p);
            if (!before.canBeReplaced() || body.intersects(new AABB(p))) continue;
            f.ice.put(p.immutable(), before);
            level.setBlockAndUpdate(p, Blocks.ICE.defaultBlockState());
        }
        FROZEN.put(target, f);
    }

    private static void release(Frozen f) {
        f.ice.forEach((pos, before) -> {
            BlockState now = f.level.getBlockState(pos);
            if (now.is(Blocks.ICE) || now.is(Blocks.WATER)) f.level.setBlockAndUpdate(pos, before);
        });
        if (f.target instanceof Mob mob) mob.setNoAi(f.hadNoAi);
        f.target.setTicksFrozen(0);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Iterator<Frozen> it = FROZEN.values().iterator();
        while (it.hasNext()) {
            Frozen f = it.next();
            if (--f.ticks <= 0 || !f.target.isAlive()) {
                release(f);
                it.remove();
            } else {
                f.target.setDeltaMovement(Vec3.ZERO);
                f.target.teleportTo(f.anchor.x, f.anchor.y, f.anchor.z);
                f.target.setTicksFrozen(140);
            }
        }
    }

    // the trap ice cannot be broken, so it never leaves water behind
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        for (Frozen f : FROZEN.values()) {
            if (event.getLevel() == f.level && f.ice.containsKey(event.getPos())) event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        FROZEN.values().forEach(Freezer::release);
        FROZEN.clear();
    }
}
