package dev.randomchunk.mod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.ChunkPlan;
import dev.randomchunk.core.Material;
import dev.randomchunk.core.Stats;
import dev.randomchunk.core.config.ConfigStore;
import dev.randomchunk.core.config.ModConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

// Only vanilla argument types, so unmodded clients understand the command tree.
final class Commands {
    private static final int LOCATE_GENERATE_LIMIT = 6;

    private static final SimpleCommandExceptionType NOT_RUNNING =
            new SimpleCommandExceptionType(Component.literal("Random Chunk World is not running"));

    private Commands() {
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = literal("randomchunks").requires(Compat.requires(() -> 2));

        root.executes(Commands::help);
        root.then(literal("help").executes(Commands::help));
        root.then(literal("status").executes(Commands::status));
        root.then(literal("reload").executes(Commands::reload));
        root.then(literal("stats").executes(Commands::stats));
        root.then(literal("catalog").executes(Commands::catalog));
        root.then(literal("enable").executes(c -> setEnabled(c, true)));
        root.then(literal("disable").executes(c -> setEnabled(c, false)));
        root.then(literal("inspect")
                .executes(Commands::inspect));
        root.then(literal("plan")
                .then(argument("x0", IntegerArgumentType.integer(-1000000, 1000000))
                        .then(argument("z0", IntegerArgumentType.integer(-1000000, 1000000))
                                .then(argument("x1", IntegerArgumentType.integer(-1000000, 1000000))
                                        .then(argument("z1", IntegerArgumentType.integer(-1000000, 1000000))
                                                .executes(Commands::plan))))));
        root.then(literal("locate")
                .then(argument("what", Args.string())
                        .suggests(Args.suggestions(Commands::suggestMaterials))
                        .executes(c -> locate(c, -1))
                        .then(argument("radius", IntegerArgumentType.integer(1, 1024))
                                .executes(c -> locate(c, IntegerArgumentType.getInteger(c, "radius"))))));
        root.then(literal("assign")
                .then(argument("block", Args.string())
                        .suggests(Args.suggestions(Commands::suggestMaterials))
                        .executes(c -> assign(c, null))
                        .then(argument("chunkX", IntegerArgumentType.integer(-1000000, 1000000))
                                .then(argument("chunkZ", IntegerArgumentType.integer(-1000000, 1000000))
                                        .executes(c -> assign(c, new int[]{IntegerArgumentType.getInteger(c, "chunkX"),
                                                IntegerArgumentType.getInteger(c, "chunkZ")}))))));
        root.then(literal("unassign")
                .executes(c -> unassign(c, null))
                .then(argument("chunkX", IntegerArgumentType.integer(-1000000, 1000000))
                        .then(argument("chunkZ", IntegerArgumentType.integer(-1000000, 1000000))
                                .executes(c -> unassign(c, new int[]{IntegerArgumentType.getInteger(c, "chunkX"),
                                        IntegerArgumentType.getInteger(c, "chunkZ")})))));
        root.then(literal("reroll")
                .executes(c -> reroll(c, null))
                .then(argument("chunkX", IntegerArgumentType.integer(-1000000, 1000000))
                        .then(argument("chunkZ", IntegerArgumentType.integer(-1000000, 1000000))
                                .executes(c -> reroll(c, new int[]{IntegerArgumentType.getInteger(c, "chunkX"),
                                        IntegerArgumentType.getInteger(c, "chunkZ")})))));
        root.then(literal("confirm").executes(Commands::confirm));
        root.then(literal("cancel").executes(Commands::cancel));
        ListCommands.register(root);
        dispatcher.register(root);
    }

