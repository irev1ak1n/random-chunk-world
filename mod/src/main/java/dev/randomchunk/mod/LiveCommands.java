package dev.randomchunk.mod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.randomchunk.core.ChunkPlan;
import dev.randomchunk.core.Material;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.chunk.LevelChunk;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** setblock, reroll, reset, undo, assign and unassign: fixing the material of one chunk by hand. */
final class LiveCommands {
    private enum Mode {
        SET, REROLL, RESET
    }

    private LiveCommands() {
    }

    static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(literal("setblock").executes(c -> held(c))
                .then(argument("what", StringArgumentType.greedyString()).suggests(LiveCommands::suggest)
                        .executes(LiveCommands::setblock)));
        root.then(literal("reroll").executes(c -> change(c, Mode.REROLL, here(c), null))
                .then(argument("chunkX", IntegerArgumentType.integer(-1000000, 1000000))
                        .then(argument("chunkZ", IntegerArgumentType.integer(-1000000, 1000000))
                                .executes(c -> change(c, Mode.REROLL, given(c), null)))));
        root.then(literal("reset").executes(c -> change(c, Mode.RESET, here(c), null))
                .then(argument("chunkX", IntegerArgumentType.integer(-1000000, 1000000))
                        .then(argument("chunkZ", IntegerArgumentType.integer(-1000000, 1000000))
                                .executes(c -> change(c, Mode.RESET, given(c), null)))));
        root.then(literal("undo").executes(LiveCommands::undo));
        root.then(literal("assign").then(argument("what", StringArgumentType.greedyString())
                .suggests(LiveCommands::suggest).executes(LiveCommands::assign)));
        root.then(literal("unassign").executes(c -> unassign(c, here(c)))
                .then(argument("chunkX", IntegerArgumentType.integer(-1000000, 1000000))
                        .then(argument("chunkZ", IntegerArgumentType.integer(-1000000, 1000000))
                                .executes(c -> unassign(c, given(c))))));
    }

    private static CompletableFuture<Suggestions> suggest(CommandContext<CommandSourceStack> context,
                                                          SuggestionsBuilder builder) {
        ServerRuntime runtime = RandomChunkWorld.runtime();
        String text = builder.getRemaining();
        if (runtime == null || text.contains(" ")) {
            return builder.buildFuture();
        }
        String typed = text.toLowerCase(Locale.ROOT);
        runtime.generation().catalog().candidates().stream()
                .map(m -> m.id().startsWith("minecraft:") ? m.id().substring(10) : m.id())
                .filter(n -> n.startsWith(typed) || n.substring(n.indexOf(':') + 1).startsWith(typed))
                .sorted().limit(200).forEach(builder::suggest);
        return builder.buildFuture();
    }

    private static void say(CommandContext<CommandSourceStack> context, String line) {
        context.getSource().sendSuccess(() -> Component.literal(line), false);
    }

    private static void fail(CommandContext<CommandSourceStack> context, String line) {
        context.getSource().sendFailure(Component.literal(line));
    }

    private static int[] here(CommandContext<CommandSourceStack> context) {
        BlockPos at = BlockPos.containing(context.getSource().getPosition());
        return new int[]{at.getX() >> 4, at.getZ() >> 4};
    }

    private static int[] given(CommandContext<CommandSourceStack> context) {
        return new int[]{IntegerArgumentType.getInteger(context, "chunkX"), IntegerArgumentType.getInteger(context, "chunkZ")};
    }

    // ---- choosing the material -------------------------------------------------------------------------------------

    private static Material resolve(CommandContext<CommandSourceStack> context, ServerRuntime.Generation generation,
                                    String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        String id = text.contains(":") ? text : "minecraft:" + text;
        Material found = generation.catalog().candidates().stream().filter(m -> m.id().equals(id)).findFirst().orElse(null);
        if (found == null) {
            boolean falls = generation.catalog().forceable().stream().anyMatch(m -> m.id().equals(id));
            fail(context, falls ? "'" + text + "' falls and would rain down on players, so it cannot fill a chunk."
                    : "'" + text + "' cannot fill a chunk. /randomchunks catalog lists the blocks that can.");
            return null;
        }
        if (!id.startsWith("minecraft:") && !generation.config().moddedBlocks()) {
            fail(context, "Modded blocks are off. /randomchunks moddedblocks enable turns them on (experimental).");
            return null;
        }
        return found;
    }

    private static int held(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) {
            fail(context, "Only a player can use the block in their hand. Give a block name instead.");
            return 0;
        }
        if (!(player.getMainHandItem().getItem() instanceof BlockItem item)) {
            fail(context, "Hold a block in your main hand, or give a block name.");
            return 0;
        }
        return change(context, Mode.SET, here(context), BuiltInRegistries.BLOCK.getKey(item.getBlock()).toString());
    }

    private static int setblock(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String[] parts = StringArgumentType.getString(context, "what").trim().split("\\s+");
        if (parts.length != 1 && parts.length != 3) {
            fail(context, "Use /randomchunks setblock <block> [chunkX chunkZ]");
            return 0;
        }
        int[] chunk = here(context);
        if (parts.length == 3) {
            try {
                chunk = new int[]{Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
            } catch (NumberFormatException e) {
                fail(context, "The chunk coordinates must be whole numbers.");
                return 0;
            }
        }
        return change(context, Mode.SET, chunk, parts[0]);
    }

    // ---- the edit --------------------------------------------------------------------------------------------------

    private static void setOverride(ServerRuntime runtime, String dimension, int[] chunk, String block) throws IOException {
        RandomChunkWorld.overrides().write(dimension, chunk[0], chunk[1], block);
        runtime.recompile();
    }

    private static int change(CommandContext<CommandSourceStack> context, Mode mode, int[] chunk, String id)
            throws CommandSyntaxException {
        ServerRuntime runtime = Commands.runtimeOrThrow();
        ServerLevel level = context.getSource().getLevel();
        ServerRuntime.Generation generation = runtime.generation();
        Optional<ServerRuntime.Plan> plan = generation.plan(level);
        if (plan.isEmpty() || plan.get().chunks() == null) {
            fail(context, "This dimension is not randomized.");
            return 0;
        }
        String dimension = Compat.dimensionId(level);
        long key = ChunkPlan.key(chunk[0], chunk[1]);
        String previous = RandomChunkWorld.overrides().read(dimension).get(key);

        Material target = null;
        if (mode == Mode.SET) {
            target = resolve(context, generation, id);
            if (target == null) {
                return 0;
            }
        } else if (mode == Mode.REROLL) {
            LevelChunk loaded = level.getChunkSource().getChunkNow(chunk[0], chunk[1]);
            String current = loaded == null ? null : ChunkMarks.get(loaded);
            String avoid = current != null ? current : plan.get().chunks().assign(chunk[0], chunk[1]).id();
            List<Material> choices = new ArrayList<>(plan.get().chunks().plainMaterials());
            choices.removeIf(m -> m.id().equals(avoid));
            if (choices.isEmpty()) {
                fail(context, "No other ordinary material is left in the pool.");
                return 0;
            }
            target = choices.get(ThreadLocalRandom.current().nextInt(choices.size()));
        }

        try {
            setOverride(runtime, dimension, chunk, mode == Mode.RESET ? null : target.id());
        } catch (IOException e) {
            fail(context, "Could not save the choice: " + e.getMessage());
            return 0;
        }
        Runnable revert = () -> {
            try {
                setOverride(runtime, dimension, chunk, previous);
            } catch (IOException e) {
                RandomChunkWorld.LOGGER.error("could not restore the chunk choice: {}", e.toString());
            }
        };

        ServerRuntime.Generation now = runtime.generation();
        ChunkPlan chunks = now.plan(level).get().chunks();
        if (mode == Mode.RESET) {
            target = chunks.assign(chunk[0], chunk[1]);
        }
        Material wanted = target;
        LevelChunk loaded = level.getChunk(chunk[0], chunk[1]);
        String mark = ChunkMarks.get(loaded);
        if (wanted.id().equals(mark)) {
            say(context, "Chunk " + chunk[0] + ", " + chunk[1] + " is " + wanted.id() + (mode == Mode.RESET
                    ? " (its original material)." : "; it has that material already or was generated with it."));
            return 1;
        }
        LiveEdit.Prepared prepared = LiveEdit.prepare(level, now, chunks, wanted, loaded);
        if (prepared.refusal() != null) {
            revert.run();
            fail(context, "Not changed: " + prepared.refusal() + ".");
            return 0;
        }
        if (prepared.changes().size() == 0) {
            say(context, "Chunk " + chunk[0] + ", " + chunk[1] + " would not change: nothing in it can become " + wanted.id() + ".");
            revert.run();
            return 1;
        }
        String what = "turn chunk " + chunk[0] + ", " + chunk[1] + " into " + wanted.id();
        say(context, "WARNING: this chunk already exists. " + prepared.changes().size() + " blocks of "
                + (mark == null ? "vanilla terrain" : mark) + " would become " + wanted.id() + ".");
        say(context, "Natural water and lava, structure blocks, " + prepared.shielded() + " blocks with block entities"
                + " (chests, spawners, signs and the like, with their contents) and portals stay as they are.");
        say(context, "Blocks that players built here cannot be told from natural ones and would be replaced too.");
        say(context, "Type /randomchunks confirm within a minute to do it, or /randomchunks cancel. /randomchunks undo reverses it.");
        CommandSourceStack source = context.getSource();
        Pending.ask(source, what, () -> {
            ServerRuntime.Generation fresh = runtime.generation();
            Optional<ServerRuntime.Plan> freshPlan = fresh.plan(level);
            if (freshPlan.isEmpty() || freshPlan.get().chunks() == null) {
                source.sendFailure(Component.literal("This dimension is no longer randomized."));
                return;
            }
            LevelChunk chunkNow = level.getChunk(chunk[0], chunk[1]);
            LiveEdit.Prepared again = LiveEdit.prepare(level, fresh, freshPlan.get().chunks(), wanted, chunkNow);
            if (again.refusal() != null) {
                revert.run();
                source.sendFailure(Component.literal("Not changed: " + again.refusal() + "."));
                return;
            }
            LiveEdit.Entry entry = new LiveEdit.Entry(dimension, chunk[0], chunk[1], ChunkCompat.minY(chunkNow),
                    again.changes().positions(), again.changes().before(), again.changes().after(),
                    ChunkMarks.get(chunkNow), wanted.id(), previous, what);
            if (!LiveEdit.enqueue(source, level, entry, false)) {
                revert.run();
                source.sendFailure(Component.literal("Too many chunk edits are waiting. Try again in a moment."));
                return;
            }
            source.sendSuccess(() -> Component.literal("Started: " + again.changes().size() + " blocks, "
                    + LiveEdit.BATCH + " per tick."), false);
        }, revert);
        return 1;
    }

    private static int undo(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerRuntime runtime = Commands.runtimeOrThrow();
        LiveEdit.Entry entry = LiveEdit.popHistory();
        if (entry == null) {
            fail(context, "Nothing to undo. Up to " + LiveEdit.HISTORY + " chunk edits are remembered until the server stops.");
            return 0;
        }
        ServerLevel level = null;
        for (ServerLevel candidate : context.getSource().getServer().getAllLevels()) {
            if (Compat.dimensionId(candidate).equals(entry.dimension())) {
                level = candidate;
            }
        }
        if (level == null) {
            fail(context, "The dimension of that edit is not loaded.");
            return 0;
        }
        try {
            RandomChunkWorld.overrides().write(entry.dimension(), entry.chunkX(), entry.chunkZ(), entry.oldOverride());
            runtime.recompile();
        } catch (IOException e) {
            fail(context, "Could not restore the chunk choice: " + e.getMessage());
        }
        if (!LiveEdit.enqueue(context.getSource(), level, entry, true)) {
            fail(context, "Too many chunk edits are waiting. Try again in a moment.");
            return 0;
        }
        say(context, "Undoing: " + entry.description() + " (" + entry.positions().length + " blocks).");
        return 1;
    }

    // ---- assignments to chunks that are not generated yet --------------------------------------------------------

    private static int assign(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerRuntime runtime = Commands.runtimeOrThrow();
        String[] parts = StringArgumentType.getString(context, "what").trim().split("\\s+");
        if (parts.length != 1 && parts.length != 3) {
            fail(context, "Use /randomchunks assign <block> [chunkX chunkZ]");
            return 0;
        }
        int[] chunk = here(context);
        if (parts.length == 3) {
            try {
                chunk = new int[]{Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
            } catch (NumberFormatException e) {
                fail(context, "The chunk coordinates must be whole numbers.");
                return 0;
            }
        }
        Material material = resolve(context, runtime.generation(), parts[0]);
        if (material == null) {
            return 0;
        }
        ServerLevel level = context.getSource().getLevel();
        if (level.getChunkSource().getChunkNow(chunk[0], chunk[1]) != null) {
            fail(context, "Chunk " + chunk[0] + ", " + chunk[1] + " is already generated. Use /randomchunks setblock to change it.");
            return 0;
        }
        try {
            setOverride(runtime, Compat.dimensionId(level), chunk, material.id());
        } catch (IOException e) {
            fail(context, "Could not save the choice: " + e.getMessage());
            return 0;
        }
        say(context, "Chunk " + chunk[0] + ", " + chunk[1] + " will be " + material.id() + " when it is generated."
                + " A chunk that was generated before keeps its blocks; use /randomchunks setblock for that.");
        if (!material.category().isPlainSolid()) {
            say(context, "Note: " + material.category().key() + " chunks are kept away from some neighbours; neighbours"
                    + " that are already generated are not checked by assign.");
        }
        return 1;
    }

    private static int unassign(CommandContext<CommandSourceStack> context, int[] chunk) throws CommandSyntaxException {
        ServerRuntime runtime = Commands.runtimeOrThrow();
        ServerLevel level = context.getSource().getLevel();
        try {
            setOverride(runtime, Compat.dimensionId(level), chunk, null);
        } catch (IOException e) {
            fail(context, "Could not save the choice: " + e.getMessage());
            return 0;
        }
        say(context, "The hand-made choice for chunk " + chunk[0] + ", " + chunk[1] + " was removed. Blocks already placed"
                + " stay; /randomchunks reset restores a generated chunk's original material.");
        return 1;
    }
}
