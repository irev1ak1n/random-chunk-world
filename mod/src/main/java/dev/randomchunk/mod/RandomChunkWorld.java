package dev.randomchunk.mod;

import dev.randomchunk.core.config.ConfigStore;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RandomChunkWorld implements ModInitializer {
    public static final String MOD_ID = "randomchunkworld";
    public static final Logger LOGGER = LoggerFactory.getLogger("RandomChunkWorld");

    private static ConfigStore store;
    private static volatile ChunkOverrides overrides;
    private static volatile ServerRuntime runtime;

    @Override
    public void onInitialize() {
        store = new ConfigStore(FabricLoader.getInstance().getConfigDir());
        ChunkMarks.init();

        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
                Commands.register(dispatcher));

        // Tags are bound by now and no chunk has been generated yet.
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            requireGenerationHook();
            overrides = new ChunkOverrides(WorldFiles.dir(server).resolve("chunks.json"));
            ConfigStore.Loaded loaded = store.load();
            log(loaded);
            runtime = new ServerRuntime(loaded, server.getWorldData().enabledFeatures());
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> LiveEdit.recover(server));
        ServerLifecycleEvents.SERVER_STOPPING.register(LiveEdit::shutdown);
        ServerTickEvents.END_SERVER_TICK.register(LiveEdit::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerRuntime current = runtime;
            if (current != null) {
                SpawnSafety.apply(server, current);
            }
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            ServerRuntime current = runtime;
            if (success && current != null) {
                current.refreshCatalog();
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> runtime = null);
        TntLimiter.register();
    }

    // Another mod may have removed the neighbour dependency that the chunk pass relies on.
    private static void requireGenerationHook() {
        if (!Pipeline.isOrdered()) {
            throw new IllegalStateException("Random Chunk World could not order its generation step; "
                    + "another mod probably replaces the chunk generation pipeline");
        }
    }

    public static ServerRuntime runtime() {
        return runtime;
    }

    static ConfigStore.Loaded reload(ServerRuntime current) {
        ConfigStore.Loaded loaded = store.load();
        log(loaded);
        // A broken file must not change how a running world generates.
        if (loaded.source() == ConfigStore.Source.FILE) {
            current.apply(loaded);
        }
        return loaded;
    }

    static ChunkOverrides overrides() {
        return overrides;
    }

    static ConfigStore store() {
        return store;
    }

    private static void log(ConfigStore.Loaded loaded) {
        loaded.warnings().forEach(warning -> LOGGER.warn("config: {}", warning));
        loaded.errors().forEach(error -> LOGGER.error("config: {}", error));
        if (loaded.source() == ConfigStore.Source.LAST_GOOD) {
            LOGGER.error("config: using the last configuration that was valid; the file was not changed");
        } else if (loaded.source() == ConfigStore.Source.DISABLED) {
            LOGGER.error("config: no usable configuration, chunk randomization is DISABLED; the file was not changed");
        }
    }
}
