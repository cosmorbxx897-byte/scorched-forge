package com.example.scorched;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mod(ScorchedMod.MOD_ID)
public class ScorchedMod {
    public static final String MOD_ID = "scorched";

    public ScorchedMod() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** Взрыв: обугливаем уцелевшие поверхности вокруг центра. */
    @SubscribeEvent
    public void onDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        Vec3 c = event.getExplosion().getPosition();
        BlockPos center = BlockPos.containing(c);

        List<BlockPos> affected = event.getAffectedBlocks();
        Set<BlockPos> gone = new HashSet<>();
        double maxDist = 0;
        for (BlockPos bp : affected) {
            gone.add(bp.immutable());
            double d = Math.sqrt(bp.distToCenterSqr(c));
            if (d > maxDist) maxDist = d;
        }
        float radius = affected.isEmpty() ? 3f : (float) (maxDist * 1.6 + 2);
        Scorcher.scorchSphere(level, center, radius, gone);
    }

    /** Огонь: когда появляется блок огня, он может обуглить соседей. */
    @SubscribeEvent
    public void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!event.getState().is(Blocks.FIRE)) return;
        if (level.getRandom().nextFloat() < 0.6f) {
            Scorcher.scorchAround(level, event.getPos());
        }
    }
}