    private static CompletableFuture<Suggestions> suggest(Stream<String> values, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        values.filter(value -> value.startsWith(typed) || value.substring(value.indexOf(':') + 1).startsWith(typed))
                .forEach(builder::suggest);
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestMaterials(SuggestionsBuilder builder) {
        ServerRuntime runtime = RandomChunkWorld.runtime();
        Stream<String> categories = Arrays.stream(Category.values()).map(Category::key);
        if (runtime == null) {
            return suggest(categories, builder);
        }
        return suggest(Stream.concat(categories,
                runtime.generation().catalog().candidates().stream().map(m -> m.id().startsWith("minecraft:")
                        ? m.id().substring(10) : '"' + m.id() + '"')), builder);
    }

    static ServerRuntime runtimeOrThrow() throws CommandSyntaxException {
        return runtime();
    }

    private static ServerRuntime runtime() throws CommandSyntaxException {
        ServerRuntime runtime = RandomChunkWorld.runtime();
        if (runtime == null) {
            throw NOT_RUNNING.create();
        }
        return runtime;
    }

    private static void say(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendSuccess(() -> Component.literal(message), false);
    }

    private static void fail(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.literal(message));
    }

    private static int help(CommandContext<CommandSourceStack> context) {
        for (String line : new String[]{
                "/randomchunks status - settings and plan per dimension",
                "/randomchunks inspect - material, category and protection of the chunk you stand in",
                "/randomchunks locate <material|category> [radius] - nearest matching chunk",
                "/randomchunks assign <material> [chunkX chunkZ] - fix the material of a chunk that is not generated yet",
                "/randomchunks reroll [chunkX chunkZ] - give such a chunk another ordinary material",
                "/randomchunks unassign [chunkX chunkZ] - drop a hand-made choice",
                "/randomchunks blacklist | whitelist [add|remove <block|category:x|group:x>] [list|clear|presets] - filters (menu in chat)",
                "/randomchunks whitelist enable | disable - whitelist-only generation on or off",
                "/randomchunks weight set|get|list|reset ... - optional probability weights",
                "/randomchunks moddedblocks enable|disable|status - experimental blocks from other mods",
                "/randomchunks confirm | cancel - answer a warning",
                "/randomchunks enable | disable",
                "/randomchunks reload - read the configuration file again",
                "/randomchunks stats - counters since the server started",
                "/randomchunks catalog - write every material and its category to a file"}) {
            say(context, line);
        }
        say(context, "Changes only affect chunks generated from now on.");
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        ConfigStore.Loaded loaded = generation.loaded();
        ModConfig config = loaded.config();
        say(context, "Random Chunk World: " + (loaded.active() ? "enabled" : "disabled") + ", seed '" + config.seed() + "', configuration "
                + loaded.source().name().toLowerCase(Locale.ROOT).replace('_', '-'));
        loaded.errors().forEach(error -> fail(context, "config error: " + error));
        for (ServerLevel level : context.getSource().getServer().getAllLevels()) {
            Optional<ServerRuntime.Plan> plan = generation.plan(level);
            String name = Compat.dimensionId(level);
            if (plan.isEmpty()) {
                say(context, name + ": not randomized");
            } else if (plan.get().chunks() == null) {
                fail(context, name + ": not randomized, " + plan.get().problem());
            } else {
                ChunkPlan chunks = plan.get().chunks();
                say(context, name + ": " + chunks.materials().size() + " materials, each drawn with weight "
                        + "1 unless configured; a plain draw gives any one of them "
                        + String.format(Locale.ROOT, "%.3f%%", 100.0 / chunks.materials().size()));
            }
        }
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ConfigStore.Loaded loaded = RandomChunkWorld.reload(runtime());
        loaded.errors().forEach(error -> fail(context, "config error: " + error));
        if (loaded.source() == ConfigStore.Source.FILE) {
            say(context, "Configuration reloaded. It applies to chunks generated from now on.");
            return 1;
        }
        fail(context, "The file has errors, so the running configuration was not changed.");
        return 0;
    }

