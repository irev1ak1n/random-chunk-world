package dev.randomchunk.mod;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.PrimedTnt;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Caps lit TNT per dimension so one chain reaction through a TNT chunk cannot freeze the server. */
final class TntLimiter {
    private static final Map<ServerLevel, AtomicInteger> LIT = new ConcurrentHashMap<>();

    private TntLimiter() {
    }

    static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof PrimedTnt)) {
                return;
            }
            ServerRuntime runtime = RandomChunkWorld.runtime();
            int max = runtime == null ? 0 : runtime.generation().config().tntMaxPrimed();
            int now = LIT.computeIfAbsent(level, l -> new AtomicInteger()).incrementAndGet();
            if (max > 0 && now > max) {
                // The block is already gone; the extra charge fizzles instead of adding to the blast.
                entity.discard();
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof PrimedTnt) {
                LIT.computeIfAbsent(level, l -> new AtomicInteger()).decrementAndGet();
            }
        });
    }
}
