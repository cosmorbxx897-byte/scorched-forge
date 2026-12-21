package com.example.scorched;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod(ScorchedMod.MOD_ID)
public class ScorchedMod {
    public static final String MOD_ID = "scorched";

    private static final class Pending {
        int delay;
        final Runnable task;
        Pending(int delay, Runnable task) { this.delay = delay; this.task = task; }
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    public ScorchedMod() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    private static void schedule(int ticks, Runnable r) {
        PENDING.add(new Pending(ticks, r));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        List<Pending> due = new ArrayList<>();
        for (Pending p : PENDING) {
            if (--p.delay <= 0) due.add(p);
        }
        PENDING.removeAll(due);
        for (Pending p : due) {
            try {
                p.task.run();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent e) {
        PENDING.clear();
    }

    /** Взрыв запускает серию волн: чернение, огонь, копоть. Всё идёт по тикам, поэтому выглядит плавно. */
    @SubscribeEvent
    public void onDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        Vec3 c = event.getExplosion().getPosition();
        BlockPos center = BlockPos.containing(c);

        double maxDist = 0;
        for (BlockPos bp : event.getAffectedBlocks()) {
            double d = Math.sqrt(bp.distToCenterSqr(c));
            if (d > maxDist) maxDist = d;
        }
        final float R = event.getAffectedBlocks().isEmpty()
                ? 6f
                : (float) Math.max(5.0, Math.min(24.0, maxDist * 2.0 + 3.0));

        // После взрыва (чтобы учитывать разрушенные блоки)
        schedule(2, () -> {
            Scorcher.scorchBlast(level, center, R);
            Scorcher.ignite(level, center, R * 0.9f, 0.55f);
        });
        schedule(25, () -> Scorcher.sootWave(level, center, R, 0.5f));
        schedule(50, () -> Scorcher.ignite(level, center, R * 0.8f, 0.30f));
        schedule(80, () -> Scorcher.sootWave(level, center, R, 0.75f));
        schedule(140, () -> Scorcher.ignite(level, center, R * 0.7f, 0.20f));
        schedule(200, () -> Scorcher.sootWave(level, center, R, 1.0f));
        schedule(320, () -> Scorcher.ignite(level, center, R * 0.6f, 0.12f));
        schedule(400, () -> Scorcher.sootWave(level, center, R, 1.1f));
    }

    /** Любой новый блок огня понемногу чернит соседние блоки. */
    @SubscribeEvent
    public void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!event.getState().is(Blocks.FIRE)) return;
        if (level.getRandom().nextFloat() < 0.5f) {
            Scorcher.scorchAround(level, event.getPos(), 0.35f);
        }
    }
}