    private static int stats(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Stats.Snapshot s = runtime().stats().snapshot();
        say(context, s.chunks() + " chunks generated by the mod, " + s.blocks() + " blocks written, "
                + String.format(Locale.ROOT, "%.0f", s.averageMicros()) + " us per chunk on average, "
                + s.skipped() + " skipped, " + s.failures() + " failed, " + s.fluidTicks() + " fluid ticks scheduled");
        StringBuilder line = new StringBuilder();
        for (Category category : Category.values()) {
            line.append(category.key()).append('=').append(s.byCategory()[category.ordinal()]).append(' ');
        }
        say(context, line.toString().trim());
        StringBuilder moved = new StringBuilder();
        for (Category category : Category.values()) {
            if (s.rejected()[category.ordinal()] > 0) {
                moved.append(category.key()).append('=').append(s.rejected()[category.ordinal()]).append(' ');
            }
        }
        say(context, "hazardous candidates replaced by a safe material: " + s.movedByAdjacency()
                + " by adjacency rules" + (moved.length() > 0 ? " (drawn as " + moved.toString().trim() + ")" : "")
                + "; " + s.movedByNaturalLava() + " TNT chunks with natural lava became ordinary ones; "
                + s.movedByVillage() + " village chunks that drew powder snow, lava or void became ordinary ones");
        say(context, s.protectedBlocks() + " functional structure blocks kept");
        return 1;
    }

    private static int catalog(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        BlockCatalog catalog = runtime().generation().catalog();
        java.nio.file.Path file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir()
                .resolve("randomchunkworld-catalog.txt");
        List<String> lines = new ArrayList<>();
        for (Material material : catalog.candidates()) {
            lines.add(material.id() + " " + material.category().key());
        }
        java.util.Set<String> eligible = new java.util.HashSet<>(lines.stream().map(l -> l.split(" ")[0]).toList());
        for (net.minecraft.world.level.block.Block block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).toString();
            String reason = BlockCatalog.exclusionReason(block);
            if (!eligible.contains(id) && reason != null) {
                lines.add(id + " excluded " + reason);
            } else if (!eligible.contains(id)) {
                lines.add(id + " special");
            }
        }
        java.util.Collections.sort(lines);
        List<String> ticking = new ArrayList<>();
        for (Material material : catalog.candidates()) {
            if (catalog.state(material.index()).isRandomlyTicking()) {
                ticking.add(material.id());
            }
        }
        java.util.Collections.sort(ticking);
        try {
            java.nio.file.Files.write(file.resolveSibling("randomchunkworld-ticking.txt"), ticking);
            java.nio.file.Files.write(file, lines);
        } catch (IOException e) {
            fail(context, "could not write " + file + ": " + e.getMessage());
            return 0;
        }
        say(context, lines.size() + " materials written to " + file);
        return 1;
    }

    private static int setEnabled(CommandContext<CommandSourceStack> context, boolean enabled)
            throws CommandSyntaxException {
        return edit(context, json -> json.addProperty("enabled", enabled),
                "Random Chunk World " + (enabled ? "enabled" : "disabled") + ".");
    }

    private static int edit(CommandContext<CommandSourceStack> context,
                            java.util.function.Consumer<com.google.gson.JsonObject> change, String done)
            throws CommandSyntaxException {
        ServerRuntime runtime = runtime();
        try {
            RandomChunkWorld.store().edit(change);
        } catch (IOException e) {
            fail(context, e.getMessage());
            return 0;
        }
        ConfigStore.Loaded loaded = RandomChunkWorld.reload(runtime);
        loaded.errors().forEach(error -> fail(context, "config error: " + error));
        say(context, done + " Applies to chunks generated from now on.");
        return 1;
    }

    private static int inspect(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        ServerLevel level = context.getSource().getLevel();
        Optional<ServerRuntime.Plan> plan = generation.plan(level);
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(context.getSource().getPosition());
        int chunkX = at.getX() >> 4;
        int chunkZ = at.getZ() >> 4;
        String dimension = Compat.dimensionId(level);
        if (plan.isEmpty() || plan.get().chunks() == null) {
            say(context, dimension + " chunk " + chunkX + ", " + chunkZ + ": this dimension is not randomized");
            return 0;
        }
        ChunkPlan.Decision decision = plan.get().chunks().decide(chunkX, chunkZ);
        Material material = decision.result();
        say(context, dimension + " chunk " + chunkX + ", " + chunkZ + " (blocks " + (chunkX << 4) + ".."
                + ((chunkX << 4) + 15) + ", " + (chunkZ << 4) + ".." + ((chunkZ << 4) + 15) + ")");
        say(context, "assigned: " + material.id() + ", category " + material.category().key());
        say(context, String.format(Locale.ROOT, "pool: weight %.1f of %.1f, a draw gives this material %.3f%%",
                decision.weight(), decision.total(), decision.total() <= 0 ? 0 : decision.weight() * 100 / decision.total()));
        switch (decision.outcome()) {
            case MOVED_BY_ADJACENCY -> say(context, "adjacency: drew " + decision.drawn().id() + " but "
                    + decision.blocker().id() + " at chunk " + decision.blockerX() + ", " + decision.blockerZ()
                    + " is too close, so a safe material was chosen instead");
            case SAFE_CHUNK -> say(context, "adjacency: this chunk must be plain solid; it drew "
                    + decision.drawn().id());
            case FORCED -> say(context, "forced by the debug configuration");
            default -> say(context, "adjacency: " + (plan.get().chunks().adjacency().restricts(material.category())
                    ? "no incompatible chunk nearby" : "this category has no separation rule"));
        }

        net.minecraft.world.level.chunk.ChunkAccess chunk = level.getChunk(chunkX, chunkZ);
        String recorded = ChunkMarks.get(chunk);
        say(context, recorded == null
                ? "generated before the mod or with it disabled: this chunk was left as vanilla"
                : "generated by the mod as " + recorded
                + (recorded.equals(material.id()) ? "" : " (the current configuration would assign a different material)"));

        ModConfig config = generation.config();
        List<String> rules = new ArrayList<>();
        if (config.rerollNaturalHazards() && material.category() == Category.TNT) {
            rules.add("natural lava in this chunk would have moved it to a safe material");
        }
        rules.add("natural water " + (config.preserveNaturalWater() ? "stays" : "is replaced")
                + ", natural lava " + (config.preserveNaturalLava() ? "stays" : "is replaced"));
        rules.add("structures: " + config.structureMode().key()
                + (config.structureOverrides().isEmpty() ? "" : " with " + config.structureOverrides().size()
                + " override(s)"));
        if (config.progression()) {
            rules.add("portals, spawners, vaults and gateways keep their blocks");
        }
        if (config.keepContainers()) {
            rules.add("chests and barrels keep their blocks");
        }
        if (material.category() == Category.VOID) {
            rules.add(config.voidRemovesBedrock() ? "bedrock is removed" : "bedrock stays");
        }
        if (material.category().isFluid()) {
            rules.add("fluid mode " + config.fluidModeFor(dimension).key());
        }
        if (dimension.equals("minecraft:the_end") && config.endCentre() && chunkX >= -1 && chunkX <= 0
                && chunkZ >= -1 && chunkZ <= 0) {
            rules.add("End central chunk: never void, fluid or TNT");
        }
        if (dimension.equals("minecraft:the_end") && config.endTowers()) {
            rules.add("End towers stay as vanilla");
        }
        say(context, "rules: " + String.join("; ", rules));
        return 1;
    }

    /** Writes the planned material of every chunk in a rectangle, for comparing with what generation made. */
    private static int plan(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Optional<ServerRuntime.Plan> plan = runtime().generation().plan(context.getSource().getLevel());
        if (plan.isEmpty() || plan.get().chunks() == null) {
            fail(context, "This dimension is not randomized.");
            return 0;
        }
        int x0 = Math.min(IntegerArgumentType.getInteger(context, "x0"), IntegerArgumentType.getInteger(context, "x1"));
        int x1 = Math.max(IntegerArgumentType.getInteger(context, "x0"), IntegerArgumentType.getInteger(context, "x1"));
        int z0 = Math.min(IntegerArgumentType.getInteger(context, "z0"), IntegerArgumentType.getInteger(context, "z1"));
        int z1 = Math.max(IntegerArgumentType.getInteger(context, "z0"), IntegerArgumentType.getInteger(context, "z1"));
        if ((long) (x1 - x0 + 1) * (z1 - z0 + 1) > 1_000_000L) {
            fail(context, "At most one million chunks at a time.");
            return 0;
        }
        List<String> lines = new ArrayList<>();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                lines.add(x + " " + z + " " + plan.get().chunks().assign(x, z).id());
            }
        }
        java.nio.file.Path file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir()
                .resolve("randomchunkworld-plan.txt");
        try {
            java.nio.file.Files.write(file, lines);
        } catch (IOException e) {
            fail(context, "could not write " + file + ": " + e.getMessage());
            return 0;
        }
        say(context, lines.size() + " chunks written to " + file);
        return 1;
    }

    private static int confirm(CommandContext<CommandSourceStack> context) {
        Pending.Waiting waiting = Pending.take(context.getSource());
        if (waiting == null) {
            fail(context, "Nothing is waiting for confirmation (it may have run out after a minute).");
            return 0;
        }
        say(context, "Confirmed: " + waiting.what());
        waiting.action().run();
        return 1;
    }

    private static int cancel(CommandContext<CommandSourceStack> context) {
        boolean had = Pending.cancel(context.getSource());
        ListCommands.dropDrafts(context.getSource());
        say(context, had ? "The waiting operation was cancelled." : "Nothing was waiting; menu choices were dropped.");
        return 1;
    }

    private static int[] chunkOf(CommandContext<CommandSourceStack> context, int[] given) {
        if (given != null) {
            return given;
        }
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(context.getSource().getPosition());
        return new int[]{at.getX() >> 4, at.getZ() >> 4};
    }

    private static String generatedNote(ServerLevel level, int[] chunk) {
        boolean loaded = level.getChunkSource().getChunkNow(chunk[0], chunk[1]) != null;
        return loaded ? "That chunk is already generated, so its blocks stay as they are. The choice is kept for "
                + "when the area is generated again, for example in a new world with the same seed."
                : "It applies when the chunk is generated; a chunk that was generated before keeps its blocks.";
    }

    private static int fix(CommandContext<CommandSourceStack> context, int[] chunk, String block, String done)
            throws CommandSyntaxException {
        ServerRuntime runtime = runtime();
        ServerLevel level = context.getSource().getLevel();
        try {
            RandomChunkWorld.overrides().write(level.getSeed(), Compat.dimensionId(level), chunk[0], chunk[1], block);
        } catch (IOException e) {
            fail(context, "Could not save the choice: " + e.getMessage());
            return 0;
        }
        runtime.recompile();
        say(context, done + " (chunk " + chunk[0] + ", " + chunk[1] + ")");
        say(context, generatedNote(level, chunk));
        return 1;
    }

    private static int assign(CommandContext<CommandSourceStack> context, int[] given) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        String what = StringArgumentType.getString(context, "block").toLowerCase(Locale.ROOT);
        String id = what.contains(":") ? what : "minecraft:" + what;
        Material material = generation.catalog().forceable().stream().filter(m -> m.id().equals(id)).findFirst().orElse(null);
        if (material == null) {
            fail(context, "'" + what + "' cannot fill a chunk. /randomchunks catalog lists the blocks that can.");
            return 0;
        }
        int[] chunk = chunkOf(context, given);
        int result = fix(context, chunk, id, "Chunk fixed to " + id);
        if (result == 1 && !material.category().isPlainSolid()) {
            say(context, "Note: " + material.category().key() + " chunks are kept away from some neighbours; "
                    + "neighbours that are already generated are not checked.");
        }
        return result;
    }

    private static int unassign(CommandContext<CommandSourceStack> context, int[] given) throws CommandSyntaxException {
        return fix(context, chunkOf(context, given), null, "Hand-made choice removed");
    }

    private static int reroll(CommandContext<CommandSourceStack> context, int[] given) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        ServerLevel level = context.getSource().getLevel();
        Optional<ServerRuntime.Plan> plan = generation.plan(level);
        if (plan.isEmpty() || plan.get().chunks() == null) {
            fail(context, "This dimension is not randomized.");
            return 0;
        }
        int[] chunk = chunkOf(context, given);
        List<Material> choices = new ArrayList<>(plan.get().chunks().plainMaterials());
        choices.remove(plan.get().chunks().assign(chunk[0], chunk[1]));
        if (choices.isEmpty()) {
            fail(context, "No other ordinary material is left in the pool.");
            return 0;
        }
        Material pick = choices.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(choices.size()));
        return fix(context, chunk, pick.id(), "Chunk rerolled to " + pick.id());
    }

    private static int locate(CommandContext<CommandSourceStack> context, int requested)
            throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        ServerLevel level = context.getSource().getLevel();
        Optional<ServerRuntime.Plan> plan = generation.plan(level);
        if (plan.isEmpty() || plan.get().chunks() == null) {
            fail(context, "This dimension is not randomized.");
            return 0;
        }
        String what = StringArgumentType.getString(context, "what").toLowerCase(Locale.ROOT);
        Category category = Category.byKey(what).orElse(null);
        String id = what.contains(":") ? what : "minecraft:" + what;
        int max = generation.config().locateMaxRadius();
        int radius = Math.min(requested < 0 ? max : requested, max);
        if (category == null && plan.get().chunks().materials().stream().noneMatch(m -> m.id().equals(id))) {
            fail(context, "'" + what + "' is neither a category nor a material in this dimension's pool.");
            return 0;
        }
        ChunkPlan chunks = plan.get().chunks();
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(context.getSource().getPosition());
        int ox = at.getX() >> 4;
        int oz = at.getZ() >> 4;
        Map<String, Category> categories = new HashMap<>();
        for (Material m : chunks.materials()) {
            categories.put(m.id(), m.category());
        }
        int generated = 0;
        int unconfirmed = 0;
        // Rings outward: the first hit is the nearest by Chebyshev distance.
        for (int r = 0; r <= radius; r++) {
            List<int[]> hits = new ArrayList<>();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    Material m = chunks.assign(ox + dx, oz + dz);
                    if (category != null ? m.category() == category : m.id().equals(id)) {
                        hits.add(new int[]{dx, dz});
                    }
                }
            }
            hits.sort(java.util.Comparator.comparingLong(h -> (long) h[0] * h[0] + (long) h[1] * h[1]));
            for (int[] hit : hits) {
                int cx = ox + hit[0];
                int cz = oz + hit[1];
                String planned = chunks.assign(cx, cz).id();
                String finalId = planned;
                String how = "predicted";
                net.minecraft.world.level.chunk.ChunkAccess known = level.getChunkSource().getChunkNow(cx, cz);
                if (known == null && chunks.assign(cx, cz).category() == Category.TNT
                        && generation.config().rerollNaturalHazards()) {
                    // Only TNT can change while generating: natural lava in the chunk turns it into a safe material.
                    if (generated < LOCATE_GENERATE_LIMIT) {
                        generated++;
                        known = level.getChunk(cx, cz);
                    } else {
                        unconfirmed++;
                    }
                }
                if (known != null) {
                    String mark = ChunkMarks.get(known);
                    if (mark == null) {
                        continue;
                    }
                    finalId = mark;
                    how = "confirmed";
                }
                Category finalCategory = categories.get(finalId);
                boolean match = category != null ? finalCategory == category : finalId.equals(id);
                if (!match) {
                    continue;
                }
                long distance = (long) hit[0] * hit[0] + (long) hit[1] * hit[1];
                say(context, finalId + " at chunk " + cx + ", " + cz + " (block " + (cx * 16 + 8) + ", "
                        + (cz * 16 + 8) + "), " + (int) Math.sqrt(distance) + " chunks away, " + how
                        + (how.equals("predicted") ? " (not generated yet)" : " (generated)"));
                if (generated > 0) {
                    say(context, generated + " chunk(s) were generated to confirm the result");
                }
                return 1;
            }
        }
        if (generated > 0 || unconfirmed > 0) {
            say(context, generated + " TNT chunk(s) were generated to confirm them; " + unconfirmed
                    + " more candidates were not checked");
        }
        fail(context, "No match within " + radius + " chunks.");
        return 0;
    }
}
